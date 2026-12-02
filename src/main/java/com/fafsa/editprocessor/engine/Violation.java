package com.fafsa.editprocessor.engine;

/**
 * A single problem found by an edit rule.
 *
 * @param field       JSON path of the offending field, such as {@code studentInfo.ssn}
 * @param message     what is wrong
 * @param remediation how to correct it
 */
public record Violation(String field, String message, String remediation) {
}
