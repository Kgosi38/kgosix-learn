package za.co.kgosix.learn.dto;

import za.co.kgosix.learn.enums.InternshipStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public record PlatformInternshipResponse(
        Long id,
        Long organisationId,
        String organisationName,
        Long internId,
        String internName,
        Long supervisorId,
        String supervisorName,
        String title,
        LocalDate startDate,
        LocalDate endDate,
        BigDecimal requiredHours,
        InternshipStatus status,
        OffsetDateTime createdAt
) {
}
