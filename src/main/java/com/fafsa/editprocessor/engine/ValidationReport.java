package com.fafsa.editprocessor.engine;

import java.time.Instant;
import java.util.List;

/** The full result of validating one application. */
public record ValidationReport(
        ApplicationStatus status,
        String ruleSetVersion,
        Instant evaluatedAt,
        Summary summary,
        List<RuleResult> results) {
}
