
package za.co.kgosix.learn.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateLogbookEntryRequest(

        @NotNull(message = "Internship ID is required")
        Long internshipId,

        @NotNull(message = "Entry date is required")
        LocalDate entryDate,

        @NotBlank(message = "Activities are required")
        @Size(
                max = 10000,
                message = "Activities cannot exceed 10000 characters"
        )
        String activities,

        @NotNull(message = "Hours worked are required")
        @DecimalMin(
                value = "0.00",
                inclusive = false,
                message = "Hours worked must be greater than zero"
        )
        @DecimalMax(
                value = "24.00",
                message = "Hours worked cannot exceed 24"
        )
        @Digits(
                integer = 3,
                fraction = 2,
                message = "Hours worked can have at most two decimal places"
        )
        BigDecimal hoursWorked

) {
}
