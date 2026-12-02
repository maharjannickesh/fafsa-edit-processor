package com.fafsa.editprocessor.rules;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.time.LocalDate;

import org.assertj.core.api.AbstractListAssert;
import org.assertj.core.groups.Tuple;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.fafsa.editprocessor.domain.FafsaApplication;
import com.fafsa.editprocessor.domain.Household;
import com.fafsa.editprocessor.engine.Outcome;
import com.fafsa.editprocessor.engine.RuleContext;
import com.fafsa.editprocessor.engine.RuleOutcome;
import com.fafsa.editprocessor.engine.RuleParameters;
import com.fafsa.editprocessor.engine.Severity;
import com.fafsa.editprocessor.engine.Violation;

class HouseholdRuleTest {

    private static final String HOUSEHOLD_FIELD = "household.numberInHousehold";
    private static final String COLLEGE_FIELD = "household.numberInCollege";
    private static final String HOUSEHOLD_REQUIRED = "Number in household is required";
    private static final String COLLEGE_REQUIRED = "Number in college is required";

    private final HouseholdRule rule = new HouseholdRule();
    private final RuleContext context = new RuleContext(LocalDate.of(2026, 11, 30), RuleParameters.empty());

    @Test
    void declaresIdDescriptionAndRejectSeverity() {
        assertThat(rule.id()).isEqualTo("E005_HOUSEHOLD_COLLEGE_COUNT");
        assertThat(rule.description()).isEqualTo("Number in college cannot exceed number in household");
        assertThat(rule.defaultSeverity()).isEqualTo(Severity.REJECT);
    }

    @ParameterizedTest
    @CsvSource({"4, 1", "2, 2", "1, 0", "1, 1"})
    void consistentCountsPass(int inHousehold, int inCollege) {
        assertThat(evaluate(new Household(inHousehold, inCollege)).outcome()).isEqualTo(Outcome.PASSED);
    }

    @Test
    void moreInCollegeThanInHouseholdFails() {
        RuleOutcome outcome = evaluate(new Household(2, 5));

        assertThat(outcome.outcome()).isEqualTo(Outcome.FAILED);
        assertThat(outcome.violations()).singleElement().satisfies(violation -> {
            assertThat(violation.field()).isEqualTo(COLLEGE_FIELD);
            assertThat(violation.message())
                    .isEqualTo("Number in college (5) cannot exceed number in household (2)");
            assertThat(violation.remediation()).isEqualTo("Check both household counts");
        });
    }

    @ParameterizedTest
    @CsvSource({"0, 0", "-1, 0"})
    void householdBelowOneFails(int inHousehold, int inCollege) {
        RuleOutcome outcome = evaluate(new Household(inHousehold, inCollege));

        assertThat(outcome.outcome()).isEqualTo(Outcome.FAILED);
        fieldsAndMessages(outcome)
                .containsExactly(tuple(HOUSEHOLD_FIELD, "Number in household must be at least 1"));
    }

    @Test
    void negativeCollegeCountFails() {
        RuleOutcome outcome = evaluate(new Household(3, -1));

        assertThat(outcome.outcome()).isEqualTo(Outcome.FAILED);
        fieldsAndMessages(outcome)
                .containsExactly(tuple(COLLEGE_FIELD, "Number in college cannot be negative"));
    }

    @Test
    void invalidHouseholdSuppressesTheComparison() {
        RuleOutcome outcome = evaluate(new Household(0, 3));

        fieldsAndMessages(outcome)
                .containsExactly(tuple(HOUSEHOLD_FIELD, "Number in household must be at least 1"));
    }

    @Test
    void nullHouseholdReportsBothCountsAsRequired() {
        RuleOutcome outcome = evaluate(null);

        assertThat(outcome.outcome()).isEqualTo(Outcome.FAILED);
        fieldsAndMessages(outcome).containsExactly(
                tuple(HOUSEHOLD_FIELD, HOUSEHOLD_REQUIRED),
                tuple(COLLEGE_FIELD, COLLEGE_REQUIRED));
    }

    @Test
    void bothCountsNullReportsBoth() {
        fieldsAndMessages(evaluate(new Household(null, null))).containsExactly(
                tuple(HOUSEHOLD_FIELD, HOUSEHOLD_REQUIRED),
                tuple(COLLEGE_FIELD, COLLEGE_REQUIRED));
    }

    @Test
    void nullHouseholdCountIsRequired() {
        fieldsAndMessages(evaluate(new Household(null, 1)))
                .containsExactly(tuple(HOUSEHOLD_FIELD, HOUSEHOLD_REQUIRED));
    }

    @Test
    void nullCollegeCountIsRequired() {
        fieldsAndMessages(evaluate(new Household(4, null)))
                .containsExactly(tuple(COLLEGE_FIELD, COLLEGE_REQUIRED));
    }

    @Test
    void everyViolationHasARemediation() {
        assertThat(evaluate(new Household(0, -1)).violations()).hasSize(2)
                .allSatisfy(violation -> assertThat(violation.remediation()).isNotBlank());
    }

    private static AbstractListAssert<?, ?, Tuple, ?> fieldsAndMessages(
            RuleOutcome outcome) {
        return assertThat(outcome.violations()).extracting(Violation::field, Violation::message);
    }

    private RuleOutcome evaluate(Household household) {
        FafsaApplication application =
                new FafsaApplication(null, "dependent", "single", null, household, null, "CA");
        return rule.evaluate(application, context);
    }
}
