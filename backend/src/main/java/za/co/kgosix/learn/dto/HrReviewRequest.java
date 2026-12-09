package za.co.kgosix.learn.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import za.co.kgosix.learn.enums.HrReviewDecision;

public record HrReviewRequest(
    @NotNull HrReviewDecision decision,
    @Size(max = 2000) String feedback
) {}
