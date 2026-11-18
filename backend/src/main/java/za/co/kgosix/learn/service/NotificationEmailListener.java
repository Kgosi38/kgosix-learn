
package za.co.kgosix.learn.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.event.NotificationCreatedEvent;
import za.co.kgosix.learn.repository.UserRepository;

@Component
public class NotificationEmailListener {

    private static final Logger logger =
            LoggerFactory.getLogger(NotificationEmailListener.class);

    private final UserRepository userRepository;
    private final EmailNotificationService emailNotificationService;

    public NotificationEmailListener(
            UserRepository userRepository,
            EmailNotificationService emailNotificationService
    ) {
        this.userRepository = userRepository;
        this.emailNotificationService = emailNotificationService;
    }

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handleNotificationCreated(
            NotificationCreatedEvent event
    ) {
        try {
            User recipient = userRepository
                    .findById(event.recipientUserId())
                    .orElse(null);

            if (recipient == null) {
                logger.warn(
                        "Email skipped: notification recipient not found"
                );
                return;
            }

            if (!recipient.isEnabled()) {
                logger.info(
                        "Email skipped: recipient account is disabled"
                );
                return;
            }

            String recipientEmail = recipient.getEmail();

            if (recipientEmail == null || recipientEmail.isBlank()) {
                logger.warn(
                        "Email skipped: recipient has no email address"
                );
                return;
            }

            emailNotificationService.sendNotificationEmail(
                    recipientEmail,
                    event.title(),
                    event.message()
            );

        } catch (Exception exception) {
            logger.error(
                    "Failed to process notification email event",
                    exception
            );
        }
    }
}
