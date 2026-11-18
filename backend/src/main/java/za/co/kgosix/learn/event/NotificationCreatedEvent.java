
package za.co.kgosix.learn.event;

public record NotificationCreatedEvent(
        Long notificationId,
        Long recipientUserId,
        String notificationType,
        String title,
        String message
) {

    public NotificationCreatedEvent {
        if (notificationId == null) {
            throw new IllegalArgumentException(
                    "Notification ID is required"
            );
        }

        if (recipientUserId == null) {
            throw new IllegalArgumentException(
                    "Recipient user ID is required"
            );
        }

        if (notificationType == null || notificationType.isBlank()) {
            throw new IllegalArgumentException(
                    "Notification type is required"
            );
        }

        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException(
                    "Notification title is required"
            );
        }

        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException(
                    "Notification message is required"
            );
        }
    }
}
