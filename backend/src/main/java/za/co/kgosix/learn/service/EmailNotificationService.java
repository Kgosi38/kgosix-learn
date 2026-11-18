
package za.co.kgosix.learn.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailNotificationService {

    private static final Logger logger =
            LoggerFactory.getLogger(EmailNotificationService.class);

    private final JavaMailSender mailSender;
    private final String fromAddress;

    public EmailNotificationService(
            JavaMailSender mailSender,
            @Value("${worktrail.mail-from}") String fromAddress
    ) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
    }

    public void sendNotificationEmail(
            String recipientEmail,
            String title,
            String message
    ) {
        if (recipientEmail == null || recipientEmail.isBlank()) {
            logger.warn("Email notification skipped: no recipient address");
            return;
        }

        if (title == null || title.isBlank()
                || message == null || message.isBlank()) {
            logger.warn("Email notification skipped: missing content");
            return;
        }

        try {
            SimpleMailMessage email = new SimpleMailMessage();

            email.setFrom(fromAddress);
            email.setTo(recipientEmail);
            email.setSubject("WorkTrail | " + title);
            email.setText(
                    message
                            + "\n\n"
                            + "Log in to WorkTrail to view your notifications."
                            + "\n\n"
                            + "WorkTrail Team"
            );

            mailSender.send(email);

            logger.info(
                    "WorkTrail notification email sent successfully"
            );

        } catch (Exception exception) {
            logger.error(
                    "Failed to send WorkTrail notification email",
                    exception
            );
        }
    }
}
