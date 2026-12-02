package com.fafsa.editprocessor.rules;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.fafsa.editprocessor.domain.FafsaApplication;
import com.fafsa.editprocessor.engine.Outcome;
import com.fafsa.editprocessor.engine.RuleContext;
import com.fafsa.editprocessor.engine.RuleOutcome;
import com.fafsa.editprocessor.engine.RuleParameters;
import com.fafsa.editprocessor.engine.Severity;

class MarriedDependentConsistencyRuleTest {

    private final MarriedDependentConsistencyRule rule = new MarriedDependentConsistencyRule();
    private final RuleContext context = new RuleContext(LocalDate.of(2026, 11, 30), RuleParameters.empty());

    @Test
    void declaresIdDescriptionAndWarningSeverity() {
        assertThat(rule.id()).isEqualTo("E008_MARRIED_DEPENDENT_CONSISTENCY");
        assertThat(rule.description())
                .isEqualTo("Married students are considered independent under FAFSA rules");
        assertThat(rule.defaultSeverity()).isEqualTo(Severity.WARNING);
    }

    @ParameterizedTest
    @CsvSource({"dependent, married", "Dependent, Married", "DEPENDENT, MARRIED"})
    void marriedAndDependentIsFlagged(String dependencyStatus, String maritalStatus) {
        RuleOutcome outcome = evaluate(dependencyStatus, maritalStatus);

        assertThat(outcome.outcome()).isEqualTo(Outcome.FAILED);
        assertThat(outcome.violations()).singleElement().satisfies(violation -> {
            assertThat(violation.field()).isEqualTo("dependencyStatus");
            assertThat(violation.message()).isEqualTo("Student is married but marked dependent; married"
                    + " students are considered independent for federal student aid");
            assertThat(violation.remediation())
                    .isEqualTo("Confirm marital status, or change dependency status to independent");
        });
    }

    @ParameterizedTest
    @CsvSource(value = {
            "independent, married", "dependent, single", "independent, single",
            "NULL, married", "dependent, NULL", "NULL, NULL", "unknown, married", "dependent, divorced"
    }, nullValues = "NULL")
    void anyOtherCombinationIsNotApplicable(String dependencyStatus, String maritalStatus) {
        RuleOutcome outcome = evaluate(dependencyStatus, maritalStatus);

        assertThat(outcome.outcome()).isEqualTo(Outcome.NOT_APPLICABLE);
        assertThat(outcome.note()).isEqualTo("Applies only to married students marked dependent");
        assertThat(outcome.violations()).isEmpty();
    }

    private RuleOutcome evaluate(String dependencyStatus, String maritalStatus) {
        FafsaApplication application =
                new FafsaApplication(null, dependencyStatus, maritalStatus, null, null, null, "CA");
        return rule.evaluate(application, context);
    }
}
