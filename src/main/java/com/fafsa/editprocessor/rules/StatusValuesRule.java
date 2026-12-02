package com.fafsa.editprocessor.rules;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.fafsa.editprocessor.domain.FafsaApplication;
import com.fafsa.editprocessor.engine.EditRule;
import com.fafsa.editprocessor.engine.RuleContext;
import com.fafsa.editprocessor.engine.RuleOutcome;
import com.fafsa.editprocessor.engine.Violation;

/**
 * Rejects missing or unrecognized dependency and marital status values, which would
 * otherwise make the conditional rules (E003, E007) silently not apply. Matching is
 * case-insensitive, and messages never echo the submitted value.
 */
@Component
public class StatusValuesRule implements EditRule {

    private static final Set<String> DEPENDENCY_VALUES = Set.of("dependent", "independent");
    private static final Set<String> MARITAL_VALUES = Set.of("single", "married");

    @Override
    public String id() {
        return "E009_STATUS_VALUES";
    }

    @Override
    public String description() {
        return "Dependency and marital status must be recognized values";
    }

    @Override
    public RuleOutcome evaluate(FafsaApplication application, RuleContext context) {
        List<Violation> violations = new ArrayList<>();

        check(violations, "dependencyStatus", application == null ? null : application.dependencyStatus(),
                DEPENDENCY_VALUES, "Dependency status is required",
                "Dependency status must be 'dependent' or 'independent'",
                "Enter 'dependent' or 'independent'");
        check(violations, "maritalStatus", application == null ? null : application.maritalStatus(),
                MARITAL_VALUES, "Marital status is required",
                "Marital status must be 'single' or 'married'",
                "Enter 'single' or 'married'");

        return violations.isEmpty() ? RuleOutcome.passed() : RuleOutcome.failed(violations);
    }

    private static void check(List<Violation> violations, String field, String value, Set<String> allowed,
            String requiredMessage, String invalidMessage, String remediation) {
        if (value == null || value.isBlank()) {
            violations.add(new Violation(field, requiredMessage, remediation));
        } else if (!allowed.contains(value.toLowerCase(Locale.ROOT))) {
            violations.add(new Violation(field, invalidMessage, remediation));
        }
    }
}
