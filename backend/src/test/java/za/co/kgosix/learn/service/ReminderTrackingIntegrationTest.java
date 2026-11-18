
package za.co.kgosix.learn.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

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
@Transactional
class ReminderTrackingIntegrationTest {

    @Autowired
    private ReminderTrackingService reminderTrackingService;

    @Autowired
    private OrganisationRepository organisationRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private InternshipRepository internshipRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long internshipId;
    private Long internId;

    @BeforeEach
    void setUp() {

        String suffix = UUID.randomUUID().toString();

        Organisation organisation = new Organisation();

        organisation.setName("Reminder Integration Test");
        organisation.setContactEmail(
                "reminder-org-" + suffix + "@example.test"
        );

        organisation =
                organisationRepository.saveAndFlush(organisation);

        User intern = new User(
                organisation.getId(),
                "Reminder Test Intern",
                "reminder-intern-" + suffix + "@example.test",
                "TestPassword123!",
                UserRole.INTERN
        );

        intern = userRepository.saveAndFlush(intern);

        User supervisor = new User(
                organisation.getId(),
                "Reminder Test Supervisor",
                "reminder-supervisor-" + suffix + "@example.test",
                "TestPassword123!",
                UserRole.SUPERVISOR
        );

        supervisor = userRepository.saveAndFlush(supervisor);

        Internship internship = new Internship(
                organisation.getId(),
                intern.getId(),
                supervisor.getId(),
                "Reminder Integration Internship",
                LocalDate.now().minusDays(7),
                LocalDate.now().plusMonths(3)
        );

        internship = internshipRepository.saveAndFlush(internship);

        internshipId = internship.getId();
        internId = intern.getId();
    }

    @Test
    void shouldRegisterReminderInPostgres() {

        boolean registered = reminderTrackingService.registerReminder(
                internshipId,
                internId,
                "MISSING_LOGBOOK",
                "2026-11-13"
        );

        assertTrue(registered);

        assertEquals(
                1,
                countReminders("2026-11-13")
        );
    }

    @Test
    void shouldPreventDuplicateReminderInPostgres() {

        boolean first = reminderTrackingService.registerReminder(
                internshipId,
                internId,
                "MISSING_LOGBOOK",
                "2026-11-13"
        );

        boolean second = reminderTrackingService.registerReminder(
                internshipId,
                internId,
                "MISSING_LOGBOOK",
                "2026-11-13"
        );

        assertTrue(first);
        assertFalse(second);

        assertEquals(
                1,
                countReminders("2026-11-13")
        );
    }

    @Test
    void shouldAllowDifferentReminderKeys() {

        boolean first = reminderTrackingService.registerReminder(
                internshipId,
                internId,
                "MISSING_LOGBOOK",
                "2026-11-13"
        );

        boolean second = reminderTrackingService.registerReminder(
                internshipId,
                internId,
                "MISSING_LOGBOOK",
                "2026-11-14"
        );

        assertTrue(first);
        assertTrue(second);

        assertEquals(
                2,
                countAllReminders()
        );
    }

    private int countReminders(String reminderKey) {

        Integer count = jdbcTemplate.queryForObject(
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

        return count == null ? 0 : count;
    }

    private int countAllReminders() {

        Integer count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*)
                FROM reminder_tracking
                WHERE internship_id = ?
                  AND recipient_user_id = ?
                  AND reminder_type = ?
                """,
                Integer.class,
                internshipId,
                internId,
                "MISSING_LOGBOOK"
        );

        return count == null ? 0 : count;
    }
}
