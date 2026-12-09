package za.co.kgosix.learn.dto;

import java.time.OffsetDateTime;
import za.co.kgosix.learn.entity.LogbookHrReview;
import za.co.kgosix.learn.enums.HrReviewDecision;

public record HrReviewResponse(Long id, Long logbookEntryId, Long reviewerUserId, HrReviewDecision decision, String feedback, Long supersedesReviewId, OffsetDateTime createdAt) {
    public static HrReviewResponse from(LogbookHrReview r) {
        return new HrReviewResponse(r.getId(), r.getLogbookEntryId(), r.getReviewerUserId(), r.getDecision(), r.getFeedback(), r.getSupersedesReviewId(), r.getCreatedAt());
    }
}
