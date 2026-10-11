package com.fris.begems.framework;

import com.fris.begems.framework.dto.FrameworkDetail;
import com.fris.begems.framework.dto.FrameworkOption;
import com.fris.begems.framework.dto.FrameworkSelectionRequest;
import com.fris.begems.framework.dto.QuestionSummary;
import com.fris.begems.security.AppUserPrincipal;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/frameworks")
public class FrameworkController {

    private final FrameworkService frameworkService;

    public FrameworkController(FrameworkService frameworkService) {
        this.frameworkService = frameworkService;
    }

    @GetMapping
    public List<FrameworkOption> list(@AuthenticationPrincipal AppUserPrincipal principal) {
        return frameworkService.list(principal.getOrganizationId());
    }

    /** The framework the caller's organisation uses for new evaluations. */
    @GetMapping("/active")
    public FrameworkDetail getActive(@AuthenticationPrincipal AppUserPrincipal principal) {
        return frameworkService.getActiveFramework(principal.getOrganizationId());
    }

    @GetMapping("/active/questions")
    public List<QuestionSummary> getQuestions(@AuthenticationPrincipal AppUserPrincipal principal,
            @RequestParam EvaluationType evaluationType) {
        return frameworkService.getQuestions(principal.getOrganizationId(), evaluationType);
    }

    @PutMapping("/active")
    @PreAuthorize("hasAnyRole('ORG_ADMIN', 'COMPANY_SECRETARY')")
    public FrameworkDetail select(@AuthenticationPrincipal AppUserPrincipal principal,
            @Valid @RequestBody FrameworkSelectionRequest request) {
        return frameworkService.select(principal, request.frameworkId());
    }
}
