
package za.co.kgosix.learn.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import za.co.kgosix.learn.enums.LogbookAuditAction;
import za.co.kgosix.learn.enums.LogbookStatus;

import java.time.OffsetDateTime;

@Entity
@Table(name = "logbook_audit_events")
public class LogbookAuditEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "logbook_entry_id", nullable = false)
    private Long logbookEntryId;

    @Column(name = "actor_user_id", nullable = false)
    private Long actorUserId;

    @Enumerated(EnumType.STRING)
    @Column(name = "action", nullable = false, length = 20)
    private LogbookAuditAction action;

    @Enumerated(EnumType.STRING)
    @Column(name = "previous_status", length = 20)
    private LogbookStatus previousStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_status", nullable = false, length = 20)
    private LogbookStatus newStatus;

    @Column(name = "entry_version", nullable = false)
    private Long entryVersion;

    @Column(name = "feedback", columnDefinition = "TEXT")
    private String feedback;

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private OffsetDateTime createdAt;

    protected LogbookAuditEvent() {
        // Required by JPA
    }

    public LogbookAuditEvent(
            Long logbookEntryId,
            Long actorUserId,
            LogbookAuditAction action,
            LogbookStatus previousStatus,
            LogbookStatus newStatus,
            Long entryVersion,
            String feedback
    ) {

        if (logbookEntryId == null
                || actorUserId == null
                || action == null
                || newStatus == null
                || entryVersion == null
                || entryVersion < 0) {

            throw new IllegalArgumentException(
                    "Invalid logbook audit event details"
            );
        }

        this.logbookEntryId = logbookEntryId;
        this.actorUserId = actorUserId;
        this.action = action;
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
        this.entryVersion = entryVersion;
        this.feedback = feedback;
        this.createdAt = OffsetDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Long getLogbookEntryId() {
        return logbookEntryId;
    }

    public Long getActorUserId() {
        return actorUserId;
    }

    public LogbookAuditAction getAction() {
        return action;
    }

    public LogbookStatus getPreviousStatus() {
        return previousStatus;
    }

    public LogbookStatus getNewStatus() {
        return newStatus;
    }

    public Long getEntryVersion() {
        return entryVersion;
    }

    public String getFeedback() {
        return feedback;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }
}
