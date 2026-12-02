package com.fafsa.editprocessor.api;

import java.util.Map;

import com.fafsa.editprocessor.engine.Severity;

/** One rule as currently configured, including whether it is enabled. */
public record RuleDescriptor(String id, String description, Severity severity, boolean enabled,
        Map<String, String> parameters) {
}
