package za.co.kgosix.learn.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import za.co.kgosix.learn.enums.UserRole;

@Service
public class UserInvitationEmailService {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    UserInvitationEmailService.class
            );

    private final JavaMailSender mailSender;
    private final String fromAddress;
    private final String frontendUrl;

    public UserInvitationEmailService(

            JavaMailSender mailSender,

            @Value("${worktrail.mail-from}")
            String fromAddress,

            @Value("${worktrail.frontend-url}")
            String frontendUrl

    ) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
        this.frontendUrl =
                frontendUrl.replaceAll("/+$", "");
    }

    public void sendInvitationEmail(
            String recipient,
            String fullName,
            UserRole role,
            String token
    ) {

        String invitationLink =
                frontendUrl
                        + "/accept-invitation?token="
                        + token;

        String roleName = switch (role) {
            case INTERN -> "Intern";
            case SUPERVISOR -> "Supervisor";
            default -> throw new IllegalArgumentException(
                    "Invalid invitation role"
            );
        };

        String message = """
                Hello %s,

                Welcome to WorkTrail!

                An organisation administrator has invited you
                to join WorkTrail as a %s.

                ACTIVATE YOUR ACCOUNT

                Open the secure invitation link below:

                %s

                GETTING STARTED

                1. Open your personal invitation link.
                2. Create your own secure password.
                3. Confirm your password.
                4. Activate your account.
                5. Sign in to WorkTrail.

                Your account will automatically be connected
                to the organisation that invited you.

                IMPORTANT SECURITY INFORMATION

                This invitation expires after 48 hours
                and can only be used once.

                Your password is private. Your organisation
                administrator does not need to know it.

                Do not share your invitation link or password
                with anyone.

                If you were not expecting this invitation,
                please ignore this email.

                Kind regards,

                The WorkTrail Team

                WorkTrail
                Digital Workplace Learning & Internship Management

                This is an automated service email.
                """.formatted(
                fullName,
                roleName,
                invitationLink
        );

        try {

            SimpleMailMessage email =
                    new SimpleMailMessage();

            email.setFrom(fromAddress);

            email.setTo(recipient);

            email.setSubject(
                    "WorkTrail | You've been invited to join WorkTrail"
            );

            email.setText(message);

            mailSender.send(email);

            logger.info(
                    "User invitation email submitted successfully"
            );

        } catch (Exception exception) {

            logger.error(
                    "User invitation email delivery failed. Type: {}",
                    exception.getClass().getSimpleName()
            );
        }
    }
}