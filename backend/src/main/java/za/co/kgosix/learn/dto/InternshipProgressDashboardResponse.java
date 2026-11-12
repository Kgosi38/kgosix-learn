
package za.co.kgosix.learn.dto;

import za.co.kgosix.learn.enums.InternshipProgressStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

public record InternshipProgressDashboardResponse(

        Long internshipId,

        Long organisationId,

        Long internId,

        String internName,

        Long supervisorId,

        String supervisorName,

        String internshipTitle,

        LocalDate startDate,

        LocalDate endDate,

        BigDecimal requiredHours,

        BigDecimal approvedHours,

        BigDecimal pendingHours,

        BigDecimal remainingHours,

        BigDecimal completionPercentage,

        InternshipProgressStatus progressStatus

) {
}
