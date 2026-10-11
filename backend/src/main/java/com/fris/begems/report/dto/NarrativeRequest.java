package com.fris.begems.report.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NarrativeRequest(@NotBlank @Size(max = 10000) String text) {
}
