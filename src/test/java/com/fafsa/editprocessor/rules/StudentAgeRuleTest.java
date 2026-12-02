package com.fafsa.editprocessor.rules;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.fafsa.editprocessor.domain.FafsaApplication;
import com.fafsa.editprocessor.domain.StudentInfo;
import com.fafsa.editprocessor.engine.Outcome;
import com.fafsa.editprocessor.engine.RuleContext;
import com.fafsa.editprocessor.engine.RuleOutcome;
import com.fafsa.editprocessor.engine.RuleParameters;
import com.fafsa.editprocessor.engine.Severity;

class StudentAgeRuleTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 30);
    private static final String FIELD = "studentInfo.dateOfBirth";
    private static final String REQUIRED = "Date of birth is required";
    private static final String FORMAT = "Date of birth must be a valid date in YYYY-MM-DD format";
    private static final String FUTURE = "Date of birth cannot be in the future";
    private static final String TOO_YOUNG = "Student must be at least 14 years old";

    private final StudentAgeRule rule = new StudentAgeRule();

    @Test
    void declaresIdDescriptionAndRejectSeverity() {
        assertThat(rule.id()).isEqualTo("E001_STUDENT_MIN_AGE");
        assertThat(rule.description()).isEqualTo("Student must be at least the minimum age");
        assertThat(rule.defaultSeverity()).isEqualTo(Severity.REJECT);
    }

    @Test
    void bornExactlyFourteenYearsAgoPasses() {
        assertThat(evaluate("2012-11-30", TODAY).outcome()).isEqualTo(Outcome.PASSED);
    }

    @Test
    void oneDayShortOfFourteenFails() {
        assertFailed(evaluate("2012-12-01", TODAY), TOO_YOUNG);
    }

    @Test
    void adultStudentPasses() {
        assertThat(evaluate("2003-05-15", TODAY).outcome()).isEqualTo(Outcome.PASSED);
    }

    @Test
    void elevenYearOldFails() {
        RuleOutcome outcome = evaluate("2015-01-01", TODAY);

        assertFailed(outcome, TOO_YOUNG);
        assertThat(outcome.violations().get(0).remediation()).isEqualTo("Verify the date of birth");
    }

    @ParameterizedTest
    @ValueSource(strings = {"2026-12-01", "2030-01-01"})
    void futureDateFails(String dateOfBirth) {
        assertFailed(evaluate(dateOfBirth, TODAY), FUTURE);
    }

    @Test
    void bornOnTheEvaluationDateIsNotInTheFuture() {
        assertFailed(evaluate("2026-11-30", TODAY), TOO_YOUNG);
    }

    @ParameterizedTest
    @ValueSource(strings = {"2015-13-45", "not-a-date", "01/15/2003", "2023-02-29"})
    void unparseableDateFailsWithFormatMessage(String dateOfBirth) {
        assertFailed(evaluate(dateOfBirth, TODAY), FORMAT);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void missingDateOfBirthIsRequired(String dateOfBirth) {
        assertFailed(evaluate(dateOfBirth, TODAY), REQUIRED);
    }

    @Test
    void nullStudentInfoIsRequired() {
        FafsaApplication application =
                new FafsaApplication(null, "dependent", "single", null, null, null, "CA");

        assertFailed(rule.evaluate(application, context(TODAY, RuleParameters.empty())), REQUIRED);
    }

    @Test
    void leapDayBirthdayTurnsFourteenOnMarchFirstInANonLeapYear() {
        assertFailed(evaluate("2012-02-29", LocalDate.of(2026, 2, 28)), TOO_YOUNG);
        assertThat(evaluate("2012-02-29", LocalDate.of(2026, 3, 1)).outcome()).isEqualTo(Outcome.PASSED);
    }

    @Test
    void minAgeParameterOverridesTheDefault() {
        RuleContext eighteen = context(TODAY, new RuleParameters(Map.of("min-age", "18")));
        FafsaApplication sixteenYearOld = application("2010-06-15");

        assertThat(rule.evaluate(sixteenYearOld, context(TODAY, RuleParameters.empty())).outcome())
                .isEqualTo(Outcome.PASSED);
        assertFailed(rule.evaluate(sixteenYearOld, eighteen), "Student must be at least 18 years old");
    }

    @ParameterizedTest
    @ValueSource(strings = {"2015-01-01", "2012-12-01", "2030-01-01", "2015-13-45", "not-a-date", "01/15/2003"})
    void messagesNeverEchoTheSubmittedDateOfBirth(String dateOfBirth) {
        RuleOutcome outcome = evaluate(dateOfBirth, TODAY);

        assertThat(outcome.violations()).isNotEmpty().allSatisfy(violation -> {
            assertThat(violation.message()).doesNotContain(dateOfBirth);
            assertThat(violation.remediation()).doesNotContain(dateOfBirth);
        });
    }

    private static void assertFailed(RuleOutcome outcome, String message) {
        assertThat(outcome.outcome()).isEqualTo(Outcome.FAILED);
        assertThat(outcome.violations()).singleElement().satisfies(violation -> {
            assertThat(violation.field()).isEqualTo(FIELD);
            assertThat(violation.message()).isEqualTo(message);
            assertThat(violation.remediation()).isNotBlank();
        });
    }

    private RuleOutcome evaluate(String dateOfBirth, LocalDate evaluationDate) {
        return rule.evaluate(application(dateOfBirth), context(evaluationDate, RuleParameters.empty()));
    }

    private static RuleContext context(LocalDate evaluationDate, RuleParameters parameters) {
        return new RuleContext(evaluationDate, parameters);
    }

    private static FafsaApplication application(String dateOfBirth) {
        StudentInfo student = new StudentInfo("Jane", "Smith", "123456789", dateOfBirth);
        return new FafsaApplication(student, "dependent", "single", null, null, null, "CA");
    }
}
