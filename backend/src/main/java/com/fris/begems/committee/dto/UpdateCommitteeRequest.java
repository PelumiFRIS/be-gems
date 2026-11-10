package com.fris.begems.committee.dto;

import jakarta.validation.constraints.NotBlank;

public record UpdateCommitteeRequest(
        @NotBlank String name,
        String meetingFrequency,
        String mandate) {
}
