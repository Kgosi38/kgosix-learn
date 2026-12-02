package za.co.kgosix.learn.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class EmailNotificationService {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    EmailNotificationService.class
            );

    private final BrevoEmailService brevoEmailService;

    public EmailNotificationService(
            BrevoEmailService brevoEmailService
    ) {
        this.brevoEmailService = brevoEmailService;
    }

    public void sendNotificationEmail(
            String recipientEmail,
            String title,
            String message
    ) {

        if (recipientEmail == null
                || recipientEmail.isBlank()) {

            logger.warn(
                    "Email notification skipped: no recipient address"
            );

            return;
        }

        if (title == null || title.isBlank()
                || message == null || message.isBlank()) {

            logger.warn(
                    "Email notification skipped: missing content"
            );

            return;
        }

        String emailContent =
                message
                        + "\n\n"
                        + "Log in to WorkTrail to view your notifications."
                        + "\n\n"
                        + "WorkTrail Team";

        boolean accepted = brevoEmailService.sendEmail(
                recipientEmail,
                "WorkTrail | " + title,
                emailContent
        );

        if (accepted) {

            logger.info(
                    "WorkTrail notification email accepted by Brevo"
            );

        } else {

            logger.error(
                    "WorkTrail notification email delivery failed"
            );
        }
    }
}