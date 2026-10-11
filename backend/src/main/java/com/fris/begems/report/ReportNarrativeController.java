package com.fris.begems.report;

import com.fris.begems.report.dto.NarrativeRequest;
import com.fris.begems.report.dto.ReportNarratives;
import com.fris.begems.security.AppUserPrincipal;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/evaluations/{evaluationId}/report-narratives")
public class ReportNarrativeController {

    private final ReportNarrativeService narrativeService;

    public ReportNarrativeController(ReportNarrativeService narrativeService) {
        this.narrativeService = narrativeService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ORG_ADMIN', 'COMPANY_SECRETARY', 'EVALUATOR')")
    public ReportNarratives list(@AuthenticationPrincipal AppUserPrincipal principal,
            @PathVariable UUID evaluationId) {
        return narrativeService.list(principal, evaluationId);
    }

    @PutMapping("/{section}")
    @PreAuthorize("hasAnyRole('COMPANY_SECRETARY', 'EVALUATOR')")
    public ReportNarratives update(@AuthenticationPrincipal AppUserPrincipal principal,
            @PathVariable UUID evaluationId, @PathVariable NarrativeSection section,
            @Valid @RequestBody NarrativeRequest request) {
        return narrativeService.update(principal, evaluationId, section, request);
    }

    @DeleteMapping("/{section}")
    @PreAuthorize("hasAnyRole('COMPANY_SECRETARY', 'EVALUATOR')")
    public ReportNarratives reset(@AuthenticationPrincipal AppUserPrincipal principal,
            @PathVariable UUID evaluationId, @PathVariable NarrativeSection section) {
        return narrativeService.reset(principal, evaluationId, section);
    }
}
