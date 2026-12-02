package com.fafsa.editprocessor.engine;

/** The result of evaluating a single edit rule. */
public enum Outcome {

    /** The rule was evaluated and the application satisfies it. */
    PASSED,

    /** The rule was evaluated and the application violates it. */
    FAILED,

    /** The rule's condition does not apply (e.g., spouse rule for a single applicant). */
    NOT_APPLICABLE,

    /** The rule could not be evaluated (e.g., an unexpected error). */
    SKIPPED
}
