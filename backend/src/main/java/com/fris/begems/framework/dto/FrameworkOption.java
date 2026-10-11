package com.fris.begems.framework.dto;

import com.fris.begems.framework.EvaluationType;
import com.fris.begems.framework.Framework;
import java.util.Map;
import java.util.UUID;

public record FrameworkOption(
        UUID id,
        String code,
        String name,
        String version,
        String description,
        boolean draft,
        boolean selected,
        int dimensionCount,
        Map<EvaluationType, Long> questionCounts) {

    public static FrameworkOption from(Framework framework, boolean selected, int dimensionCount,
            Map<EvaluationType, Long> questionCounts) {
        return new FrameworkOption(framework.getId(), framework.getCode(), framework.getName(),
                framework.getVersion(), framework.getDescription(), framework.isDraft(), selected, dimensionCount,
                questionCounts);
    }
}
