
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

import za.co.kgosix.learn.dto.CreateLogbookEntryRequest;
import za.co.kgosix.learn.entity.Internship;
import za.co.kgosix.learn.entity.LogbookEntry;
import za.co.kgosix.learn.entity.Organisation;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.InternshipStatus;
import za.co.kgosix.learn.enums.LogbookStatus;
import za.co.kgosix.learn.enums.UserRole;
import za.co.kgosix.learn.repository.InternshipRepository;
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
class LogbookServiceSecurityTest {

    @Autowired
    private LogbookService logbookService;

    @Autowired
    private OrganisationRepository organisationRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private InternshipRepository internshipRepository;

    private User internA;
    private User internB;
    private User supervisor;

    private Internship internshipA;
    private Internship internshipB;

    @BeforeEach
    void setUp() {

        String suffix = UUID.randomUUID().toString();

        Organisation organisation = new Organisation();

        organisation.setName("Logbook Security Test");

        organisation.setContactEmail(
                "security-" + suffix + "@example.test"
        );

        organisation = organisationRepository.saveAndFlush(
                organisation
        );

        internA = userRepository.saveAndFlush(
                new User(
                        organisation.getId(),
                        "Intern A",
                        "intern-a-" + suffix + "@example.test",
                        "test-password-hash",
                        UserRole.INTERN
                )
        );

        internB = userRepository.saveAndFlush(
                new User(
                        organisation.getId(),
                        "Intern B",
                        "intern-b-" + suffix + "@example.test",
                        "test-password-hash",
                        UserRole.INTERN
                )
        );

        supervisor = userRepository.saveAndFlush(
                new User(
                        organisation.getId(),
                        "Supervisor",
                        "supervisor-" + suffix + "@example.test",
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

    private CreateLogbookEntryRequest requestFor(
            Long internshipId
    ) {

        return new CreateLogbookEntryRequest(
                internshipId,
                LocalDate.now(),
                "Implemented and tested REST API endpoints",
                new BigDecimal("7.50")
        );
    }

    // TEST 1: Intern can create an entry for their internship

    @Test
    void internCanCreateEntryForOwnInternship() {

        authenticateAs(internA);

        LogbookEntry entry = logbookService.createEntry(
                requestFor(internshipA.getId())
        );

        assertNotNull(entry.getId());

        assertEquals(
                internshipA.getId(),
                entry.getInternshipId()
        );

        assertEquals(
                LogbookStatus.DRAFT,
                entry.getStatus()
        );
    }

    // TEST 2: Intern cannot create entries for another intern

    @Test
    void internCannotCreateEntryForAnotherInternship() {

        authenticateAs(internA);

        assertThrows(
                AccessDeniedException.class,
                () -> logbookService.createEntry(
                        requestFor(internshipB.getId())
                )
        );
    }

    // TEST 3: Supervisor cannot create intern logbook entries

    @Test
    void supervisorCannotCreateLogbookEntry() {

        authenticateAs(supervisor);

        assertThrows(
                AccessDeniedException.class,
                () -> logbookService.createEntry(
                        requestFor(internshipA.getId())
                )
        );
    }

    // TEST 4: Inactive internships cannot receive new entries

    @Test
    void cannotCreateEntryForInactiveInternship() {

        authenticateAs(internA);

        internshipA.setStatus(InternshipStatus.COMPLETED);

        internshipRepository.saveAndFlush(internshipA);

        assertThrows(
                ResponseStatusException.class,
                () -> logbookService.createEntry(
                        requestFor(internshipA.getId())
                )
        );
    }

    // TEST 5: Entry date cannot be before internship start

    @Test
    void cannotCreateEntryBeforeInternshipStartDate() {

        authenticateAs(internA);

        CreateLogbookEntryRequest request =
                new CreateLogbookEntryRequest(
                        internshipA.getId(),
                        internshipA.getStartDate().minusDays(1),
                        "Worked on backend development",
                        new BigDecimal("6.00")
                );

        assertThrows(
                ResponseStatusException.class,
                () -> logbookService.createEntry(request)
        );
    }

    // TEST 6: Future logbook entries are not allowed

    @Test
    void cannotCreateFutureLogbookEntry() {

        authenticateAs(internA);

        CreateLogbookEntryRequest request =
                new CreateLogbookEntryRequest(
                        internshipA.getId(),
                        LocalDate.now().plusDays(1),
                        "Future development work",
                        new BigDecimal("6.00")
                );

        assertThrows(
                ResponseStatusException.class,
                () -> logbookService.createEntry(request)
        );
    }

    // TEST 7: Hours worked cannot exceed 24

    @Test
    void cannotCreateEntryWithMoreThan24Hours() {

        authenticateAs(internA);

        CreateLogbookEntryRequest request =
                new CreateLogbookEntryRequest(
                        internshipA.getId(),
                        LocalDate.now(),
                        "Worked on backend development",
                        new BigDecimal("25.00")
                );

        assertThrows(
                ResponseStatusException.class,
                () -> logbookService.createEntry(request)
        );
    }

    // TEST 8: Hours worked must be greater than zero

    @Test
    void cannotCreateEntryWithZeroHours() {

        authenticateAs(internA);

        CreateLogbookEntryRequest request =
                new CreateLogbookEntryRequest(
                        internshipA.getId(),
                        LocalDate.now(),
                        "Worked on backend development",
                        BigDecimal.ZERO
                );

        assertThrows(
                ResponseStatusException.class,
                () -> logbookService.createEntry(request)
        );
    }

    // TEST 9: Duplicate daily entries must be rejected

    @Test
    void cannotCreateDuplicateDailyEntry() {

        authenticateAs(internA);

        logbookService.createEntry(
                requestFor(internshipA.getId())
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> logbookService.createEntry(
                        requestFor(internshipA.getId())
                )
        );

        assertEquals(
                409,
                exception.getStatusCode().value()
        );
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }
}
