package com.fafsa.editprocessor.engine;

import java.util.List;

/**
 * Counts of rule outcomes for one evaluation.
 *
 * @param evaluated total number of rules run, whatever their outcome
 */
public record Summary(int evaluated, int passed, int failed, int notApplicable, int skipped) {

    public static Summary from(List<RuleResult> results) {
        return new Summary(
                results.size(),
                count(results, Outcome.PASSED),
                count(results, Outcome.FAILED),
                count(results, Outcome.NOT_APPLICABLE),
                count(results, Outcome.SKIPPED));
    }

    private static int count(List<RuleResult> results, Outcome outcome) {
        return (int) results.stream().filter(result -> result.outcome() == outcome).count();
    }
}
