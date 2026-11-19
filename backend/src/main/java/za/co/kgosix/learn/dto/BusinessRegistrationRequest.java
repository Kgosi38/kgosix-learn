package za.co.kgosix.learn.dto;

import jakarta.validation.constraints.*;

public record BusinessRegistrationRequest(

        @NotBlank(message = "Organisation name is required")
        @Size(max = 150)
        String organisationName,

        @NotBlank(message = "Registration number is required")
        @Size(max = 50)
        String registrationNumber,

        @NotBlank(message = "Industry is required")
        @Size(max = 100)
        String industry,

        @NotBlank(message = "Contact number is required")
        @Size(max = 30)
        String contactNumber,

        @NotNull(message = "Estimated number of interns is required")
        @Min(0)
        @Max(100000)
        Integer estimatedInterns,

        @NotBlank(message = "Representative name is required")
        @Size(max = 150)
        String representativeName,

        @NotBlank(message = "Business email is required")
        @Email(message = "Enter a valid email address")
        @Size(max = 255)
        String email,

        @NotNull
        @AssertTrue(message = "You must accept the Terms and Conditions")
        Boolean termsAccepted,

        @NotNull
        @AssertTrue(message = "You must acknowledge the Privacy Policy")
        Boolean privacyAcknowledged,

        @NotNull
        @AssertTrue(message = "You must be authorised to register this organisation")
        Boolean representativeAuthorised,

        @NotBlank(message = "Terms version is required")
        @Size(max = 30)
        String termsVersion,

        @NotBlank(message = "Privacy Policy version is required")
        @Size(max = 30)
        String privacyPolicyVersion

) {
}