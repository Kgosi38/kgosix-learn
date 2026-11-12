
package za.co.kgosix.learn.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import za.co.kgosix.learn.dto.CreateLogbookEntryRequest;
import za.co.kgosix.learn.entity.Internship;
import za.co.kgosix.learn.entity.LogbookAuditEvent;
import za.co.kgosix.learn.entity.LogbookEntry;
import za.co.kgosix.learn.entity.Organisation;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.LogbookAuditAction;
import za.co.kgosix.learn.enums.LogbookStatus;
import za.co.kgosix.learn.enums.UserRole;
import za.co.kgosix.learn.repository.InternshipRepository;
import za.co.kgosix.learn.repository.LogbookAuditEventRepository;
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
class LogbookAuditLifecycleIntegrationTest {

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

    @Autowired
    private LogbookAuditEventRepository auditRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private Long testOrganisationId;

    private TransactionTemplate transactionTemplate() {
        return new TransactionTemplate(transactionManager);
    }

    private record Fixture(
            User intern,
            User supervisor,
            Internship internship
    ) {
    }

    private void authenticate(User user) {

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        user.getEmail(),
                        null,
                        List.of()
                )
        );
    }

    private Fixture createFixture() {

        return transactionTemplate().execute(status -> {

            String suffix = UUID.randomUUID().toString();

            Organisation organisation = new Organisation();

            organisation.setName("Audit Test " + suffix);

            organisation.setContactEmail(
                    "audit-org-" + suffix + "@example.test"
            );

            organisation = organisationRepository.saveAndFlush(
                    organisation
            );

            testOrganisationId = organisation.getId();

            User intern = userRepository.saveAndFlush(
                    new User(
                            organisation.getId(),
                            "Audit Test Intern",
                            "audit-intern-" + suffix + "@example.test",
                            passwordEncoder.encode("TestPassword123!"),
                            UserRole.INTERN
                    )
            );

            User supervisor = userRepository.saveAndFlush(
                    new User(
                            organisation.getId(),
                            "Audit Test Supervisor",
                            "audit-supervisor-" + suffix + "@example.test",
                            passwordEncoder.encode("TestPassword123!"),
                            UserRole.SUPERVISOR
                    )
            );

            Internship internship = internshipRepository.saveAndFlush(
                    new Internship(
                            organisation.getId(),
                            intern.getId(),
                            supervisor.getId(),
                            "Audit Lifecycle Internship",
                            LocalDate.now().minusDays(30),
                            null
                    )
            );

            return new Fixture(intern, supervisor, internship);
        });
    }

    @Test
    void recordsCompleteLogbookLifecycle() {

        Fixture fixture = createFixture();

        assertNotNull(fixture);

        // 1. Intern creates an entry.

        authenticate(fixture.intern());

        LogbookEntry entry = logbookService.createEntry(
                new CreateLogbookEntryRequest(
                        fixture.internship().getId(),
                        LocalDate.now().minusDays(1),
                        "Initial activities",
                        new BigDecimal("6.00")
                )
        );

        Long entryId = entry.getId();

        assertNotNull(entryId);

        // 2. Intern updates the draft.

        entry = logbookService.updateEntry(
                entryId,
                "Updated activities",
                new BigDecimal("7.00"),
                entry.getVersion()
        );

        // 3. Intern submits the entry.

        entry = logbookService.submitEntry(entryId);

        // 4. Supervisor rejects it.

        authenticate(fixture.supervisor());

        entry = logbookService.rejectEntry(
                entryId,
                "Please provide more detail"
        );

        // 5. Intern corrects the rejected entry.

        authenticate(fixture.intern());

        entry = logbookService.updateEntry(
                entryId,
                "Corrected activities with more detail",
                new BigDecimal("7.50"),
                entry.getVersion()
        );

        // 6. Intern resubmits.

        entry = logbookService.submitEntry(entryId);

        // 7. Supervisor approves.

        authenticate(fixture.supervisor());

        entry = logbookService.approveEntry(entryId);

        assertEquals(LogbookStatus.APPROVED, entry.getStatus());

        Long finalVersion = entry.getVersion();

        // Verify committed audit history.

        transactionTemplate().executeWithoutResult(status -> {

            List<LogbookAuditEvent> events = auditRepository
                    .findByLogbookEntryIdOrderByCreatedAtAscIdAsc(
                            entryId
                    );

            assertEquals(7, events.size());

            assertEquals(
                    List.of(
                            LogbookAuditAction.CREATED,
                            LogbookAuditAction.UPDATED,
                            LogbookAuditAction.SUBMITTED,
                            LogbookAuditAction.REJECTED,
                            LogbookAuditAction.UPDATED,
                            LogbookAuditAction.SUBMITTED,
                            LogbookAuditAction.APPROVED
                    ),
                    events.stream()
                            .map(LogbookAuditEvent::getAction)
                            .toList()
            );

            assertNull(events.get(0).getPreviousStatus());

            assertEquals(
                    LogbookStatus.DRAFT,
                    events.get(0).getNewStatus()
            );

            assertEquals(
                    LogbookStatus.REJECTED,
                    events.get(3).getNewStatus()
            );

            assertEquals(
                    "Please provide more detail",
                    events.get(3).getFeedback()
            );

            assertEquals(
                    LogbookStatus.REJECTED,
                    events.get(4).getPreviousStatus()
            );

            assertEquals(
                    LogbookStatus.DRAFT,
                    events.get(4).getNewStatus()
            );

            assertEquals(
                    LogbookStatus.APPROVED,
                    events.get(6).getNewStatus()
            );

            assertEquals(
                    fixture.intern().getId(),
                    events.get(0).getActorUserId()
            );

            assertEquals(
                    fixture.supervisor().getId(),
                    events.get(3).getActorUserId()
            );

            assertEquals(
                    fixture.supervisor().getId(),
                    events.get(6).getActorUserId()
            );

            assertEquals(
                    finalVersion,
                    events.get(6).getEntryVersion()
            );

            for (int i = 0; i < events.size(); i++) {
                assertEquals(
                        (long) i,
                        events.get(i).getEntryVersion()
                );

                assertNotNull(events.get(i).getCreatedAt());
            }
        });
    }

    @AfterEach
    void cleanup() {

        SecurityContextHolder.clearContext();

        if (testOrganisationId == null) {
            return;
        }

        transactionTemplate().executeWithoutResult(status -> {

            internshipRepository.findAll().stream()
                    .filter(internship ->
                            testOrganisationId.equals(
                                    internship.getOrganisationId()
                            ))
                    .forEach(internship -> {

                        var entries = logbookEntryRepository
                                .findByInternshipIdOrderByEntryDateDesc(
                                        internship.getId()
                                );

                        for (LogbookEntry entry : entries) {

                            auditRepository
                                    .findByLogbookEntryIdOrderByCreatedAtAscIdAsc(
                                            entry.getId()
                                    )
                                    .forEach(auditRepository::delete);

                            auditRepository.flush();

                            logbookEntryRepository.delete(entry);
                        }

                        logbookEntryRepository.flush();

                        internshipRepository.delete(internship);
                    });

            internshipRepository.flush();

            userRepository.findAll().stream()
                    .filter(user ->
                            testOrganisationId.equals(
                                    user.getOrganisationId()
                            ))
                    .forEach(userRepository::delete);

            userRepository.flush();

            organisationRepository.deleteById(testOrganisationId);
            organisationRepository.flush();
        });

        testOrganisationId = null;
    }
}
