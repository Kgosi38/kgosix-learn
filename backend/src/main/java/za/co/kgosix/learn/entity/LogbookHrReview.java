package za.co.kgosix.learn.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import za.co.kgosix.learn.enums.HrReviewDecision;

@Entity
@Table(name = "logbook_hr_reviews")
public class LogbookHrReview {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "logbook_entry_id", nullable = false)
    private Long logbookEntryId;
    @Column(name = "reviewer_user_id", nullable = false)
    private Long reviewerUserId;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private HrReviewDecision decision;
    @Column(columnDefinition = "TEXT")
    private String feedback;
    @Column(name = "supersedes_review_id")
    private Long supersedesReviewId;
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;
    protected LogbookHrReview() {}
    public LogbookHrReview(Long entryId, Long reviewerId, HrReviewDecision decision, String feedback, Long supersedesId) {
        this.logbookEntryId = entryId; this.reviewerUserId = reviewerId; this.decision = decision;
        this.feedback = feedback; this.supersedesReviewId = supersedesId; this.createdAt = OffsetDateTime.now();
    }
    public Long getId() { return id; }
    public Long getLogbookEntryId() { return logbookEntryId; }
    public Long getReviewerUserId() { return reviewerUserId; }
    public HrReviewDecision getDecision() { return decision; }
    public String getFeedback() { return feedback; }
    public Long getSupersedesReviewId() { return supersedesReviewId; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
