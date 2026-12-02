package com.fafsa.editprocessor.engine;

/** A rule together with its resolved configuration: enabled flag, severity, and parameters. */
public record ConfiguredRule(EditRule rule, boolean enabled, Severity severity, RuleParameters parameters) {
}
