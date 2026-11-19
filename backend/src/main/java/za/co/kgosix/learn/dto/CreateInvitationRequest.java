package za.co.kgosix.learn.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import za.co.kgosix.learn.enums.UserRole;

public record CreateInvitationRequest(

        @NotBlank(message = "Full name is required")
        @Size(max = 150)
        String fullName,

        @NotBlank(message = "Email address is required")
        @Email(message = "Enter a valid email address")
        @Size(max = 255)
        String email,

        @NotNull(message = "Account role is required")
        UserRole role

) {
}