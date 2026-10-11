package com.fris.begems.report.dto;

import com.fris.begems.report.NarrativeSection;
import java.time.Instant;

/** {@code editedText} is null while the report uses the generated wording. */
public record NarrativeSummary(NarrativeSection section, String title, String generatedText, String editedText,
        String updatedByName, Instant updatedAt) {
}
