
package za.co.kgosix.learn.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RejectLogbookEntryRequest(

        @NotBlank(message = "Rejection feedback is required")
        @Size(
                max = 10000,
                message = "Feedback must not exceed 10000 characters"
        )
        String feedback

) {
}
