
package za.co.kgosix.learn.bootstrap;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AdminPasswordValidatorTest {

    @Test
    void shouldAcceptValidPassword() {

        assertDoesNotThrow(
                () -> AdminPasswordValidator.validate(
                        "SecurePassword123!"
                )
        );
    }

    @Test
    void shouldRejectNullPassword() {

        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> AdminPasswordValidator.validate(null)
                );

        assertEquals(
                "Administrator password is required",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectShortPassword() {

        assertThrows(
                IllegalArgumentException.class,
                () -> AdminPasswordValidator.validate(
                        "Short123!"
                )
        );
    }

    @Test
    void shouldRejectPasswordExceeding72Bytes() {

        String password = "A".repeat(73);

        assertThrows(
                IllegalArgumentException.class,
                () -> AdminPasswordValidator.validate(password)
        );
    }

    @Test
    void shouldRejectMultibytePasswordExceeding72Bytes() {

        String password = "é".repeat(40);

        assertThrows(
                IllegalArgumentException.class,
                () -> AdminPasswordValidator.validate(password)
        );
    }
}
