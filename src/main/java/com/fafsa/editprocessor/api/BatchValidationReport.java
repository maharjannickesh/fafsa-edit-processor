package com.fafsa.editprocessor.api;

import java.util.List;
import java.util.Map;

import com.fafsa.editprocessor.engine.ApplicationStatus;

/**
 * The result of validating a batch of applications.
 *
 * @param count        number of applications evaluated
 * @param statusCounts number of applications per status; statuses with no applications are omitted
 * @param results      one entry per application, in request order
 */
public record BatchValidationReport(int count, Map<ApplicationStatus, Long> statusCounts,
        List<BatchItemResult> results) {
}
