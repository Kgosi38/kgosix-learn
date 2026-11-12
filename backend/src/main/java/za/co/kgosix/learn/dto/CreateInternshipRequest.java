
package za.co.kgosix.learn.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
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

        LocalDate endDate,

        // =====================================================
        // OPTIONAL INTERNSHIP HOURS TARGET
        // =====================================================

        @DecimalMin(
                value = "0.00",
                inclusive = false,
                message = "Required hours must be greater than zero"
        )
        @Digits(
                integer = 8,
                fraction = 2,
                message = "Required hours must have at most 8 integer digits and 2 decimal places"
        )
        BigDecimal requiredHours

) {
}
