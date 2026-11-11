
package za.co.kgosix.learn.config;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordEncoderTest {

    private final PasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder(12);

    @Test
    void shouldHashPassword() {

        String password = "TestPassword123!";

        String hashedPassword =
                passwordEncoder.encode(password);

        assertNotNull(hashedPassword);
        assertNotEquals(password, hashedPassword);
        assertTrue(hashedPassword.startsWith("$2"));
    }

    @Test
    void shouldMatchCorrectPassword() {

        String password = "TestPassword123!";

        String hashedPassword =
                passwordEncoder.encode(password);

        assertTrue(
                passwordEncoder.matches(
                        password,
                        hashedPassword
                )
        );
    }

    @Test
    void shouldRejectIncorrectPassword() {

        String password = "TestPassword123!";

        String hashedPassword =
                passwordEncoder.encode(password);

        assertFalse(
                passwordEncoder.matches(
                        "WrongPassword123!",
                        hashedPassword
                )
        );
    }
}
