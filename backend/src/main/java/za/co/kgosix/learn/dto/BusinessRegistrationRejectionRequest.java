package za.co.kgosix.learn.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BusinessRegistrationRejectionRequest(

        @NotBlank(message = "A rejection reason is required")
        @Size(
                min = 5,
                max = 500,
                message = "Reason must contain 5 to 500 characters"
        )
        String reason

) {
}