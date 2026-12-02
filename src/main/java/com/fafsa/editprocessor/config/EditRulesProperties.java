package com.fafsa.editprocessor.config;

import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import com.fafsa.editprocessor.engine.Severity;

/**
 * Operational policy for the edit rules, bound from the {@code edits} configuration prefix.
 *
 * @param ruleSetVersion version label reported with every validation
 * @param rules          per-rule settings keyed by rule id; never null
 */
@ConfigurationProperties(prefix = "edits")
public record EditRulesProperties(@DefaultValue("unversioned") String ruleSetVersion,
        Map<String, RuleSettings> rules) {

    public EditRulesProperties {
        rules = rules == null ? Map.of() : Map.copyOf(rules);
    }

    /**
     * Overrides for one rule. Every field is optional; a null field keeps the rule's default.
     *
     * @param enabled  whether the rule runs; defaults to true
     * @param severity severity override; defaults to the rule's own default severity
     * @param params   rule parameters; defaults to none
     */
    public record RuleSettings(Boolean enabled, Severity severity, Map<String, String> params) {
    }
}
