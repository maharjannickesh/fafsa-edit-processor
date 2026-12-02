package com.fafsa.editprocessor.engine;

import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Per-rule configuration values.
 *
 * @param values raw parameter values keyed by name; never null, immutable
 */
public record RuleParameters(Map<String, String> values) {

    public RuleParameters {
        values = values == null ? Map.of() : Map.copyOf(values);
    }

    public static RuleParameters empty() {
        return new RuleParameters(Map.of());
    }

    /**
     * Returns the integer value for {@code key}, or {@code defaultValue} when absent.
     *
     * @throws IllegalStateException if the value is present but not an integer
     */
    public int getInt(String key, int defaultValue) {
        String value = values.get(key);
        if (value == null) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            throw new IllegalStateException(
                    "Rule parameter '" + key + "' must be an integer but was '" + value + "'", e);
        }
    }

    /**
     * Returns the comma-separated value for {@code key} as an immutable set of trimmed,
     * non-empty entries, or {@code defaultValue} when absent.
     */
    public Set<String> getStringSet(String key, Set<String> defaultValue) {
        String value = values.get(key);
        if (value == null) {
            return defaultValue;
        }
        return Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(entry -> !entry.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
    }
}
