
package za.co.kgosix.learn.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateOrganisationRequest(

        @NotBlank(message = "Organisation name is required")
        @Size(
                max = 150,
                message = "Name must not exceed 150 characters"
        )
        String name,

        @NotBlank(message = "Contact email is required")
        @Email(message = "Enter a valid email address")
        @Size(
                max = 255,
                message = "Email must not exceed 255 characters"
        )
        String contactEmail

) {
}

