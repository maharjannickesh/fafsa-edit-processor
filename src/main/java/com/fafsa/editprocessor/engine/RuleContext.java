package com.fafsa.editprocessor.engine;

import java.time.LocalDate;

/**
 * Inputs shared with a rule during one evaluation.
 *
 * @param evaluationDate fixed once per evaluation so every rule sees the same date
 * @param parameters     configuration values for the rule being evaluated
 */
public record RuleContext(LocalDate evaluationDate, RuleParameters parameters) {
}
