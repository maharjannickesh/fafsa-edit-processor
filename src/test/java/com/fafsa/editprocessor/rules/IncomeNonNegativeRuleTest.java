package com.fafsa.editprocessor.rules;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.fafsa.editprocessor.domain.FafsaApplication;
import com.fafsa.editprocessor.domain.Income;
import com.fafsa.editprocessor.engine.Outcome;
import com.fafsa.editprocessor.engine.RuleContext;
import com.fafsa.editprocessor.engine.RuleOutcome;
import com.fafsa.editprocessor.engine.RuleParameters;
import com.fafsa.editprocessor.engine.Severity;
import com.fafsa.editprocessor.engine.Violation;

class IncomeNonNegativeRuleTest {

    private final IncomeNonNegativeRule rule = new IncomeNonNegativeRule();
    private final RuleContext context = new RuleContext(LocalDate.of(2026, 1, 1), RuleParameters.empty());

    @Test
    void declaresIdDescriptionAndRejectSeverity() {
        assertThat(rule.id()).isEqualTo("E004_INCOME_NON_NEGATIVE");
        assertThat(rule.description()).isEqualTo("Income values cannot be negative");
        assertThat(rule.defaultSeverity()).isEqualTo(Severity.REJECT);
    }

    @Test
    void allPositivePasses() {
        assertThat(evaluate(income("5000", "65000", "1200.50")).outcome()).isEqualTo(Outcome.PASSED);
    }

    @Test
    void zeroPasses() {
        assertThat(evaluate(income("0", "0", "0.00")).outcome()).isEqualTo(Outcome.PASSED);
    }

    @ParameterizedTest
    @CsvSource({
            "-1000, 65000, 0, income.studentIncome, Student income cannot be negative",
            "5000, -0.01, 0, income.parentIncome, Parent income cannot be negative",
            "5000, 65000, -1, income.spouseIncome, Spouse income cannot be negative"
    })
    void singleNegativeFieldReportsThatField(String student, String parent, String spouse, String field,
            String message) {
        RuleOutcome outcome = evaluate(income(student, parent, spouse));

        assertThat(outcome.outcome()).isEqualTo(Outcome.FAILED);
        assertThat(outcome.violations()).singleElement().satisfies(violation -> {
            assertThat(violation.field()).isEqualTo(field);
            assertThat(violation.message()).isEqualTo(message);
            assertThat(violation.remediation()).isEqualTo("Enter 0 or a positive amount");
        });
    }

    @Test
    void negativeFieldIsReportedEvenWhenOthersAreMissing() {
        RuleOutcome outcome = evaluate(income("-1000", null, null));

        assertThat(outcome.violations()).extracting(Violation::field).containsExactly("income.studentIncome");
    }

    @Test
    void studentAndParentNegativeReportsBoth() {
        RuleOutcome outcome = evaluate(income("-1", "-2", "3"));

        assertThat(outcome.outcome()).isEqualTo(Outcome.FAILED);
        assertThat(outcome.violations()).extracting(Violation::field)
                .containsExactly("income.studentIncome", "income.parentIncome");
    }

    @Test
    void nullIncomeIsNotApplicable() {
        RuleOutcome outcome = evaluate(null);

        assertThat(outcome.outcome()).isEqualTo(Outcome.NOT_APPLICABLE);
        assertThat(outcome.note()).isEqualTo("No income reported");
        assertThat(outcome.violations()).isEmpty();
    }

    @Test
    void allFieldsNullPasses() {
        assertThat(evaluate(new Income(null, null, null)).outcome()).isEqualTo(Outcome.PASSED);
    }

    private RuleOutcome evaluate(Income income) {
        FafsaApplication application =
                new FafsaApplication(null, "dependent", "single", null, null, income, "CA");
        return rule.evaluate(application, context);
    }

    private static Income income(String student, String parent, String spouse) {
        return new Income(amount(student), amount(parent), amount(spouse));
    }

    private static BigDecimal amount(String value) {
        return value == null ? null : new BigDecimal(value);
    }
}
