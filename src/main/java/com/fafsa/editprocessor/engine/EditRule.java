package com.fafsa.editprocessor.engine;

import com.fafsa.editprocessor.domain.FafsaApplication;

/**
 * A single FAFSA validation rule ("edit").
 *
 * <p>Implementations must be stateless and must not throw for invalid input data;
 * they return FAILED or NOT_APPLICABLE instead.
 */
public interface EditRule {

    /** Stable rule identifier, e.g. {@code "E002_SSN_FORMAT"}. */
    String id();

    /** Human-readable description of what the rule checks. */
    String description();

    /** The rule's recommended severity; configuration may override it. */
    default Severity defaultSeverity() {
        return Severity.REJECT;
    }

    RuleOutcome evaluate(FafsaApplication application, RuleContext context);
}
