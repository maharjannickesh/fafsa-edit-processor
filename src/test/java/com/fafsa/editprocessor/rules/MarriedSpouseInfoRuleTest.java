package com.fafsa.editprocessor.rules;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.fafsa.editprocessor.domain.FafsaApplication;
import com.fafsa.editprocessor.domain.SpouseInfo;
import com.fafsa.editprocessor.engine.Outcome;
import com.fafsa.editprocessor.engine.RuleContext;
import com.fafsa.editprocessor.engine.RuleOutcome;
import com.fafsa.editprocessor.engine.RuleParameters;
import com.fafsa.editprocessor.engine.Severity;
import com.fafsa.editprocessor.engine.Violation;

class MarriedSpouseInfoRuleTest {

    private final MarriedSpouseInfoRule rule = new MarriedSpouseInfoRule();
    private final RuleContext context = new RuleContext(LocalDate.of(2026, 11, 30), RuleParameters.empty());

    @Test
    void declaresIdDescriptionAndRejectSeverity() {
        assertThat(rule.id()).isEqualTo("E007_MARRIED_SPOUSE_INFO");
        assertThat(rule.description()).isEqualTo("Spouse information is required for married students");
        assertThat(rule.defaultSeverity()).isEqualTo(Severity.REJECT);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"single", "", "unknown"})
    void anythingOtherThanMarriedIsNotApplicable(String status) {
        RuleOutcome outcome = evaluate(status, null);

        assertThat(outcome.outcome()).isEqualTo(Outcome.NOT_APPLICABLE);
        assertThat(outcome.note()).isEqualTo("Applies only to married students");
        assertThat(outcome.violations()).isEmpty();
    }

    @Test
    void marriedWithCompleteSpousePasses() {
        assertThat(evaluate("married", new SpouseInfo("Sam", "Doe", "987-65-4321")).outcome())
                .isEqualTo(Outcome.PASSED);
    }

    @Test
    void malformedSpouseSsnIsNotThisRulesConcern() {
        assertThat(evaluate("married", new SpouseInfo("Sam", "Doe", "invalid")).outcome())
                .isEqualTo(Outcome.PASSED);
    }

    @Test
    void marriedWithNullSpouseInfoReportsOneViolation() {
        RuleOutcome outcome = evaluate("married", null);

        assertThat(outcome.outcome()).isEqualTo(Outcome.FAILED);
        assertThat(outcome.violations()).singleElement().satisfies(violation -> {
            assertThat(violation.field()).isEqualTo("spouseInfo");
            assertThat(violation.message()).isEqualTo("Spouse information is required for married students");
            assertThat(violation.remediation()).isEqualTo("Provide spouse first name, last name, and SSN");
        });
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  "})
    void marriedMissingOnlyLastNameReportsThatField(String lastName) {
        RuleOutcome outcome = evaluate("married", new SpouseInfo("Sam", lastName, "987654321"));

        assertThat(outcome.outcome()).isEqualTo(Outcome.FAILED);
        assertThat(outcome.violations()).extracting(Violation::field, Violation::message)
                .containsExactly(tuple("spouseInfo.lastName", "Spouse last name is required"));
    }

    @Test
    void marriedWithAllFieldsBlankReportsThree() {
        RuleOutcome outcome = evaluate("married", new SpouseInfo("", " ", null));

        assertThat(outcome.outcome()).isEqualTo(Outcome.FAILED);
        assertThat(outcome.violations()).extracting(Violation::field, Violation::message).containsExactly(
                tuple("spouseInfo.firstName", "Spouse first name is required"),
                tuple("spouseInfo.lastName", "Spouse last name is required"),
                tuple("spouseInfo.ssn", "Spouse SSN is required"));
        assertThat(outcome.violations()).allSatisfy(violation -> assertThat(violation.remediation()).isNotBlank());
    }

    @ParameterizedTest
    @ValueSource(strings = {"MARRIED", "Married"})
    void maritalStatusIsCaseInsensitive(String status) {
        assertThat(evaluate(status, null).outcome()).isEqualTo(Outcome.FAILED);
        assertThat(evaluate(status, new SpouseInfo("Sam", "Doe", "987654321")).outcome())
                .isEqualTo(Outcome.PASSED);
    }

    private RuleOutcome evaluate(String maritalStatus, SpouseInfo spouse) {
        FafsaApplication application =
                new FafsaApplication(null, "independent", maritalStatus, spouse, null, null, "CA");
        return rule.evaluate(application, context);
    }
}
