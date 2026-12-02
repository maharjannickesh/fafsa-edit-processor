package com.fafsa.editprocessor.engine;

import java.util.List;

/** The engine's per-rule output. */
public record RuleResult(
        String ruleId,
        String description,
        Severity severity,
        Outcome outcome,
        List<Violation> violations,
        String note) {
}
