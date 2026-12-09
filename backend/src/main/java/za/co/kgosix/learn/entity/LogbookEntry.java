
package za.co.kgosix.learn.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import org.hibernate.annotations.Generated;

import za.co.kgosix.learn.enums.LogbookStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Entity
@Table(name = "logbook_entries")
public class LogbookEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "internship_id", nullable = false)
    private Long internshipId;

    @Column(name = "entry_date", nullable = false)
    private LocalDate entryDate;

    @Column(
            name = "activities",
            nullable = false,
            columnDefinition = "TEXT"
    )
    private String activities;

    @Column(
            name = "hours_worked",
            nullable = false,
            precision = 5,
            scale = 2
    )
    private BigDecimal hoursWorked;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private LogbookStatus status = LogbookStatus.DRAFT;

    @Column(
            name = "supervisor_feedback",
            columnDefinition = "TEXT"
    )
    private String supervisorFeedback;

    @Column(name = "submitted_at")
    private OffsetDateTime submittedAt;

    @Column(name = "reviewed_at")
    private OffsetDateTime reviewedAt;

    @Generated
    @Column(
            name = "created_at",
            nullable = false,
            insertable = false,
            updatable = false
    )
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    protected LogbookEntry() {
    }

    public LogbookEntry(
            Long internshipId,
            LocalDate entryDate,
            String activities,
            BigDecimal hoursWorked
    ) {
        this.internshipId = internshipId;
        this.entryDate = entryDate;
        this.activities = activities;
        this.hoursWorked = hoursWorked;
        this.status = LogbookStatus.DRAFT;
    }

    @PrePersist
    protected void onCreate() {
        updatedAt = OffsetDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = OffsetDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Long getInternshipId() {
        return internshipId;
    }

    public LocalDate getEntryDate() {
        return entryDate;
    }

    public String getActivities() {
        return activities;
    }

    public BigDecimal getHoursWorked() {
        return hoursWorked;
    }

    public LogbookStatus getStatus() {
        return status;
    }

    public String getSupervisorFeedback() {
        return supervisorFeedback;
    }

    public OffsetDateTime getSubmittedAt() {
        return submittedAt;
    }

    public OffsetDateTime getReviewedAt() {
        return reviewedAt;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    public Long getVersion() {
        return version;
    }

    public void updateDraft(
            String activities,
            BigDecimal hoursWorked
    ) {

        if (status != LogbookStatus.DRAFT
                && status != LogbookStatus.REJECTED
                && status != LogbookStatus.HR_REJECTED) {

            throw new IllegalStateException(
                    "Only draft or rejected entries can be edited"
            );
        }

        this.activities = activities;
        this.hoursWorked = hoursWorked;
        this.status = LogbookStatus.DRAFT;
        this.supervisorFeedback = null;
        this.submittedAt = null;
        this.reviewedAt = null;
    }

    public void submit() {

        if (status != LogbookStatus.DRAFT) {
            throw new IllegalStateException(
                    "Only draft entries can be submitted"
            );
        }

        this.status = LogbookStatus.SUBMITTED;
        this.submittedAt = OffsetDateTime.now();
    }

    public void approve() {

        if (status != LogbookStatus.SUBMITTED) {
            throw new IllegalStateException(
                    "Only submitted entries can be approved"
            );
        }

        this.status = LogbookStatus.APPROVED;
        this.supervisorFeedback = null;
        this.reviewedAt = OffsetDateTime.now();
    }

    public void rejectHrReview(String feedback) {
        if (status != LogbookStatus.APPROVED) {
            throw new IllegalStateException(
                    "Only supervisor-approved entries can be rejected by HR"
            );
        }
        if (feedback == null || feedback.isBlank()) {
            throw new IllegalArgumentException(
                    "HR feedback is required when rejecting verification"
            );
        }
        this.status = LogbookStatus.HR_REJECTED;
        this.reviewedAt = OffsetDateTime.now();
    }

    public void reject(String feedback) {

        if (status != LogbookStatus.SUBMITTED) {
            throw new IllegalStateException(
                    "Only submitted entries can be rejected"
            );
        }

        if (feedback == null || feedback.isBlank()) {
            throw new IllegalArgumentException(
                    "Supervisor feedback is required when rejecting"
            );
        }

        this.status = LogbookStatus.REJECTED;
        this.supervisorFeedback = feedback.trim();
        this.reviewedAt = OffsetDateTime.now();
    }
}
