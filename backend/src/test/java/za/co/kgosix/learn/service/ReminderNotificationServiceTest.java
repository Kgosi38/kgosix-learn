
package za.co.kgosix.learn.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import za.co.kgosix.learn.entity.Notification;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReminderNotificationServiceTest {

    private ReminderTrackingService reminderTrackingService;
    private NotificationService notificationService;
    private ReminderNotificationService reminderNotificationService;

    @BeforeEach
    void setUp() {
        reminderTrackingService = mock(ReminderTrackingService.class);
        notificationService = mock(NotificationService.class);

        reminderNotificationService = new ReminderNotificationService(
                reminderTrackingService,
                notificationService
        );
    }

    @Test
    void shouldCreateNotificationForNewReminder() {

        when(reminderTrackingService.registerReminder(
                1L, 2L, "MISSING_LOGBOOK", "2026-11-13"
        )).thenReturn(true);

        Notification notification = mock(Notification.class);
        when(notification.getId()).thenReturn(10L);

        when(notificationService.createNotification(
                2L,
                "MISSING_LOGBOOK",
                "Missing logbook entry",
                "Please submit your logbook",
                null
        )).thenReturn(notification);

        boolean result = reminderNotificationService.createReminderIfAbsent(
                1L,
                2L,
                "MISSING_LOGBOOK",
                "2026-11-13",
                "Missing logbook entry",
                "Please submit your logbook",
                null
        );

        assertTrue(result);

        verify(notificationService, times(1))
                .createNotification(
                        2L,
                        "MISSING_LOGBOOK",
                        "Missing logbook entry",
                        "Please submit your logbook",
                        null
                );
    }

    @Test
    void shouldNotCreateDuplicateNotification() {

        when(reminderTrackingService.registerReminder(
                1L, 2L, "MISSING_LOGBOOK", "2026-11-13"
        )).thenReturn(false);

        boolean result = reminderNotificationService.createReminderIfAbsent(
                1L,
                2L,
                "MISSING_LOGBOOK",
                "2026-11-13",
                "Missing logbook entry",
                "Please submit your logbook",
                null
        );

        assertFalse(result);
        verifyNoInteractions(notificationService);
    }

    @Test
    void shouldThrowExceptionWhenNotificationNotSaved() {

        when(reminderTrackingService.registerReminder(
                1L, 2L, "MISSING_LOGBOOK", "2026-11-13"
        )).thenReturn(true);

        Notification notification = mock(Notification.class);
        when(notification.getId()).thenReturn(null);

        when(notificationService.createNotification(
                anyLong(),
                anyString(),
                anyString(),
                anyString(),
                isNull()
        )).thenReturn(notification);

        assertThrows(
                IllegalStateException.class,
                () -> reminderNotificationService.createReminderIfAbsent(
                        1L,
                        2L,
                        "MISSING_LOGBOOK",
                        "2026-11-13",
                        "Missing logbook entry",
                        "Please submit your logbook",
                        null
                )
        );
    }
}
