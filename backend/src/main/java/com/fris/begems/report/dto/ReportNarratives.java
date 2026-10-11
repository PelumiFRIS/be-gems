package com.fris.begems.report.dto;

import java.util.List;

public record ReportNarratives(boolean editable, String lockedReason, List<NarrativeSummary> sections) {
}
