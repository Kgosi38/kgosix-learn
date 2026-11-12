
package za.co.kgosix.learn.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import za.co.kgosix.learn.entity.Internship;
import za.co.kgosix.learn.entity.LogbookEntry;
import za.co.kgosix.learn.entity.Organisation;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.InternshipStatus;
import za.co.kgosix.learn.enums.LogbookStatus;
import za.co.kgosix.learn.enums.UserRole;
import za.co.kgosix.learn.repository.InternshipRepository;
import za.co.kgosix.learn.repository.LogbookEntryRepository;
import za.co.kgosix.learn.repository.OrganisationRepository;
import za.co.kgosix.learn.repository.UserRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class LogbookSubmissionSecurityTest {

    @Autowired
    private LogbookService logbookService;

    @Autowired
    private OrganisationRepository organisationRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private InternshipRepository internshipRepository;

    @Autowired
    private LogbookEntryRepository logbookEntryRepository;

    private User internA;
    private User internB;
    private User supervisor;

    private Internship internshipA;
    private Internship internshipB;

    private LogbookEntry entryA;
    private LogbookEntry entryB;

    @BeforeEach
    void setUp() {

        String suffix = UUID.randomUUID().toString();

        Organisation organisation = new Organisation();
        organisation.setName("Submission Security Test");
        organisation.setContactEmail(
                "submission-" + suffix + "@example.test"
        );

        organisation = organisationRepository.saveAndFlush(
                organisation
        );

        internA = userRepository.saveAndFlush(
                new User(
                        organisation.getId(),
                        "Intern A",
                        "submission-intern-a-" + suffix + "@example.test",
                        "test-password-hash",
                        UserRole.INTERN
                )
        );

        internB = userRepository.saveAndFlush(
                new User(
                        organisation.getId(),
                        "Intern B",
                        "submission-intern-b-" + suffix + "@example.test",
                        "test-password-hash",
                        UserRole.INTERN
                )
        );

        supervisor = userRepository.saveAndFlush(
                new User(
                        organisation.getId(),
                        "Supervisor",
                        "submission-supervisor-" + suffix + "@example.test",
                        "test-password-hash",
                        UserRole.SUPERVISOR
                )
        );

        LocalDate startDate = LocalDate.now().minusDays(30);

        internshipA = internshipRepository.saveAndFlush(
                new Internship(
                        organisation.getId(),
                        internA.getId(),
                        supervisor.getId(),
                        "Backend Development Internship",
                        startDate,
                        null
                )
        );

        internshipB = internshipRepository.saveAndFlush(
                new Internship(
                        organisation.getId(),
                        internB.getId(),
                        supervisor.getId(),
                        "Frontend Development Internship",
                        startDate,
                        null
                )
        );

        entryA = logbookEntryRepository.saveAndFlush(
                new LogbookEntry(
                        internshipA.getId(),
                        LocalDate.now().minusDays(1),
                        "Developed backend REST endpoints",
                        new BigDecimal("7.50")
                )
        );

        entryB = logbookEntryRepository.saveAndFlush(
                new LogbookEntry(
                        internshipB.getId(),
                        LocalDate.now().minusDays(1),
                        "Developed frontend components",
                        new BigDecimal("6.00")
                )
        );
    }

    private void authenticateAs(User user) {

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        user.getEmail(),
                        null,
                        List.of()
                )
        );
    }

    @Test
    void internCanSubmitOwnDraftEntry() {

        authenticateAs(internA);

        LogbookEntry submitted =
                logbookService.submitEntry(entryA.getId());

        assertEquals(
                LogbookStatus.SUBMITTED,
                submitted.getStatus()
        );

        assertEquals(entryA.getId(), submitted.getId());
    }

    @Test
    void internCannotSubmitAnotherInternsEntry() {

        authenticateAs(internA);

        assertThrows(
                AccessDeniedException.class,
                () -> logbookService.submitEntry(entryB.getId())
        );

        assertEquals(
                LogbookStatus.DRAFT,
                entryB.getStatus()
        );
    }

    @Test
    void supervisorCannotSubmitInternEntry() {

        authenticateAs(supervisor);

        assertThrows(
                AccessDeniedException.class,
                () -> logbookService.submitEntry(entryA.getId())
        );

        assertEquals(
                LogbookStatus.DRAFT,
                entryA.getStatus()
        );
    }

    @Test
    void cannotSubmitEntryTwice() {

        authenticateAs(internA);

        logbookService.submitEntry(entryA.getId());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> logbookService.submitEntry(entryA.getId())
        );

        assertEquals(
                409,
                exception.getStatusCode().value()
        );
    }

    @Test
    void cannotSubmitEntryForInactiveInternship() {

        authenticateAs(internA);

        internshipA.setStatus(InternshipStatus.COMPLETED);
        internshipRepository.saveAndFlush(internshipA);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> logbookService.submitEntry(entryA.getId())
        );

        assertEquals(
                400,
                exception.getStatusCode().value()
        );
    }

    @Test
    void rejectedEntryMustBeCorrectedBeforeResubmission() {

        authenticateAs(internA);

        entryA.submit();
        entryA.reject("Please describe your activities in more detail.");

        logbookEntryRepository.saveAndFlush(entryA);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> logbookService.submitEntry(entryA.getId())
        );

        assertEquals(
                409,
                exception.getStatusCode().value()
        );

        assertEquals(
                LogbookStatus.REJECTED,
                entryA.getStatus()
        );
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }
}
