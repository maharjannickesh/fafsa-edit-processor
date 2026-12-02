package com.fafsa.editprocessor.rules;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.fafsa.editprocessor.domain.FafsaApplication;
import com.fafsa.editprocessor.engine.Outcome;
import com.fafsa.editprocessor.engine.RuleContext;
import com.fafsa.editprocessor.engine.RuleOutcome;
import com.fafsa.editprocessor.engine.RuleParameters;
import com.fafsa.editprocessor.engine.Severity;
import com.fafsa.editprocessor.engine.Violation;

class StatusValuesRuleTest {

    private static final String DEPENDENCY_REQUIRED = "Dependency status is required";
    private static final String DEPENDENCY_INVALID = "Dependency status must be 'dependent' or 'independent'";
    private static final String MARITAL_REQUIRED = "Marital status is required";
    private static final String MARITAL_INVALID = "Marital status must be 'single' or 'married'";

    private final StatusValuesRule rule = new StatusValuesRule();
    private final RuleContext context = new RuleContext(LocalDate.of(2026, 11, 30), RuleParameters.empty());

    @Test
    void declaresIdDescriptionAndRejectSeverity() {
        assertThat(rule.id()).isEqualTo("E009_STATUS_VALUES");
        assertThat(rule.description()).isEqualTo("Dependency and marital status must be recognized values");
        assertThat(rule.defaultSeverity()).isEqualTo(Severity.REJECT);
    }

    @ParameterizedTest
    @CsvSource({
            "dependent, single", "independent, married", "dependent, married", "independent, single",
            "Dependent, Single", "INDEPENDENT, MARRIED", "dEpEnDeNt, mArRiEd"
    })
    void recognizedValuesPassInAnyCase(String dependencyStatus, String maritalStatus) {
        RuleOutcome outcome = evaluate(dependencyStatus, maritalStatus);

        assertThat(outcome.outcome()).isEqualTo(Outcome.PASSED);
        assertThat(outcome.violations()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"unknown", "dependant", "yes", " dependent", "in dependent"})
    void unrecognizedDependencyStatusFails(String dependencyStatus) {
        RuleOutcome outcome = evaluate(dependencyStatus, "single");

        assertThat(outcome.outcome()).isEqualTo(Outcome.FAILED);
        assertThat(outcome.violations()).extracting(Violation::field, Violation::message)
                .containsExactly(tuple("dependencyStatus", DEPENDENCY_INVALID));
    }

    @ParameterizedTest
    @ValueSource(strings = {"divorced", "widowed", "separated", "marrried"})
    void unrecognizedMaritalStatusFails(String maritalStatus) {
        RuleOutcome outcome = evaluate("independent", maritalStatus);

        assertThat(outcome.outcome()).isEqualTo(Outcome.FAILED);
        assertThat(outcome.violations()).extracting(Violation::field, Violation::message)
                .containsExactly(tuple("maritalStatus", MARITAL_INVALID));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void missingDependencyStatusIsRequired(String dependencyStatus) {
        assertThat(evaluate(dependencyStatus, "single").violations())
                .extracting(Violation::field, Violation::message)
                .containsExactly(tuple("dependencyStatus", DEPENDENCY_REQUIRED));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void missingMaritalStatusIsRequired(String maritalStatus) {
        assertThat(evaluate("dependent", maritalStatus).violations())
                .extracting(Violation::field, Violation::message)
                .containsExactly(tuple("maritalStatus", MARITAL_REQUIRED));
    }

    @Test
    void bothInvalidReportsBoth() {
        RuleOutcome outcome = evaluate("unknown", null);

        assertThat(outcome.outcome()).isEqualTo(Outcome.FAILED);
        assertThat(outcome.violations()).extracting(Violation::field, Violation::message).containsExactly(
                tuple("dependencyStatus", DEPENDENCY_INVALID),
                tuple("maritalStatus", MARITAL_REQUIRED));
    }

    @Test
    void messagesNeverEchoTheSubmittedValue() {
        RuleOutcome outcome = evaluate("emancipated", "divorced");

        assertThat(outcome.violations()).hasSize(2).allSatisfy(violation -> {
            assertThat(violation.message()).doesNotContain("emancipated").doesNotContain("divorced");
            assertThat(violation.remediation()).isNotBlank().doesNotContain("emancipated")
                    .doesNotContain("divorced");
        });
    }

    private RuleOutcome evaluate(String dependencyStatus, String maritalStatus) {
        FafsaApplication application =
                new FafsaApplication(null, dependencyStatus, maritalStatus, null, null, null, "CA");
        return rule.evaluate(application, context);
    }
}
