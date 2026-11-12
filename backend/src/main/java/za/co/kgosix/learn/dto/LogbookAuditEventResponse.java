
package za.co.kgosix.learn.dto;

import za.co.kgosix.learn.entity.LogbookAuditEvent;
import za.co.kgosix.learn.enums.LogbookAuditAction;
import za.co.kgosix.learn.enums.LogbookStatus;

import java.time.OffsetDateTime;

public record LogbookAuditEventResponse(
        Long id,
        Long logbookEntryId,
        Long actorUserId,
        LogbookAuditAction action,
        LogbookStatus previousStatus,
        LogbookStatus newStatus,
        Long entryVersion,
        String feedback,
        OffsetDateTime createdAt
) {

    public static LogbookAuditEventResponse fromEntity(
            LogbookAuditEvent event
    ) {
        return new LogbookAuditEventResponse(
                event.getId(),
                event.getLogbookEntryId(),
                event.getActorUserId(),
                event.getAction(),
                event.getPreviousStatus(),
                event.getNewStatus(),
                event.getEntryVersion(),
                event.getFeedback(),
                event.getCreatedAt()
        );
    }
}
