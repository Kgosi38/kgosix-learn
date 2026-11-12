
package za.co.kgosix.learn.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.OptimisticLockException;
import jakarta.persistence.PersistenceContext;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import za.co.kgosix.learn.entity.Internship;
import za.co.kgosix.learn.entity.LogbookEntry;
import za.co.kgosix.learn.entity.Organisation;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.LogbookStatus;
import za.co.kgosix.learn.enums.UserRole;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class LogbookOptimisticLockingIntegrationTest {

    @Autowired
    private OrganisationRepository organisationRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private InternshipRepository internshipRepository;

    @Autowired
    private LogbookEntryRepository logbookEntryRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @PersistenceContext
    private EntityManager entityManager;

    private TransactionTemplate transactionTemplate() {
        return new TransactionTemplate(transactionManager);
    }

    @Test
    void staleSupervisorReviewCannotOverwriteApprovedEntry() {

        String suffix = UUID.randomUUID().toString();

        Long entryId = transactionTemplate().execute(status -> {

            Organisation organisation = new Organisation();
            organisation.setName("Optimistic Lock Test");
            organisation.setContactEmail(
                    "locking-org-" + suffix + "@example.test"
            );
            organisation = organisationRepository.saveAndFlush(
                    organisation
            );

            User intern = userRepository.saveAndFlush(
                    new User(
                            organisation.getId(),
                            "Test Intern",
                            "locking-intern-" + suffix + "@example.test",
                            "test-password-hash",
                            UserRole.INTERN
                    )
            );

            User supervisor = userRepository.saveAndFlush(
                    new User(
                            organisation.getId(),
                            "Test Supervisor",
                            "locking-supervisor-" + suffix + "@example.test",
                            "test-password-hash",
                            UserRole.SUPERVISOR
                    )
            );

            Internship internship = internshipRepository.saveAndFlush(
                    new Internship(
                            organisation.getId(),
                            intern.getId(),
                            supervisor.getId(),
                            "Software Development Internship",
                            LocalDate.now().minusDays(30),
                            null
                    )
            );

            LogbookEntry entry = new LogbookEntry(
                    internship.getId(),
                    LocalDate.now().minusDays(1),
                    "Completed backend development",
                    new BigDecimal("8.00")
            );

            entry.submit();

            return logbookEntryRepository.saveAndFlush(entry).getId();
        });

        assertNotNull(entryId);

        // Read a detached snapshot of the entry at version 0.
        LogbookEntry staleEntry = transactionTemplate().execute(
                status -> {
                    LogbookEntry loaded = logbookEntryRepository
                            .findById(entryId)
                            .orElseThrow();

                    entityManager.detach(loaded);

                    return loaded;
                }
        );

        assertNotNull(staleEntry);
        assertEquals(LogbookStatus.SUBMITTED, staleEntry.getStatus());

        Long originalVersion = staleEntry.getVersion();

        // A separate transaction approves the current entry.
        transactionTemplate().executeWithoutResult(status -> {

            LogbookEntry current = logbookEntryRepository
                    .findById(entryId)
                    .orElseThrow();

            current.approve();

            logbookEntryRepository.saveAndFlush(current);
        });

        // The stale snapshot attempts to reject the same entry.
        staleEntry.reject("Please revise your activities.");

        assertThrows(
                OptimisticLockingFailureException.class,
                () -> transactionTemplate().executeWithoutResult(
                        status -> {
                            logbookEntryRepository.saveAndFlush(
                                    staleEntry
                            );
                        }
                )
        );

        // Verify that the first decision was not overwritten.
        transactionTemplate().executeWithoutResult(status -> {

            LogbookEntry persisted = logbookEntryRepository
                    .findById(entryId)
                    .orElseThrow();

            assertEquals(
                    LogbookStatus.APPROVED,
                    persisted.getStatus()
            );

            assertNotNull(persisted.getReviewedAt());

            assertEquals(
                    originalVersion + 1,
                    persisted.getVersion()
            );
        });
    }
}
