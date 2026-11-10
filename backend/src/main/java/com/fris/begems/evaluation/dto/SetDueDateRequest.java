package com.fris.begems.evaluation.dto;

import java.time.LocalDate;

/** {@code dueDate} may be null to clear the deadline. */
public record SetDueDateRequest(LocalDate dueDate) {
}
