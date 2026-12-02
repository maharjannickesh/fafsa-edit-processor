package com.fafsa.editprocessor.rules;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.fafsa.editprocessor.domain.FafsaApplication;
import com.fafsa.editprocessor.domain.Income;
import com.fafsa.editprocessor.engine.Outcome;
import com.fafsa.editprocessor.engine.RuleContext;
import com.fafsa.editprocessor.engine.RuleOutcome;
import com.fafsa.editprocessor.engine.RuleParameters;
import com.fafsa.editprocessor.engine.Severity;

class DependentParentIncomeRuleTest {

    private static final String MESSAGE = "Parent income is required for dependent students";

    private final DependentParentIncomeRule rule = new DependentParentIncomeRule();
    private final RuleContext context = new RuleContext(LocalDate.of(2026, 11, 30), RuleParameters.empty());

    @Test
    void declaresIdDescriptionAndRejectSeverity() {
        assertThat(rule.id()).isEqualTo("E003_DEPENDENT_PARENT_INCOME");
        assertThat(rule.description()).isEqualTo(MESSAGE);
        assertThat(rule.defaultSeverity()).isEqualTo(Severity.REJECT);
    }

    @ParameterizedTest
    @ValueSource(strings = {"65000", "0", "-500"})
    void dependentWithParentIncomePasses(String parentIncome) {
        // Zero is a legitimate amount; a negative amount is E004's concern.
        RuleOutcome outcome = evaluate("dependent", new Income(new BigDecimal("5000"),
                new BigDecimal(parentIncome), null));

        assertThat(outcome.outcome()).isEqualTo(Outcome.PASSED);
    }

    @Test
    void dependentWithNullParentIncomeFails() {
        assertRequired(evaluate("dependent", new Income(new BigDecimal("5000"), null, null)));
    }

    @Test
    void dependentWithNullIncomeFails() {
        assertRequired(evaluate("dependent", null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Dependent", "DEPENDENT"})
    void dependencyStatusIsCaseInsensitive(String status) {
        assertRequired(evaluate(status, null));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"independent", "", "unknown"})
    void anythingOtherThanDependentIsNotApplicable(String status) {
        RuleOutcome outcome = evaluate(status, null);

        assertThat(outcome.outcome()).isEqualTo(Outcome.NOT_APPLICABLE);
        assertThat(outcome.note()).isEqualTo("Applies only to dependent students");
        assertThat(outcome.violations()).isEmpty();
    }

    private static void assertRequired(RuleOutcome outcome) {
        assertThat(outcome.outcome()).isEqualTo(Outcome.FAILED);
        assertThat(outcome.violations()).singleElement().satisfies(violation -> {
            assertThat(violation.field()).isEqualTo("income.parentIncome");
            assertThat(violation.message()).isEqualTo(MESSAGE);
            assertThat(violation.remediation())
                    .isEqualTo("Enter parent income; enter 0 if parents had no income");
        });
    }

    private RuleOutcome evaluate(String dependencyStatus, Income income) {
        FafsaApplication application =
                new FafsaApplication(null, dependencyStatus, "single", null, null, income, "CA");
        return rule.evaluate(application, context);
    }
}
