package com.fafsa.editprocessor.engine;

/** Overall result of validating an application. */
public enum ApplicationStatus {

    /** No rule failed at REJECT or WARNING severity. */
    VALID,

    /** At least one WARNING-severity rule failed; the application can still be processed. */
    VALID_WITH_WARNINGS,

    /** A REJECT-severity rule could not be evaluated, so the application cannot be certified valid. */
    REVIEW_REQUIRED,

    /** At least one REJECT-severity rule failed; the application must be corrected. */
    INVALID
}
