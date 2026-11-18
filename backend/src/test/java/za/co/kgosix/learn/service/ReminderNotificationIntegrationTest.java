
package za.co.kgosix.learn.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import za.co.kgosix.learn.entity.Internship;
import za.co.kgosix.learn.entity.Organisation;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.enums.UserRole;
import za.co.kgosix.learn.repository.InternshipRepository;
import za.co.kgosix.learn.repository.OrganisationRepository;
import za.co.kgosix.learn.repository.UserRepository;

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class ReminderNotificationIntegrationTest {

    @Autowired
    private ReminderNotificationService reminderNotificationService;

    @Autowired
    private OrganisationRepository organisationRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private InternshipRepository internshipRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Test
    void shouldRollbackReminderWhenNotificationFails() {

        String suffix = UUID.randomUUID().toString();

        Long[] ids = transactionTemplate.execute(status -> {

            Organisation organisation = new Organisation();
            organisation.setName("Rollback Test Organisation");
            organisation.setContactEmail(
                    "rollback-org-" + suffix + "@example.test"
            );

            organisation =
                    organisationRepository.saveAndFlush(organisation);

            User intern = new User(
                    organisation.getId(),
                    "Rollback Test Intern",
                    "rollback-intern-" + suffix + "@example.test",
                    "TestPassword123!",
                    UserRole.INTERN
            );

            intern = userRepository.saveAndFlush(intern);

            User supervisor = new User(
                    organisation.getId(),
                    "Rollback Test Supervisor",
                    "rollback-supervisor-" + suffix + "@example.test",
                    "TestPassword123!",
                    UserRole.SUPERVISOR
            );

            supervisor = userRepository.saveAndFlush(supervisor);

            Internship internship = new Internship(
                    organisation.getId(),
                    intern.getId(),
                    supervisor.getId(),
                    "Rollback Test Internship",
                    LocalDate.now().minusDays(7),
                    LocalDate.now().plusMonths(3)
            );

            internship = internshipRepository.saveAndFlush(internship);

            return new Long[]{
                    internship.getId(),
                    intern.getId()
            };
        });

        assertNotNull(ids);

        Long internshipId = ids[0];
        Long internId = ids[1];

        String reminderKey = "rollback-" + suffix;

        assertThrows(
                IllegalArgumentException.class,
                () -> reminderNotificationService.createReminderIfAbsent(
                        internshipId,
                        internId,
                        "MISSING_LOGBOOK",
                        reminderKey,
                        "",
                        "Please submit your missing logbook.",
                        null
                )
        );

        Integer reminderCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM reminder_tracking
                WHERE internship_id = ?
                  AND recipient_user_id = ?
                  AND reminder_type = ?
                  AND reminder_key = ?
                """,
                Integer.class,
                internshipId,
                internId,
                "MISSING_LOGBOOK",
                reminderKey
        );

        assertEquals(0, reminderCount);

        boolean retrySucceeded =
                reminderNotificationService.createReminderIfAbsent(
                        internshipId,
                        internId,
                        "MISSING_LOGBOOK",
                        reminderKey,
                        "Missing Logbook Reminder",
                        "Please submit your missing logbook.",
                        null
                );

        assertTrue(retrySucceeded);

        Integer retryCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM reminder_tracking
                WHERE internship_id = ?
                  AND recipient_user_id = ?
                  AND reminder_type = ?
                  AND reminder_key = ?
                """,
                Integer.class,
                internshipId,
                internId,
                "MISSING_LOGBOOK",
                reminderKey
        );

        assertEquals(1, retryCount);
    }
}
