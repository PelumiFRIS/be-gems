package com.fris.begems.evaluation.dto;

import com.fris.begems.approval.ReportStage;
import com.fris.begems.evaluation.Evaluation;
import com.fris.begems.evaluation.EvaluationStatus;
import com.fris.begems.framework.EvaluationType;
import java.time.LocalDate;
import java.util.UUID;

/** {@code subjectName} is the director or committee under review, whichever the evaluation has. */
public record EvaluationSummary(
        UUID id,
        UUID boardId,
        UUID frameworkId,
        EvaluationType evaluationType,
        UUID subjectDirectorId,
        String subjectDirectorName,
        int year,
        EvaluationStatus status,
        LocalDate startDate,
        LocalDate closeDate,
        LocalDate dueDate,
        ReportStage reportStage,
        UUID subjectCommitteeId,
        String subjectName) {

    public static EvaluationSummary from(Evaluation evaluation, String subjectName) {
        return new EvaluationSummary(
                evaluation.getId(),
                evaluation.getBoardId(),
                evaluation.getFrameworkId(),
                evaluation.getEvaluationType(),
                evaluation.getSubjectDirectorId(),
                evaluation.getSubjectDirectorId() == null ? null : subjectName,
                evaluation.getYear(),
                evaluation.getStatus(),
                evaluation.getStartDate(),
                evaluation.getCloseDate(),
                evaluation.getDueDate(),
                evaluation.getReportStage(),
                evaluation.getSubjectCommitteeId(),
                subjectName);
    }
}
