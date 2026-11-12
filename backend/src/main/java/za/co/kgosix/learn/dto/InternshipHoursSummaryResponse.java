
package za.co.kgosix.learn.dto;

import za.co.kgosix.learn.enums.InternshipProgressStatus;

import java.math.BigDecimal;

public record InternshipHoursSummaryResponse(
        Long internshipId,
        BigDecimal requiredHours,
        BigDecimal approvedHours,
        BigDecimal pendingHours,
        BigDecimal draftHours,
        BigDecimal rejectedHours,
        BigDecimal remainingHours,
        BigDecimal completionPercentage,
        InternshipProgressStatus progressStatus
) {
}
