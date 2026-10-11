package com.fris.begems.report;

import com.fris.begems.approval.BoardReportAccess;
import com.fris.begems.approval.ReportStage;
import com.fris.begems.audit.AuditAction;
import com.fris.begems.audit.AuditEntityType;
import com.fris.begems.audit.AuditLogService;
import com.fris.begems.common.ApiException;
import com.fris.begems.evaluation.Evaluation;
import com.fris.begems.evaluation.EvaluationRepository;
import com.fris.begems.framework.EvaluationType;
import com.fris.begems.report.dto.NarrativeRequest;
import com.fris.begems.report.dto.NarrativeSummary;
import com.fris.begems.report.dto.ReportNarratives;
import com.fris.begems.security.AppUserPrincipal;
import com.fris.begems.user.Role;
import com.fris.begems.user.UserRepository;
import java.time.Instant;
import java.util.Arrays;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Staff may rewrite the narrative sections of a Board Evaluation Report while it is a draft. Once the report is
 * approved the stored final version is what everyone reads, so the text is locked.
 */
@Service
public class ReportNarrativeService {

    private final EvaluationRepository evaluationRepository;
    private final ReportNarrativeRepository narrativeRepository;
    private final ReportService reportService;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    public ReportNarrativeService(EvaluationRepository evaluationRepository,
            ReportNarrativeRepository narrativeRepository, ReportService reportService, UserRepository userRepository,
            AuditLogService auditLogService) {
        this.evaluationRepository = evaluationRepository;
        this.narrativeRepository = narrativeRepository;
        this.reportService = reportService;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public ReportNarratives list(AppUserPrincipal principal, UUID evaluationId) {
        Evaluation evaluation = evaluationRepository
                .findByIdAndOrganizationId(evaluationId, principal.getOrganizationId())
                .orElseThrow(() -> ApiException.notFound("Evaluation not found"));
        requireBoardReport(principal, evaluation);
        return toNarratives(principal, evaluation);
    }

    @Transactional
    public ReportNarratives update(AppUserPrincipal principal, UUID evaluationId, NarrativeSection section,
            NarrativeRequest request) {
        Evaluation evaluation = lockEditable(principal, evaluationId);
        ReportNarrative narrative = narrativeRepository.findByEvaluationIdAndSection(evaluationId, section)
                .orElseGet(() -> ReportNarrative.create(evaluation.getOrganizationId(), evaluationId, section));
        narrative.setText(request.text().strip());
        narrative.setUpdatedByName(actorName(principal));
        narrative.setUpdatedAt(Instant.now());
        narrativeRepository.save(narrative);
        auditLogService.record(principal, AuditAction.REPORT_NARRATIVE_UPDATED, AuditEntityType.EVALUATION,
                evaluationId, "Edited the " + section.title() + " section of the board evaluation report");
        return toNarratives(principal, evaluation);
    }

    @Transactional
    public ReportNarratives reset(AppUserPrincipal principal, UUID evaluationId, NarrativeSection section) {
        Evaluation evaluation = lockEditable(principal, evaluationId);
        narrativeRepository.findByEvaluationIdAndSection(evaluationId, section).ifPresent(narrative -> {
            narrativeRepository.delete(narrative);
            auditLogService.record(principal, AuditAction.REPORT_NARRATIVE_RESET, AuditEntityType.EVALUATION,
                    evaluationId, "Restored the generated " + section.title()
                            + " section of the board evaluation report");
        });
        return toNarratives(principal, evaluation);
    }

    private Evaluation lockEditable(AppUserPrincipal principal, UUID evaluationId) {
        Evaluation evaluation = evaluationRepository
                .lockByIdAndOrganizationId(evaluationId, principal.getOrganizationId())
                .orElseThrow(() -> ApiException.notFound("Evaluation not found"));
        requireBoardReport(principal, evaluation);
        if (evaluation.getReportStage() == ReportStage.FINAL) {
            throw ApiException.conflict(lockedReason(principal, evaluation));
        }
        if (!canEdit(principal)) {
            throw ApiException.forbidden(lockedReason(principal, evaluation));
        }
        return evaluation;
    }

    private static void requireBoardReport(AppUserPrincipal principal, Evaluation evaluation) {
        if (!BoardReportAccess.isStaff(principal)) {
            throw ApiException.forbidden("The report text is managed by the Company Secretary and Evaluators");
        }
        if (evaluation.getEvaluationType() != EvaluationType.BOARD) {
            throw ApiException.conflict("Only the Board Evaluation Report has editable text");
        }
        if (evaluation.getReportStage() == null) {
            throw ApiException.conflict("The report text can be edited once scores have been calculated");
        }
    }

    private static boolean canEdit(AppUserPrincipal principal) {
        return principal.actsAs(Role.COMPANY_SECRETARY) || principal.actsAs(Role.EVALUATOR);
    }

    private static String lockedReason(AppUserPrincipal principal, Evaluation evaluation) {
        if (evaluation.getReportStage() == ReportStage.FINAL) {
            return "The report has been approved, so its text can no longer be changed";
        }
        return canEdit(principal) ? null : "Only an Evaluator or the Company Secretary can change the report text";
    }

    private ReportNarratives toNarratives(AppUserPrincipal principal, Evaluation evaluation) {
        Map<NarrativeSection, String> generated = reportService.defaultNarratives(evaluation);
        Map<NarrativeSection, ReportNarrative> edited = narrativeRepository.findByEvaluationId(evaluation.getId())
                .stream().collect(Collectors.toMap(ReportNarrative::getSection, Function.identity()));
        String locked = lockedReason(principal, evaluation);
        return new ReportNarratives(locked == null, locked, Arrays.stream(NarrativeSection.values())
                .map(section -> {
                    ReportNarrative custom = edited.get(section);
                    return new NarrativeSummary(section, section.title(), generated.get(section),
                            custom == null ? null : custom.getText(),
                            custom == null ? null : custom.getUpdatedByName(),
                            custom == null ? null : custom.getUpdatedAt());
                })
                .toList());
    }

    private String actorName(AppUserPrincipal principal) {
        return userRepository.findById(principal.getUserId())
                .map(u -> (u.getFirstName() + " " + u.getLastName()).trim())
                .orElse("Unknown user");
    }
}
