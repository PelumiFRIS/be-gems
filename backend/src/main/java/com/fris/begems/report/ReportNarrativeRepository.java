package com.fris.begems.report;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportNarrativeRepository extends JpaRepository<ReportNarrative, UUID> {

    List<ReportNarrative> findByEvaluationId(UUID evaluationId);

    Optional<ReportNarrative> findByEvaluationIdAndSection(UUID evaluationId, NarrativeSection section);
}
