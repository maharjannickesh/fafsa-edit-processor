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
import com.fafsa.editprocessor.domain.StudentInfo;
import com.fafsa.editprocessor.engine.Outcome;
import com.fafsa.editprocessor.engine.RuleContext;
import com.fafsa.editprocessor.engine.RuleOutcome;
import com.fafsa.editprocessor.engine.RuleParameters;
import com.fafsa.editprocessor.engine.Severity;
import com.fafsa.editprocessor.engine.Violation;

class SsnFormatRuleTest {

    private static final String REQUIRED = "Student SSN is required";
    private static final String VALID_SSN = "123456789";

    private final SsnFormatRule rule = new SsnFormatRule();
    private final RuleContext context = new RuleContext(LocalDate.of(2026, 1, 1), RuleParameters.empty());

    @Test
    void declaresIdDescriptionAndRejectSeverity() {
        assertThat(rule.id()).isEqualTo("E002_SSN_FORMAT");
        assertThat(rule.description()).isEqualTo("SSN must be 9 digits");
        assertThat(rule.defaultSeverity()).isEqualTo(Severity.REJECT);
    }

    @ParameterizedTest
    @ValueSource(strings = {"123456789", "123-45-6789"})
    void validStudentSsnPasses(String ssn) {
        RuleOutcome outcome = evaluate(application(ssn, null));

        assertThat(outcome.outcome()).isEqualTo(Outcome.PASSED);
        assertThat(outcome.violations()).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"12345678", "1234567890", "12345-6789", "123 45 6789", "abcdefghi", "invalid",
            "123-45-678a"})
    void malformedStudentSsnFails(String ssn) {
        RuleOutcome outcome = evaluate(application(ssn, null));

        assertThat(outcome.outcome()).isEqualTo(Outcome.FAILED);
        assertThat(outcome.violations()).singleElement().satisfies(violation -> {
            assertThat(violation.field()).isEqualTo("studentInfo.ssn");
            assertThat(violation.message()).startsWith("Student SSN must be 9 digits");
            assertThat(violation.remediation()).isNotBlank();
        });
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void missingStudentSsnIsRequired(String ssn) {
        RuleOutcome outcome = evaluate(application(ssn, null));

        assertThat(outcome.outcome()).isEqualTo(Outcome.FAILED);
        assertThat(outcome.violations()).singleElement().satisfies(violation -> {
            assertThat(violation.field()).isEqualTo("studentInfo.ssn");
            assertThat(violation.message()).isEqualTo(REQUIRED);
        });
    }

    @Test
    void nullStudentInfoIsRequired() {
        FafsaApplication application = new FafsaApplication(null, "dependent", "single", null, null, null, "CA");

        RuleOutcome outcome = evaluate(application);

        assertThat(outcome.outcome()).isEqualTo(Outcome.FAILED);
        assertThat(outcome.violations()).extracting(Violation::field, Violation::message)
                .containsExactly(tuple("studentInfo.ssn", REQUIRED));
    }

    @Test
    void validStudentWithMalformedSpouseReportsOnlyTheSpouse() {
        RuleOutcome outcome = evaluate(application(VALID_SSN, new SpouseInfo("Sam", "Doe", "invalid")));

        assertThat(outcome.outcome()).isEqualTo(Outcome.FAILED);
        assertThat(outcome.violations()).extracting(Violation::field).containsExactly("spouseInfo.ssn");
    }

    @Test
    void malformedStudentAndSpouseReportBoth() {
        RuleOutcome outcome = evaluate(application("12345678", new SpouseInfo("Sam", "Doe", "abc")));

        assertThat(outcome.outcome()).isEqualTo(Outcome.FAILED);
        assertThat(outcome.violations()).extracting(Violation::field)
                .containsExactly("studentInfo.ssn", "spouseInfo.ssn");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void missingSpouseSsnIsNotThisRulesConcern(String spouseSsn) {
        RuleOutcome outcome = evaluate(application(VALID_SSN, new SpouseInfo("Sam", "Doe", spouseSsn)));

        assertThat(outcome.outcome()).isEqualTo(Outcome.PASSED);
    }

    @Test
    void validSpouseSsnPasses() {
        RuleOutcome outcome = evaluate(application(VALID_SSN, new SpouseInfo("Sam", "Doe", "987-65-4321")));

        assertThat(outcome.outcome()).isEqualTo(Outcome.PASSED);
    }

    // Inputs here must not be substrings of the example SSNs quoted in the format message.
    @ParameterizedTest
    @ValueSource(strings = {"98765432", "9876543210", "98765-4321", "987 65 4321", "abcdefghi", "invalid",
            "987-65-432a"})
    void messagesNeverEchoTheSubmittedSsn(String ssn) {
        RuleOutcome outcome = evaluate(application(ssn, new SpouseInfo("Sam", "Doe", ssn)));

        assertThat(outcome.violations()).hasSize(2).allSatisfy(violation -> {
            assertThat(violation.message()).doesNotContain(ssn);
            assertThat(violation.remediation()).doesNotContain(ssn);
        });
    }

    private RuleOutcome evaluate(FafsaApplication application) {
        return rule.evaluate(application, context);
    }

    private static FafsaApplication application(String studentSsn, SpouseInfo spouse) {
        StudentInfo student = new StudentInfo("Jane", "Smith", studentSsn, "2003-05-15");
        return new FafsaApplication(student, "independent", spouse == null ? "single" : "married", spouse, null,
                null, "CA");
    }
}
