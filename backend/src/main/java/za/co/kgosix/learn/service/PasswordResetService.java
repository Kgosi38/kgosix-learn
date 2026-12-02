package za.co.kgosix.learn.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import za.co.kgosix.learn.entity.PasswordResetToken;
import za.co.kgosix.learn.entity.User;
import za.co.kgosix.learn.repository.PasswordResetTokenRepository;
import za.co.kgosix.learn.repository.UserRepository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.Locale;

@Service
public class PasswordResetService {

    private static final Logger logger =
            LoggerFactory.getLogger(
                    PasswordResetService.class
            );

    private static final int TOKEN_BYTES = 32;
    private static final int EXPIRY_MINUTES = 15;

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final BrevoEmailService brevoEmailService;

    private final SecureRandom secureRandom =
            new SecureRandom();

    private final String frontendUrl;

    public PasswordResetService(
            UserRepository userRepository,
            PasswordResetTokenRepository tokenRepository,
            PasswordEncoder passwordEncoder,
            BrevoEmailService brevoEmailService,

            @Value("${worktrail.frontend-url}")
            String frontendUrl
    ) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.brevoEmailService = brevoEmailService;

        this.frontendUrl =
                frontendUrl.replaceAll("/+$", "");
    }

    // =========================================================
    // REQUEST PASSWORD RESET
    // =========================================================

    @Transactional
    public void requestPasswordReset(String email) {

        if (email == null || email.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A valid email address is required"
            );
        }

        String normalizedEmail =
                email.trim().toLowerCase(Locale.ROOT);

        User user = userRepository
                .findByEmailIgnoreCase(normalizedEmail)
                .orElse(null);

        // Never reveal whether an account exists.
        if (user == null || !user.isEnabled()) {
            return;
        }

        // Invalidate previous reset links.
        tokenRepository.deleteByUserId(user.getId());
        tokenRepository.flush();

        byte[] randomBytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(randomBytes);

        String rawToken =
                HexFormat.of().formatHex(randomBytes);

        String tokenHash = hashToken(rawToken);

        PasswordResetToken resetToken =
                new PasswordResetToken(
                        user.getId(),
                        tokenHash,
                        OffsetDateTime.now()
                                .plusMinutes(EXPIRY_MINUTES)
                );

        tokenRepository.saveAndFlush(resetToken);

        String resetLink =
                frontendUrl
                        + "/reset-password?token="
                        + rawToken;

        String recipient = user.getEmail();

        String message =
                "Hello " + user.getFullName() + ",\n\n"
                        + "We received a request to reset your "
                        + "WorkTrail password.\n\n"
                        + "Use the following secure link:\n"
                        + resetLink + "\n\n"
                        + "This link expires in 15 minutes "
                        + "and can only be used once.\n\n"
                        + "If you did not request this, "
                        + "you can ignore this email.\n\n"
                        + "Kind regards,\n"
                        + "WorkTrail Team";

        // Send only after the reset token is committed.
        TransactionSynchronizationManager
                .registerSynchronization(
                        new TransactionSynchronization() {

                            @Override
                            public void afterCommit() {

                                boolean accepted =
                                        brevoEmailService.sendEmail(
                                                recipient,
                                                "WorkTrail | Reset your password",
                                                message
                                        );

                                if (accepted) {
                                    logger.info(
                                            "Password reset email accepted by Brevo"
                                    );
                                } else {
                                    logger.error(
                                            "Password reset email delivery failed"
                                    );
                                }
                            }
                        }
                );
    }

    // =========================================================
    // RESET PASSWORD
    // =========================================================

    @Transactional
    public void resetPassword(
            String rawToken,
            String newPassword
    ) {

        if (rawToken == null
                || !rawToken.matches("[0-9a-fA-F]{64}")) {

            throw invalidToken();
        }

        if (newPassword == null
                || newPassword.length() < 12
                || newPassword.length() > 128) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password must contain between "
                            + "12 and 128 characters"
            );
        }

        String tokenHash = hashToken(
                rawToken.toLowerCase(Locale.ROOT)
        );

        PasswordResetToken token = tokenRepository
                .findByTokenHashForUpdate(tokenHash)
                .orElseThrow(this::invalidToken);

        if (!token.isValid()) {
            throw invalidToken();
        }

        User user = userRepository
                .findById(token.getUserId())
                .orElseThrow(this::invalidToken);

        if (!user.isEnabled()) {
            throw invalidToken();
        }

        user.setPasswordHash(
                passwordEncoder.encode(newPassword)
        );

        userRepository.save(user);

        // Mark the token as consumed.
        token.markAsUsed();
        tokenRepository.save(token);

        // Invalidate any other reset links.
        tokenRepository.deleteByUserId(user.getId());
    }

    // =========================================================
    // SECURE TOKEN HASHING
    // =========================================================

    private String hashToken(String token) {

        try {

            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    token.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException ex) {

            throw new IllegalStateException(
                    "SHA-256 is unavailable",
                    ex
            );
        }
    }

    private ResponseStatusException invalidToken() {

        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid or expired password reset link"
        );
    }
}