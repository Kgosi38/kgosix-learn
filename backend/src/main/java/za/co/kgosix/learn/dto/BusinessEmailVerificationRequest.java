package za.co.kgosix.learn.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record BusinessEmailVerificationRequest(

        @NotBlank(message = "Verification token is required")
        @Pattern(
                regexp = "^[0-9a-f]{64}$",
                message = "Invalid verification token"
        )
        String token

) {
}