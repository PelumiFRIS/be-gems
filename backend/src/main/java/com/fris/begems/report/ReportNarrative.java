package com.fris.begems.report;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "report_narratives")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ReportNarrative {

    @Id
    private UUID id;

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @Column(name = "evaluation_id", nullable = false)
    private UUID evaluationId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NarrativeSection section;

    @Column(nullable = false, columnDefinition = "text")
    private String text;

    @Column(name = "updated_by_name", nullable = false)
    private String updatedByName;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public static ReportNarrative create(UUID organizationId, UUID evaluationId, NarrativeSection section) {
        ReportNarrative narrative = new ReportNarrative();
        narrative.setId(UUID.randomUUID());
        narrative.setOrganizationId(organizationId);
        narrative.setEvaluationId(evaluationId);
        narrative.setSection(section);
        return narrative;
    }
}
