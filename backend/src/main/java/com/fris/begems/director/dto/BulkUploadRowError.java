package com.fris.begems.director.dto;

/** One row from the uploaded spreadsheet that could not be added, and why. */
public record BulkUploadRowError(int row, String message) {
}
