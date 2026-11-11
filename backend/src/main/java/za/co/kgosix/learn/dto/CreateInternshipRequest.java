
package za.co.kgosix.learn.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateInternshipRequest(

        @NotNull
        Long organisationId,

        @NotNull
        Long internId,

        @NotNull
        Long supervisorId,

        @NotBlank
        @Size(max = 150)
        String title,

        @NotNull
        LocalDate startDate,

        LocalDate endDate
) {
}
