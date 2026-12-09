package za.co.kgosix.learn.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import za.co.kgosix.learn.enums.UserRole;

@Service
public class UserInvitationEmailService {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    UserInvitationEmailService.class
            );

    private final BrevoEmailService brevoEmailService;
    private final String frontendUrl;

    public UserInvitationEmailService(
            BrevoEmailService brevoEmailService,

            @Value("${worktrail.frontend-url}")
            String frontendUrl
    ) {
        this.brevoEmailService = brevoEmailService;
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
            case HR -> "HR reviewer";
            default -> throw new IllegalArgumentException(
                    "Invalid invitation role"
            );
        };

        String message = """
                Hello %s,

                Welcome to WorkTrail!

                An organisation administrator has invited you
                to join WorkTrail in the role of %s.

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

        boolean accepted = brevoEmailService.sendEmail(
                recipient,
                "WorkTrail | You've been invited to join WorkTrail",
                message
        );

        if (accepted) {
            logger.info(
                    "User invitation email accepted by Brevo"
            );
        } else {
            logger.error(
                    "User invitation email delivery failed"
            );
        }
    }
}