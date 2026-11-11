
package za.co.kgosix.learn.bootstrap;

import java.nio.charset.StandardCharsets;

public final class AdminPasswordValidator {

    private AdminPasswordValidator() {
    }

    public static void validate(String password) {

        if (password == null) {
            throw new IllegalArgumentException(
                    "Administrator password is required"
            );
        }

        int characterCount = password.codePointCount(
                0,
                password.length()
        );

        if (characterCount < 12) {
            throw new IllegalArgumentException(
                    "Administrator password must contain at least 12 characters"
            );
        }

        int byteCount = password.getBytes(
                StandardCharsets.UTF_8
        ).length;

        if (byteCount > 72) {
            throw new IllegalArgumentException(
                    "Administrator password must not exceed 72 UTF-8 bytes"
            );
        }
    }
}
