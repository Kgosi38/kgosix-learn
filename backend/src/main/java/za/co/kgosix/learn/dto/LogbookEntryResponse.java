
package za.co.kgosix.learn.dto;

import za.co.kgosix.learn.entity.LogbookEntry;
import za.co.kgosix.learn.enums.LogbookStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public record LogbookEntryResponse(

        Long id,

        Long internshipId,

        LocalDate entryDate,

        String activities,

        BigDecimal hoursWorked,

        LogbookStatus status,

        String supervisorFeedback,

        OffsetDateTime reviewedAt,

        OffsetDateTime createdAt,

        OffsetDateTime updatedAt,

        Long version

) {

    public static LogbookEntryResponse fromEntity(
            LogbookEntry entry
    ) {

        return new LogbookEntryResponse(
                entry.getId(),
                entry.getInternshipId(),
                entry.getEntryDate(),
                entry.getActivities(),
                entry.getHoursWorked(),
                entry.getStatus(),
                entry.getSupervisorFeedback(),
                entry.getReviewedAt(),
                entry.getCreatedAt(),
                entry.getUpdatedAt(),
                entry.getVersion()
        );
    }
}
