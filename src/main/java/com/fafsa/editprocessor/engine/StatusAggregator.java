package com.fafsa.editprocessor.engine;

import java.util.List;

/**
 * Derives the overall application status from per-rule results.
 *
 * <p>Precedence: a REJECT failure makes the application INVALID; otherwise a skipped REJECT
 * rule requires review; otherwise a WARNING failure yields VALID_WITH_WARNINGS; otherwise
 * VALID. INFO failures never affect status.
 */
public final class StatusAggregator {

    private StatusAggregator() {
    }

    public static ApplicationStatus aggregate(List<RuleResult> results) {
        if (any(results, Outcome.FAILED, Severity.REJECT)) {
            return ApplicationStatus.INVALID;
        }
        if (any(results, Outcome.SKIPPED, Severity.REJECT)) {
            return ApplicationStatus.REVIEW_REQUIRED;
        }
        if (any(results, Outcome.FAILED, Severity.WARNING)) {
            return ApplicationStatus.VALID_WITH_WARNINGS;
        }
        return ApplicationStatus.VALID;
    }

    private static boolean any(List<RuleResult> results, Outcome outcome, Severity severity) {
        return results.stream()
                .anyMatch(result -> result.outcome() == outcome && result.severity() == severity);
    }
}
