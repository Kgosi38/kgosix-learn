
package za.co.kgosix.learn.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ReminderTrackingServiceTest {

    private JdbcTemplate jdbcTemplate;
    private ReminderTrackingService reminderTrackingService;

    @BeforeEach
    void setUp() {
        jdbcTemplate = mock(JdbcTemplate.class);
        reminderTrackingService =
                new ReminderTrackingService(jdbcTemplate);
    }

    @Test
    void shouldRegisterNewReminder() {
        when(jdbcTemplate.update(
                anyString(),
                any(Object[].class)
        )).thenReturn(1);

        boolean result = reminderTrackingService.registerReminder(
                1L,
                2L,
                "MISSING_LOGBOOK",
                "2026-11-13"
        );

        assertTrue(result);
    }

    @Test
    void shouldReturnFalseWhenReminderAlreadyExists() {
        when(jdbcTemplate.update(
                anyString(),
                any(Object[].class)
        )).thenReturn(0);

        boolean result = reminderTrackingService.registerReminder(
                1L,
                2L,
                "MISSING_LOGBOOK",
                "2026-11-13"
        );

        assertFalse(result);
    }

    @Test
    void shouldRejectMissingInternshipId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> reminderTrackingService.registerReminder(
                        null, 2L, "MISSING_LOGBOOK", "2026-11-13"
                )
        );
    }

    @Test
    void shouldRejectMissingRecipientId() {
        assertThrows(
                IllegalArgumentException.class,
                () -> reminderTrackingService.registerReminder(
                        1L, null, "MISSING_LOGBOOK", "2026-11-13"
                )
        );
    }

    @Test
    void shouldRejectBlankReminderType() {
        assertThrows(
                IllegalArgumentException.class,
                () -> reminderTrackingService.registerReminder(
                        1L, 2L, " ", "2026-11-13"
                )
        );
    }

    @Test
    void shouldRejectBlankReminderKey() {
        assertThrows(
                IllegalArgumentException.class,
                () -> reminderTrackingService.registerReminder(
                        1L, 2L, "MISSING_LOGBOOK", " "
                )
        );
    }
}
