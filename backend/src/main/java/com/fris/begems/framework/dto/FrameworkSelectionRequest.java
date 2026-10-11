package com.fris.begems.framework.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record FrameworkSelectionRequest(@NotNull UUID frameworkId) {
}
