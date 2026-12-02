package com.fafsa.editprocessor.rules;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.fafsa.editprocessor.domain.FafsaApplication;
import com.fafsa.editprocessor.engine.Outcome;
import com.fafsa.editprocessor.engine.RuleContext;
import com.fafsa.editprocessor.engine.RuleOutcome;
import com.fafsa.editprocessor.engine.RuleParameters;
import com.fafsa.editprocessor.engine.Severity;

class StateCodeRuleTest {

    private static final LocalDate DATE = LocalDate.of(2026, 1, 1);
    private static final String INVALID_MESSAGE =
            "State of legal residence must be a valid two-letter U.S. state or territory code";

    private final StateCodeRule rule = new StateCodeRule();
    private final RuleContext defaults = new RuleContext(DATE, RuleParameters.empty());

    @Test
    void declaresIdDescriptionAndRejectSeverity() {
        assertThat(rule.id()).isEqualTo("E006_STATE_CODE");
        assertThat(rule.description()).isEqualTo("State must be a valid U.S. state or territory code");
        assertThat(rule.defaultSeverity()).isEqualTo(Severity.REJECT);
    }

    @ParameterizedTest
    @ValueSource(strings = {"CA", "ca", " ny ", "DC", "PR", "AS", "GU", "MP", "VI"})
    void recognizedCodePasses(String state) {
        assertThat(evaluate(state, defaults).outcome()).isEqualTo(Outcome.PASSED);
    }

    @ParameterizedTest
    @ValueSource(strings = {"XX", "C", "CAL", "12"})
    void unrecognizedCodeFails(String state) {
        RuleOutcome outcome = evaluate(state, defaults);

        assertThat(outcome.outcome()).isEqualTo(Outcome.FAILED);
        assertThat(outcome.violations()).singleElement().satisfies(violation -> {
            assertThat(violation.field()).isEqualTo("stateOfResidence");
            assertThat(violation.message()).isEqualTo(INVALID_MESSAGE);
            assertThat(violation.remediation()).isEqualTo("Use a code such as CA, NY, or PR");
        });
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void missingStateIsRequired(String state) {
        RuleOutcome outcome = evaluate(state, defaults);

        assertThat(outcome.outcome()).isEqualTo(Outcome.FAILED);
        assertThat(outcome.violations()).singleElement().satisfies(violation -> {
            assertThat(violation.field()).isEqualTo("stateOfResidence");
            assertThat(violation.message()).isEqualTo("State of legal residence is required");
        });
    }

    @Test
    void defaultListHasFiftyStatesDcAndFiveTerritories() {
        String[] codes = {
                "AL", "AK", "AZ", "AR", "CA", "CO", "CT", "DE", "FL", "GA", "HI", "ID", "IL", "IN", "IA", "KS",
                "KY", "LA", "ME", "MD", "MA", "MI", "MN", "MS", "MO", "MT", "NE", "NV", "NH", "NJ", "NM", "NY",
                "NC", "ND", "OH", "OK", "OR", "PA", "RI", "SC", "SD", "TN", "TX", "UT", "VT", "VA", "WA", "WV",
                "WI", "WY", "DC", "AS", "GU", "MP", "PR", "VI"};

        assertThat(codes).hasSize(56).allSatisfy(
                code -> assertThat(evaluate(code, defaults).outcome()).as(code).isEqualTo(Outcome.PASSED));
    }

    @Test
    void customValidCodesParameterReplacesTheDefaults() {
        RuleContext custom = new RuleContext(DATE, new RuleParameters(Map.of("valid-codes", "CA,NY")));

        assertThat(evaluate("TX", custom).outcome()).isEqualTo(Outcome.FAILED);
        assertThat(evaluate("NY", custom).outcome()).isEqualTo(Outcome.PASSED);
        assertThat(evaluate("ny", custom).outcome()).isEqualTo(Outcome.PASSED);
    }

    @Test
    void configuredCodesAreMatchedCaseInsensitively() {
        RuleContext custom = new RuleContext(DATE, new RuleParameters(Map.of("valid-codes", "ca, ny")));

        assertThat(evaluate("CA", custom).outcome()).isEqualTo(Outcome.PASSED);
    }

    private RuleOutcome evaluate(String state, RuleContext context) {
        FafsaApplication application =
                new FafsaApplication(null, "dependent", "single", null, null, null, state);
        return rule.evaluate(application, context);
    }
}
