package com.fafsa.editprocessor.engine;

import java.util.List;

/**
 * What an edit rule returns from an evaluation.
 *
 * @param outcome    the evaluation outcome
 * @param violations problems found; never null, immutable, non-empty when FAILED
 * @param note       optional explanation, e.g. why the rule was not applicable or skipped
 */
public record RuleOutcome(Outcome outcome, List<Violation> violations, String note) {

    public RuleOutcome {
        violations = violations == null ? List.of() : List.copyOf(violations);
        if (outcome == Outcome.FAILED && violations.isEmpty()) {
            throw new IllegalArgumentException("A FAILED outcome requires at least one violation");
        }
    }

    public static RuleOutcome passed() {
        return new RuleOutcome(Outcome.PASSED, List.of(), null);
    }

    public static RuleOutcome notApplicable(String note) {
        return new RuleOutcome(Outcome.NOT_APPLICABLE, List.of(), note);
    }

    public static RuleOutcome skipped(String note) {
        return new RuleOutcome(Outcome.SKIPPED, List.of(), note);
    }

    public static RuleOutcome failed(List<Violation> violations) {
        return new RuleOutcome(Outcome.FAILED, violations, null);
    }

    public static RuleOutcome failed(Violation violation) {
        if (violation == null) {
            throw new IllegalArgumentException("A FAILED outcome requires at least one violation");
        }
        return failed(List.of(violation));
    }
}
