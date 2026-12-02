package com.fafsa.editprocessor.rules;

import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.fafsa.editprocessor.domain.FafsaApplication;
import com.fafsa.editprocessor.engine.EditRule;
import com.fafsa.editprocessor.engine.RuleContext;
import com.fafsa.editprocessor.engine.RuleOutcome;
import com.fafsa.editprocessor.engine.Violation;

/**
 * Checks that the state of legal residence is a recognized code. The accepted codes
 * come from the {@code valid-codes} parameter, defaulting to the 50 states, DC, and
 * the U.S. territories. Comparison ignores case and surrounding whitespace.
 */
@Component
public class StateCodeRule implements EditRule {

    private static final String VALID_CODES_PARAMETER = "valid-codes";

    private static final Set<String> DEFAULT_CODES = Set.of(
            "AL", "AK", "AZ", "AR", "CA", "CO", "CT", "DE", "FL", "GA",
            "HI", "ID", "IL", "IN", "IA", "KS", "KY", "LA", "ME", "MD",
            "MA", "MI", "MN", "MS", "MO", "MT", "NE", "NV", "NH", "NJ",
            "NM", "NY", "NC", "ND", "OH", "OK", "OR", "PA", "RI", "SC",
            "SD", "TN", "TX", "UT", "VT", "VA", "WA", "WV", "WI", "WY",
            "DC", "AS", "GU", "MP", "PR", "VI");

    private static final String FIELD = "stateOfResidence";
    private static final String REMEDIATION = "Use a code such as CA, NY, or PR";

    @Override
    public String id() {
        return "E006_STATE_CODE";
    }

    @Override
    public String description() {
        return "State must be a valid U.S. state or territory code";
    }

    @Override
    public RuleOutcome evaluate(FafsaApplication application, RuleContext context) {
        String state = application == null ? null : application.stateOfResidence();
        if (state == null || state.isBlank()) {
            return RuleOutcome.failed(
                    new Violation(FIELD, "State of legal residence is required", REMEDIATION));
        }

        Set<String> validCodes = context.parameters().getStringSet(VALID_CODES_PARAMETER, DEFAULT_CODES);
        String normalized = normalize(state);
        boolean valid = validCodes.stream().anyMatch(code -> normalize(code).equals(normalized));
        if (!valid) {
            return RuleOutcome.failed(new Violation(FIELD,
                    "State of legal residence must be a valid two-letter U.S. state or territory code",
                    REMEDIATION));
        }
        return RuleOutcome.passed();
    }

    private static String normalize(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }
}
