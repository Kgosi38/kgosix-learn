package za.co.kgosix.learn.service;

import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.regex.Pattern;

@Service
public class RegistrationTokenService {

    private static final int TOKEN_BYTES = 32;

    private static final Pattern TOKEN_PATTERN =
            Pattern.compile("^[0-9a-f]{64}$");

    private final SecureRandom secureRandom =
            new SecureRandom();

    public String generateToken() {

        byte[] tokenBytes = new byte[TOKEN_BYTES];

        secureRandom.nextBytes(tokenBytes);

        return HexFormat.of().formatHex(tokenBytes);
    }

    public boolean isValidTokenFormat(String token) {

        return token != null &&
                TOKEN_PATTERN.matcher(token).matches();
    }

    public String hashToken(String token) {

        if (!isValidTokenFormat(token)) {
            throw new IllegalArgumentException(
                    "Invalid registration token"
            );
        }

        try {

            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hashedToken = digest.digest(
                    token.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hashedToken);

        } catch (NoSuchAlgorithmException exception) {

            throw new IllegalStateException(
                    "Unable to hash registration token",
                    exception
            );
        }
    }
}