package za.co.kgosix.learn.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class BusinessRegistrationEmailService {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    BusinessRegistrationEmailService.class
            );

    private final JavaMailSender mailSender;
    private final String fromAddress;
    private final String frontendUrl;

    public BusinessRegistrationEmailService(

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

    // =========================================================
    // BUSINESS EMAIL VERIFICATION
    // =========================================================

    public void sendVerificationEmail(
            String email,
            String token
    ) {

        String verificationLink =
                frontendUrl
                        + "/verify-business-email?token="
                        + token;

        String message = """
                Welcome to WorkTrail!

                Thank you for choosing WorkTrail to manage your
                organisation's workplace learning and internships.

                You're just a few steps away from accessing your
                organisation workspace.

                VERIFY YOUR EMAIL ADDRESS

                Open the secure link below to verify your email:

                %s

                This verification link expires after 24 hours.

                WHAT HAPPENS NEXT?

                1. Verify your email address.
                2. Receive your account activation email.
                3. Create your secure password.
                4. Sign in to your organisation workspace.

                No manual approval is required.

                For your security, do not share this verification
                link with anyone.

                If you did not request this registration,
                you may safely ignore this email.

                Kind regards,
                The WorkTrail Team

                WorkTrail
                Digital Workplace Learning & Internship Management

                This is an automated service email.
                """.formatted(verificationLink);

        sendEmail(

                email,

                "Verify your WorkTrail email address",

                message
        );
    }

    // =========================================================
    // AUTOMATIC ACCOUNT ACTIVATION EMAIL
    // =========================================================

    public void sendActivationEmail(
            String email,
            String token
    ) {

        String activationLink =
                frontendUrl
                        + "/activate-business-account?token="
                        + token;

        String message = """
                You're almost ready to get started!

                Your email address has been verified and your
                WorkTrail registration is ready for activation.

                ACTIVATE YOUR ACCOUNT

                Open the secure link below to create your
                organisation administrator password:

                %s

                This activation link expires after 48 hours.

                WHAT YOU CAN DO WITH WORKTRAIL

                - Manage your organisation's internships.
                - Create intern and supervisor accounts.
                - Track workplace learning hours.
                - Manage digital logbook submissions.
                - Monitor internship progress.
                - Generate workplace learning reports.

                Your organisation workspace will be created
                automatically when you complete account activation.

                Email verification confirms access to this email
                address. It does not independently certify your
                organisation's legal identity.

                For your security, do not share your activation
                link or password with anyone.

                If you did not request this account, you may
                safely ignore this email.

                Kind regards,
                The WorkTrail Team

                WorkTrail
                Digital Workplace Learning & Internship Management

                This is an automated service email.
                """.formatted(activationLink);

        sendEmail(

                email,

                "Activate your WorkTrail account",

                message
        );
    }

    // =========================================================
    // REGISTRATION REJECTION EMAIL
    // =========================================================

    public void sendRejectionEmail(String email) {

        String message = """
                Thank you for your interest in WorkTrail.

                Following an administrative review, your
                business registration cannot proceed.

                Any previously issued verification or
                activation links are no longer valid.

                Please contact WorkTrail support if you
                require further assistance.

                Kind regards,
                The WorkTrail Team

                WorkTrail
                Digital Workplace Learning & Internship Management

                This is an automated service email.
                """;

        sendEmail(

                email,

                "WorkTrail registration update",

                message
        );
    }

    // =========================================================
    // SECURE EMAIL DELIVERY
    // =========================================================

    private void sendEmail(
            String recipient,
            String subject,
            String message
    ) {

        try {

            SimpleMailMessage email =
                    new SimpleMailMessage();

            email.setFrom(fromAddress);

            email.setTo(recipient);

            email.setSubject("WorkTrail | " + subject);

            email.setText(message);

            mailSender.send(email);

            logger.info(
                    "Business registration email sent successfully"
            );

        } catch (Exception exception) {

            // Never log verification tokens, activation tokens
            // or sensitive email contents.

            logger.error(
                    "Business registration email delivery failed. Type: {}",
                    exception.getClass().getSimpleName()
            );
        }
    }
}