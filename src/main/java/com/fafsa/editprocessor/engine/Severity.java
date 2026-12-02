package com.fafsa.editprocessor.engine;

/** How serious a failed edit rule is. */
public enum Severity {

    /** Must be corrected; the application cannot be processed. */
    REJECT,

    /** Flagged for review; does not block processing. */
    WARNING,

    /** Informational only. */
    INFO
}
