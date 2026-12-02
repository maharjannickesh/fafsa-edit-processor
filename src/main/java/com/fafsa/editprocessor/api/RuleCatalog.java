package com.fafsa.editprocessor.api;

import java.util.List;

/** The active rule set: its version and every known rule. */
public record RuleCatalog(String ruleSetVersion, List<RuleDescriptor> rules) {
}
