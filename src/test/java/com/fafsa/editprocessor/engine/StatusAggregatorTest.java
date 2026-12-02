package com.fafsa.editprocessor.engine;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

class StatusAggregatorTest {

    @Test
    void noResultsIsValid() {
        assertThat(StatusAggregator.aggregate(List.of())).isEqualTo(ApplicationStatus.VALID);
    }

    @Test
    void allPassedIsValid() {
        assertThat(StatusAggregator.aggregate(List.of(
                result(Severity.REJECT, Outcome.PASSED),
                result(Severity.WARNING, Outcome.NOT_APPLICABLE))))
                .isEqualTo(ApplicationStatus.VALID);
    }

    @Test
    void rejectFailureIsInvalid() {
        assertThat(StatusAggregator.aggregate(List.of(
                result(Severity.REJECT, Outcome.PASSED),
                result(Severity.REJECT, Outcome.FAILED))))
                .isEqualTo(ApplicationStatus.INVALID);
    }

    @Test
    void rejectFailureBeatsWarningFailure() {
        assertThat(StatusAggregator.aggregate(List.of(
                result(Severity.WARNING, Outcome.FAILED),
                result(Severity.REJECT, Outcome.FAILED))))
                .isEqualTo(ApplicationStatus.INVALID);
    }

    @Test
    void rejectFailureBeatsSkippedReject() {
        assertThat(StatusAggregator.aggregate(List.of(
                result(Severity.REJECT, Outcome.SKIPPED),
                result(Severity.REJECT, Outcome.FAILED))))
                .isEqualTo(ApplicationStatus.INVALID);
    }

    @Test
    void skippedRejectRequiresReview() {
        assertThat(StatusAggregator.aggregate(List.of(
                result(Severity.REJECT, Outcome.PASSED),
                result(Severity.REJECT, Outcome.SKIPPED))))
                .isEqualTo(ApplicationStatus.REVIEW_REQUIRED);
    }

    @Test
    void skippedRejectBeatsWarningFailure() {
        assertThat(StatusAggregator.aggregate(List.of(
                result(Severity.WARNING, Outcome.FAILED),
                result(Severity.REJECT, Outcome.SKIPPED))))
                .isEqualTo(ApplicationStatus.REVIEW_REQUIRED);
    }

    @Test
    void skippedWarningDoesNotRequireReview() {
        assertThat(StatusAggregator.aggregate(List.of(result(Severity.WARNING, Outcome.SKIPPED))))
                .isEqualTo(ApplicationStatus.VALID);
    }

    @Test
    void warningFailureIsValidWithWarnings() {
        assertThat(StatusAggregator.aggregate(List.of(
                result(Severity.REJECT, Outcome.PASSED),
                result(Severity.WARNING, Outcome.FAILED))))
                .isEqualTo(ApplicationStatus.VALID_WITH_WARNINGS);
    }

    @Test
    void infoFailureIsValid() {
        assertThat(StatusAggregator.aggregate(List.of(
                result(Severity.INFO, Outcome.FAILED),
                result(Severity.INFO, Outcome.SKIPPED))))
                .isEqualTo(ApplicationStatus.VALID);
    }

    private static RuleResult result(Severity severity, Outcome outcome) {
        List<Violation> violations = outcome == Outcome.FAILED
                ? List.of(new Violation("field", "message", "remediation"))
                : List.of();
        return new RuleResult("E000_TEST", "test rule", severity, outcome, violations, null);
    }
}
