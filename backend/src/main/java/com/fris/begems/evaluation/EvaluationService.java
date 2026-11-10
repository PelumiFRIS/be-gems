package com.fris.begems.evaluation;

import com.fris.begems.audit.AuditAction;
import com.fris.begems.audit.AuditEntityType;
import com.fris.begems.audit.AuditLogService;
import com.fris.begems.board.BoardRepository;
import com.fris.begems.common.ApiException;
import com.fris.begems.committee.Committee;
import com.fris.begems.committee.CommitteeRepository;
import com.fris.begems.director.Director;
import com.fris.begems.director.DirectorClassification;
import com.fris.begems.director.DirectorRepository;
import com.fris.begems.evaluation.dto.AddRespondentRequest;
import com.fris.begems.evaluation.dto.CreateEvaluationRequest;
import com.fris.begems.evaluation.dto.EvaluationDetail;
import com.fris.begems.evaluation.dto.EvaluationSummary;
import com.fris.begems.evaluation.dto.ReminderResult;
import com.fris.begems.evaluation.dto.RespondentSummary;
import com.fris.begems.framework.EvaluationType;
import com.fris.begems.framework.Framework;
import com.fris.begems.framework.FrameworkService;
import com.fris.begems.framework.dto.QuestionSummary;
import com.fris.begems.notification.NotificationService;
import com.fris.begems.security.AppUserPrincipal;
import com.fris.begems.user.User;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EvaluationService {


    private final EvaluationRepository evaluationRepository;
    private final EvaluationRespondentRepository respondentRepository;
    private final BoardRepository boardRepository;
    private final DirectorRepository directorRepository;
    private final FrameworkService frameworkService;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;
    private final CommitteeRepository committeeRepository;
    private final EvaluationSubjects subjects;

    public EvaluationService(EvaluationRepository evaluationRepository,
            EvaluationRespondentRepository respondentRepository, BoardRepository boardRepository,
            DirectorRepository directorRepository, FrameworkService frameworkService,
            AuditLogService auditLogService, NotificationService notificationService,
            CommitteeRepository committeeRepository, EvaluationSubjects subjects) {
        this.committeeRepository = committeeRepository;
        this.subjects = subjects;
        this.evaluationRepository = evaluationRepository;
        this.respondentRepository = respondentRepository;
        this.boardRepository = boardRepository;
        this.directorRepository = directorRepository;
        this.frameworkService = frameworkService;
        this.auditLogService = auditLogService;
        this.notificationService = notificationService;
    }

    public List<EvaluationSummary> listForBoard(AppUserPrincipal principal, UUID boardId) {
        requireBoardInOrganization(principal, boardId);
        return evaluationRepository.findByBoardId(boardId).stream()
                .map(evaluation -> EvaluationSummary.from(evaluation, subjects.nameOf(evaluation)))
                .toList();
    }

    public EvaluationDetail getDetail(AppUserPrincipal principal, UUID evaluationId) {
        Evaluation evaluation = requireEvaluationInOrganization(principal, evaluationId);
        List<EvaluationRespondent> evaluationRespondents = respondentRepository.findByEvaluationId(evaluationId);

        Map<UUID, String> directorNamesById = directorNamesByIdFor(
                evaluationRespondents.stream().map(EvaluationRespondent::getDirectorId));

        List<RespondentSummary> respondents = evaluationRespondents.stream()
                .map(r -> RespondentSummary.from(r, directorNamesById.get(r.getDirectorId())))
                .toList();
        return new EvaluationDetail(EvaluationSummary.from(evaluation, subjects.nameOf(evaluation)), respondents);
    }

    private Map<UUID, String> directorNamesByIdFor(Stream<UUID> directorIds) {
        List<UUID> ids = directorIds.filter(Objects::nonNull).distinct().toList();
        return directorRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Director::getId, Director::getName));
    }

    @Transactional
    public EvaluationSummary create(AppUserPrincipal principal, CreateEvaluationRequest request) {
        requireBoardInOrganization(principal, request.boardId());

        EvaluationType type = request.evaluationType();
        if (type != EvaluationType.DIRECTOR_PEER && request.subjectDirectorId() != null) {
            throw ApiException.badRequest("Only a Director Peer-to-Peer evaluation takes a subject director");
        }
        if (type != EvaluationType.COMMITTEE && request.subjectCommitteeId() != null) {
            throw ApiException.badRequest("Only a Committee evaluation takes a committee");
        }

        UUID subjectDirectorId = request.subjectDirectorId();
        UUID subjectCommitteeId = null;
        switch (type) {
            case DIRECTOR_PEER -> {
                if (subjectDirectorId == null) {
                    throw ApiException.badRequest("A Director Peer-to-Peer evaluation needs a subject director");
                }
                requireDirectorOnBoard(principal, subjectDirectorId, request.boardId());
            }
            case COMMITTEE -> {
                if (request.subjectCommitteeId() == null) {
                    throw ApiException.badRequest("A Committee evaluation needs a committee");
                }
                Committee committee = committeeRepository
                        .findByIdAndOrganizationId(request.subjectCommitteeId(), principal.getOrganizationId())
                        .orElseThrow(() -> ApiException.notFound("Committee not found"));
                if (!committee.getBoardId().equals(request.boardId())) {
                    throw ApiException.badRequest("That committee is not on this board");
                }
                subjectCommitteeId = committee.getId();
            }
            case CHAIRMAN -> subjectDirectorId = directorRepository.findByBoardId(request.boardId()).stream()
                    .filter(d -> d.getClassification() == DirectorClassification.CHAIRMAN)
                    .map(Director::getId)
                    .findFirst()
                    .orElseThrow(() -> ApiException.badRequest(
                            "Mark a director as Chairman in Board Setup before creating a Chairman evaluation"));
            case BOARD -> { }
        }

        Framework framework = request.frameworkId() != null
                ? frameworkService.requireActiveFramework(request.frameworkId())
                : frameworkService.frameworkFor(principal.getOrganizationId());

        Evaluation evaluation = Evaluation.create(principal.getOrganizationId(), request.boardId(),
                framework.getId(), type, subjectDirectorId, request.year());
        evaluation.setSubjectCommitteeId(subjectCommitteeId);
        evaluationRepository.save(evaluation);

        auditLogService.record(principal, AuditAction.EVALUATION_CREATED, AuditEntityType.EVALUATION,
                evaluation.getId(),
                "Created a " + type + " evaluation for " + request.year());

        return EvaluationSummary.from(evaluation, subjects.nameOf(evaluation));
    }

    @Transactional
    public EvaluationDetail addRespondent(AppUserPrincipal principal, UUID evaluationId,
            AddRespondentRequest request) {
        Evaluation evaluation = requireEvaluationInOrganization(principal, evaluationId);
        if (evaluation.getStatus() != EvaluationStatus.DRAFT && evaluation.getStatus() != EvaluationStatus.LAUNCHED) {
            throw ApiException.conflict("Respondents can only be added while the evaluation is open");
        }
        requireDirectorOnBoard(principal, request.directorId(), evaluation.getBoardId());
        if (respondentRepository.existsByEvaluationIdAndDirectorId(evaluationId, request.directorId())) {
            throw ApiException.conflict("This director is already a respondent on this evaluation");
        }

        EvaluationRespondent respondent = EvaluationRespondent.create(evaluationId, request.directorId(),
                request.confidentialityMode());
        respondentRepository.save(respondent);

        auditLogService.record(principal, AuditAction.EVALUATION_RESPONDENT_ADDED, AuditEntityType.EVALUATION,
                evaluation.getId(), "Added a respondent" + (evaluation.getStatus() == EvaluationStatus.LAUNCHED
                        ? " to the launched evaluation" : ""));

        if (evaluation.getStatus() == EvaluationStatus.LAUNCHED) {
            String subjectName = subjects.nameOf(evaluation);
            notificationService.notifyEvaluationLaunched(evaluation, subjectName,
                    notificationService.respondentUsers(List.of(respondent)));
        }

        return getDetail(principal, evaluationId);
    }

    /** Cancels an invite. Allowed any time before the respondent has submitted; blocked after. */
    @Transactional
    public EvaluationDetail removeRespondent(AppUserPrincipal principal, UUID evaluationId, UUID directorId) {
        Evaluation evaluation = requireEvaluationInOrganization(principal, evaluationId);
        EvaluationRespondent respondent = respondentRepository.findByEvaluationIdAndDirectorId(evaluationId,
                directorId).orElseThrow(() -> ApiException.notFound("This director is not a respondent on this evaluation"));
        if (respondent.getStatus() == RespondentStatus.SUBMITTED) {
            throw ApiException.conflict("This respondent has already submitted, so they can't be uninvited");
        }

        respondentRepository.delete(respondent);

        auditLogService.record(principal, AuditAction.EVALUATION_RESPONDENT_REMOVED, AuditEntityType.EVALUATION,
                evaluation.getId(), "Uninvited a respondent");

        return getDetail(principal, evaluationId);
    }

    /** Sets or changes the deadline respondents are asked to submit by. Allowed until the evaluation closes. */
    @Transactional
    public EvaluationSummary setDueDate(AppUserPrincipal principal, UUID evaluationId, LocalDate dueDate) {
        Evaluation evaluation = requireEvaluationInOrganization(principal, evaluationId);
        if (evaluation.getStatus() == EvaluationStatus.CLOSED || evaluation.getStatus() == EvaluationStatus.SCORED) {
            throw ApiException.conflict("The due date can't be changed once the evaluation is closed");
        }

        evaluation.setDueDate(dueDate);
        evaluationRepository.save(evaluation);

        auditLogService.record(principal, AuditAction.EVALUATION_DUE_DATE_SET, AuditEntityType.EVALUATION,
                evaluation.getId(), dueDate == null ? "Cleared the response deadline"
                        : "Set the response deadline to " + dueDate);

        return EvaluationSummary.from(evaluation, subjects.nameOf(evaluation));
    }

    /** The survey questions for this evaluation's framework and type, for the Company Secretary/Evaluator to preview. */
    public List<QuestionSummary> getQuestions(AppUserPrincipal principal, UUID evaluationId) {
        Evaluation evaluation = requireEvaluationInOrganization(principal, evaluationId);
        return frameworkService.getQuestionsForFramework(evaluation.getFrameworkId(), evaluation.getEvaluationType());
    }

    @Transactional
    public EvaluationSummary launch(AppUserPrincipal principal, UUID evaluationId) {
        Evaluation evaluation = requireEvaluationInOrganization(principal, evaluationId);
        if (evaluation.getStatus() != EvaluationStatus.DRAFT) {
            throw ApiException.conflict("Only a draft evaluation can be launched");
        }
        List<EvaluationRespondent> respondents = respondentRepository.findByEvaluationId(evaluationId);
        if (respondents.isEmpty()) {
            throw ApiException.badRequest("Add at least one respondent before launching");
        }

        evaluation.setStatus(EvaluationStatus.LAUNCHED);
        evaluation.setStartDate(LocalDate.now());
        evaluationRepository.save(evaluation);

        auditLogService.record(principal, AuditAction.EVALUATION_LAUNCHED, AuditEntityType.EVALUATION,
                evaluation.getId(), "Launched the evaluation to " + respondents.size() + " respondent(s)");

        String subjectName = subjects.nameOf(evaluation);
        notificationService.notifyEvaluationLaunched(evaluation, subjectName,
                notificationService.respondentUsers(respondents));

        return EvaluationSummary.from(evaluation, subjectName);
    }

    /** Reminds every respondent who hasn't submitted yet; returns how many could be reached. */
    @Transactional
    public ReminderResult sendReminders(AppUserPrincipal principal, UUID evaluationId) {
        Evaluation evaluation = requireEvaluationInOrganization(principal, evaluationId);
        if (evaluation.getStatus() != EvaluationStatus.LAUNCHED) {
            throw ApiException.conflict("Reminders can only be sent while the evaluation is open");
        }
        List<EvaluationRespondent> outstanding = respondentRepository.findByEvaluationId(evaluationId).stream()
                .filter(r -> r.getStatus() != RespondentStatus.SUBMITTED)
                .toList();
        if (outstanding.isEmpty()) {
            throw ApiException.conflict("Every respondent has already submitted");
        }
        List<User> recipients = notificationService.respondentUsers(outstanding);
        notificationService.notifyEvaluationReminder(evaluation, subjects.nameOf(evaluation), recipients);

        auditLogService.record(principal, AuditAction.EVALUATION_REMINDER_SENT, AuditEntityType.EVALUATION,
                evaluation.getId(), "Sent a reminder to " + recipients.size() + " respondent(s)");

        return new ReminderResult(recipients.size(), outstanding.size() - recipients.size());
    }

    @Transactional
    public EvaluationSummary close(AppUserPrincipal principal, UUID evaluationId) {
        Evaluation evaluation = requireEvaluationInOrganization(principal, evaluationId);
        if (evaluation.getStatus() != EvaluationStatus.LAUNCHED) {
            throw ApiException.conflict("Only a launched evaluation can be closed");
        }

        Instant now = Instant.now();
        for (EvaluationRespondent respondent : respondentRepository.findByEvaluationId(evaluationId)) {
            if (respondent.getStatus() != RespondentStatus.SUBMITTED) {
                respondent.setStatus(RespondentStatus.SUBMITTED);
                respondent.setSubmittedAt(now);
                respondentRepository.save(respondent);
            }
        }

        evaluation.setStatus(EvaluationStatus.CLOSED);
        evaluation.setCloseDate(LocalDate.now());
        evaluationRepository.save(evaluation);

        auditLogService.record(principal, AuditAction.EVALUATION_CLOSED, AuditEntityType.EVALUATION,
                evaluation.getId(), "Closed the evaluation");

        return EvaluationSummary.from(evaluation, subjects.nameOf(evaluation));
    }

    Evaluation requireEvaluationInOrganization(AppUserPrincipal principal, UUID evaluationId) {
        return evaluationRepository.findByIdAndOrganizationId(evaluationId, principal.getOrganizationId())
                .orElseThrow(() -> ApiException.notFound("Evaluation not found"));
    }

    private void requireBoardInOrganization(AppUserPrincipal principal, UUID boardId) {
        boardRepository.findByIdAndOrganizationId(boardId, principal.getOrganizationId())
                .orElseThrow(() -> ApiException.notFound("Board not found"));
    }

    private void requireDirectorOnBoard(AppUserPrincipal principal, UUID directorId, UUID boardId) {
        Director director = directorRepository.findByIdAndOrganizationId(directorId, principal.getOrganizationId())
                .orElseThrow(() -> ApiException.notFound("Director not found"));
        if (!director.getBoardId().equals(boardId)) {
            throw ApiException.badRequest("That director is not on this board");
        }
    }
}
