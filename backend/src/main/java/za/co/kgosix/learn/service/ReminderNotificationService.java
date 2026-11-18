
package za.co.kgosix.learn.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import za.co.kgosix.learn.entity.Notification;

@Service
public class ReminderNotificationService {

    private final ReminderTrackingService reminderTrackingService;
    private final NotificationService notificationService;

    public ReminderNotificationService(
            ReminderTrackingService reminderTrackingService,
            NotificationService notificationService
    ) {
        this.reminderTrackingService = reminderTrackingService;
        this.notificationService = notificationService;
    }

    // =========================================================
    // CREATE A REMINDER ONLY ONCE
    // =========================================================

    @Transactional
    public boolean createReminderIfAbsent(
            Long internshipId,
            Long recipientUserId,
            String reminderType,
            String reminderKey,
            String title,
            String message,
            Long relatedLogbookEntryId
    ) {

        boolean registered =
                reminderTrackingService.registerReminder(
                        internshipId,
                        recipientUserId,
                        reminderType,
                        reminderKey
                );

        if (!registered) {
            return false;
        }

        Notification notification =
                notificationService.createNotification(
                        recipientUserId,
                        reminderType,
                        title,
                        message,
                        relatedLogbookEntryId
                );

        if (notification.getId() == null) {
            throw new IllegalStateException(
                    "Reminder notification was not saved"
            );
        }

        return true;
    }
}
