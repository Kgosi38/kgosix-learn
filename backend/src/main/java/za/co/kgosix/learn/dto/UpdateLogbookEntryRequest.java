
package za.co.kgosix.learn.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record UpdateLogbookEntryRequest(

        @NotBlank(message = "Activities are required")
        @Size(
                max = 10000,
                message = "Activities cannot exceed 10000 characters"
        )
        String activities,

        @NotNull(message = "Hours worked are required")
        @DecimalMin(
                value = "0.01",
                message = "Hours worked must be greater than zero"
        )
        @DecimalMax(
                value = "24.00",
                message = "Hours worked cannot exceed 24"
        )
        @Digits(
                integer = 2,
                fraction = 2,
                message = "Hours worked must have at most 2 decimal places"
        )
        BigDecimal hoursWorked,

        @NotNull(message = "Version is required")
        @PositiveOrZero(message = "Version cannot be negative")
        Long version

) {
}
