package com.fris.begems.director.dto;

import java.util.List;

public record BulkUploadDirectorsResult(List<DirectorSummary> created, List<BulkUploadRowError> errors) {
}
