package com.fris.begems.framework;

import com.fris.begems.audit.AuditAction;
import com.fris.begems.audit.AuditEntityType;
import com.fris.begems.audit.AuditLogService;
import com.fris.begems.common.ApiException;
import com.fris.begems.framework.dto.DimensionSummary;
import com.fris.begems.framework.dto.FrameworkDetail;
import com.fris.begems.framework.dto.FrameworkOption;
import com.fris.begems.framework.dto.QuestionSummary;
import com.fris.begems.organization.Organization;
import com.fris.begems.organization.OrganizationRepository;
import com.fris.begems.security.AppUserPrincipal;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Frameworks are seeded via Flyway and read-only here. Each organisation chooses the framework its new
 * evaluations use; evaluations keep the framework they were created with.
 */
@Service
public class FrameworkService {

    private static final String DEFAULT_FRAMEWORK_CODE = "NCCG_2018";

    private final FrameworkRepository frameworkRepository;
    private final DimensionRepository dimensionRepository;
    private final QuestionRepository questionRepository;
    private final OrganizationRepository organizationRepository;
    private final AuditLogService auditLogService;

    public FrameworkService(FrameworkRepository frameworkRepository, DimensionRepository dimensionRepository,
            QuestionRepository questionRepository, OrganizationRepository organizationRepository,
            AuditLogService auditLogService) {
        this.frameworkRepository = frameworkRepository;
        this.dimensionRepository = dimensionRepository;
        this.questionRepository = questionRepository;
        this.organizationRepository = organizationRepository;
        this.auditLogService = auditLogService;
    }

    /** The framework the organisation's new evaluations use. */
    public Framework frameworkFor(UUID organizationId) {
        UUID selected = organizationRepository.findById(organizationId).map(Organization::getFrameworkId)
                .orElse(null);
        if (selected != null) {
            return frameworkRepository.findById(selected)
                    .orElseThrow(() -> ApiException.notFound("Governance framework not found"));
        }
        return frameworkRepository.findByCodeAndActiveTrue(DEFAULT_FRAMEWORK_CODE)
                .orElseThrow(() -> ApiException.notFound("No active governance framework is configured"));
    }

    public FrameworkDetail getActiveFramework(UUID organizationId) {
        return detail(frameworkFor(organizationId));
    }

    /** An active framework by id, for callers that let the caller choose one explicitly (e.g. per evaluation). */
    public Framework requireActiveFramework(UUID frameworkId) {
        return frameworkRepository.findById(frameworkId)
                .filter(Framework::isActive)
                .orElseThrow(() -> ApiException.notFound("Governance framework not found"));
    }

    public List<QuestionSummary> getQuestions(UUID organizationId, EvaluationType evaluationType) {
        return getQuestionsForFramework(frameworkFor(organizationId).getId(), evaluationType);
    }

    public List<QuestionSummary> getQuestionsForFramework(UUID frameworkId, EvaluationType evaluationType) {
        return questionRepository.findByFrameworkIdAndEvaluationTypeOrderByDisplayOrder(frameworkId, evaluationType)
                .stream()
                .map(QuestionSummary::from)
                .toList();
    }

    public List<FrameworkOption> list(UUID organizationId) {
        UUID selected = frameworkFor(organizationId).getId();
        return frameworkRepository.findByActiveTrueOrderByName().stream()
                .map(framework -> {
                    Map<EvaluationType, Long> counts = new EnumMap<>(EvaluationType.class);
                    for (EvaluationType type : EvaluationType.values()) {
                        counts.put(type, questionRepository.countByFrameworkIdAndEvaluationType(framework.getId(),
                                type));
                    }
                    return FrameworkOption.from(framework, framework.getId().equals(selected),
                            dimensionRepository.findByFrameworkIdOrderByDisplayOrder(framework.getId()).size(),
                            counts);
                })
                .toList();
    }

    @Transactional
    public FrameworkDetail select(AppUserPrincipal principal, UUID frameworkId) {
        Framework framework = frameworkRepository.findById(frameworkId)
                .filter(Framework::isActive)
                .orElseThrow(() -> ApiException.notFound("Governance framework not found"));
        Organization organization = organizationRepository.findById(principal.getOrganizationId())
                .orElseThrow(() -> ApiException.notFound("Organisation not found"));
        if (!framework.getId().equals(frameworkFor(organization.getId()).getId())) {
            organization.setFrameworkId(framework.getId());
            organizationRepository.save(organization);
            auditLogService.record(principal, AuditAction.FRAMEWORK_SELECTED, AuditEntityType.ORGANIZATION,
                    organization.getId(), "New evaluations will use " + framework.getName() + " ("
                            + framework.getVersion() + ")");
        }
        return detail(framework);
    }

    private FrameworkDetail detail(Framework framework) {
        List<DimensionSummary> dimensions = dimensionRepository.findByFrameworkIdOrderByDisplayOrder(framework.getId())
                .stream()
                .map(DimensionSummary::from)
                .toList();
        return FrameworkDetail.from(framework, dimensions);
    }
}
