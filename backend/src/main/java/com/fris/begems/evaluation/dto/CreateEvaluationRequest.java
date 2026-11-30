package com.fris.begems.evaluation.dto;

import com.fris.begems.framework.EvaluationType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/**
 * {@code subjectDirectorId} is for peer evaluations, {@code subjectCommitteeId} for committee evaluations.
 * {@code frameworkId} overrides the organisation's default framework for this evaluation only; null uses the
 * default.
 */
public record CreateEvaluationRequest(
        @NotNull UUID boardId,
        @NotNull EvaluationType evaluationType,
        UUID subjectDirectorId,
        @Min(2000) int year,
        UUID subjectCommitteeId,
        UUID frameworkId) {

    public CreateEvaluationRequest(UUID boardId, EvaluationType evaluationType, UUID subjectDirectorId, int year) {
        this(boardId, evaluationType, subjectDirectorId, year, null, null);
    }

    public CreateEvaluationRequest(UUID boardId, EvaluationType evaluationType, UUID subjectDirectorId, int year,
            UUID subjectCommitteeId) {
        this(boardId, evaluationType, subjectDirectorId, year, subjectCommitteeId, null);
    }
}
