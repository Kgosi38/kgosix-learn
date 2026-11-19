package za.co.kgosix.learn.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AcceptInvitationRequest(

        @NotBlank(message = "Invitation token is required")
        @Pattern(
                regexp = "^[0-9a-f]{64}$",
                message = "Invalid invitation token"
        )
        String token,

        @NotBlank(message = "Password is required")
        @Size(
                min = 12,
                max = 72,
                message = "Password must contain 12 to 72 characters"
        )
        String password,

        @NotBlank(message = "Password confirmation is required")
        @Size(min = 12, max = 72)
        String confirmPassword

) {
}