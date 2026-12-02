package com.fafsa.editprocessor.api;

import com.fafsa.editprocessor.engine.ValidationReport;

/**
 * The report for one application in a batch.
 *
 * @param index zero-based position of the application in the request
 */
public record BatchItemResult(int index, ValidationReport report) {
}
