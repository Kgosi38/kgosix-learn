
package za.co.kgosix.learn.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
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
class LogbookSupervisorReviewSecurityTest {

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

    private User intern;
    private User assignedSupervisor;
    private User otherSupervisor;
    private User crossOrganisationSupervisor;

    private LogbookEntry entry;

    @BeforeEach
    void setUp() {

        String suffix = UUID.randomUUID().toString();

        Organisation organisation = createOrganisation(
                "Main Organisation",
                suffix
        );

        Organisation otherOrganisation = createOrganisation(
                "Other Organisation",
                suffix
        );

        intern = createUser(
                organisation.getId(),
                "Intern",
                UserRole.INTERN,
                suffix
        );

        assignedSupervisor = createUser(
                organisation.getId(),
                "Assigned Supervisor",
                UserRole.SUPERVISOR,
                suffix
        );

        otherSupervisor = createUser(
                organisation.getId(),
                "Other Supervisor",
                UserRole.SUPERVISOR,
                suffix
        );

        crossOrganisationSupervisor = createUser(
                otherOrganisation.getId(),
                "External Supervisor",
                UserRole.SUPERVISOR,
                suffix
        );

        Internship internship = internshipRepository.saveAndFlush(
                new Internship(
                        organisation.getId(),
                        intern.getId(),
                        assignedSupervisor.getId(),
                        "Software Development Internship",
                        LocalDate.now().minusDays(30),
                        null
                )
        );

        entry = new LogbookEntry(
                internship.getId(),
                LocalDate.now().minusDays(1),
                "Developed and tested REST endpoints",
                new BigDecimal("7.50")
        );

        entry.submit();

        entry = logbookEntryRepository.saveAndFlush(entry);
    }

    private Organisation createOrganisation(
            String name,
            String suffix
    ) {

        Organisation organisation = new Organisation();
        organisation.setName(name);
        organisation.setContactEmail(
                UUID.randomUUID() + "-" + suffix + "@example.test"
        );

        return organisationRepository.saveAndFlush(organisation);
    }

    private User createUser(
            Long organisationId,
            String name,
            UserRole role,
            String suffix
    ) {

        return userRepository.saveAndFlush(
                new User(
                        organisationId,
                        name,
                        UUID.randomUUID() + "-" + suffix + "@example.test",
                        "test-password-hash",
                        role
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
    void assignedSupervisorCanApproveSubmittedEntry() {

        authenticateAs(assignedSupervisor);

        LogbookEntry approved =
                logbookService.approveEntry(entry.getId());

        assertEquals(LogbookStatus.APPROVED, approved.getStatus());
        assertNotNull(approved.getReviewedAt());
        assertNull(approved.getSupervisorFeedback());
    }

    @Test
    void assignedSupervisorCanRejectWithFeedback() {

        authenticateAs(assignedSupervisor);

        LogbookEntry rejected = logbookService.rejectEntry(
                entry.getId(),
                "Please provide more details about your work."
        );

        assertEquals(LogbookStatus.REJECTED, rejected.getStatus());
        assertEquals(
                "Please provide more details about your work.",
                rejected.getSupervisorFeedback()
        );
        assertNotNull(rejected.getReviewedAt());
    }

    @Test
    void internCannotApproveOwnEntry() {

        authenticateAs(intern);

        assertThrows(
                AccessDeniedException.class,
                () -> logbookService.approveEntry(entry.getId())
        );

        assertEquals(LogbookStatus.SUBMITTED, entry.getStatus());
    }

    @Test
    void unassignedSupervisorCannotApproveEntry() {

        authenticateAs(otherSupervisor);

        assertThrows(
                AccessDeniedException.class,
                () -> logbookService.approveEntry(entry.getId())
        );

        assertEquals(LogbookStatus.SUBMITTED, entry.getStatus());
    }

    @Test
    void crossOrganisationSupervisorCannotRejectEntry() {

        authenticateAs(crossOrganisationSupervisor);

        assertThrows(
                AccessDeniedException.class,
                () -> logbookService.rejectEntry(
                        entry.getId(),
                        "Not authorised"
                )
        );

        assertEquals(LogbookStatus.SUBMITTED, entry.getStatus());
    }

    @Test
    void rejectionRequiresFeedback() {

        authenticateAs(assignedSupervisor);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> logbookService.rejectEntry(entry.getId(), "   ")
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals(LogbookStatus.SUBMITTED, entry.getStatus());
    }

    @Test
    void approvedEntryCannotBeApprovedAgain() {

        authenticateAs(assignedSupervisor);

        logbookService.approveEntry(entry.getId());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> logbookService.approveEntry(entry.getId())
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }

    @Test
    void rejectedEntryCannotBeApproved() {

        authenticateAs(assignedSupervisor);

        logbookService.rejectEntry(
                entry.getId(),
                "Please correct the activities."
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> logbookService.approveEntry(entry.getId())
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }
}
