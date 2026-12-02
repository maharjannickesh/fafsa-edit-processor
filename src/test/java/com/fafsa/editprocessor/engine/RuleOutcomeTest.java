package com.fafsa.editprocessor.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class RuleOutcomeTest {

    private static final Violation VIOLATION =
            new Violation("studentInfo.ssn", "SSN must be 9 digits", "Enter a 9-digit SSN");

    @Test
    void failedWithEmptyListThrows() {
        assertThatIllegalArgumentException().isThrownBy(() -> RuleOutcome.failed(List.of()));
    }

    @Test
    void failedWithNullListThrows() {
        assertThatIllegalArgumentException().isThrownBy(() -> RuleOutcome.failed((List<Violation>) null));
    }

    @Test
    void failedCarriesItsViolations() {
        RuleOutcome outcome = RuleOutcome.failed(VIOLATION);

        assertThat(outcome.outcome()).isEqualTo(Outcome.FAILED);
        assertThat(outcome.violations()).containsExactly(VIOLATION);
    }

    @Test
    void violationsAreNeverNull() {
        assertThat(new RuleOutcome(Outcome.PASSED, null, null).violations()).isEmpty();
        assertThat(RuleOutcome.notApplicable("single applicant").violations()).isEmpty();
        assertThat(RuleOutcome.skipped("unexpected error").violations()).isEmpty();
    }

    @Test
    void violationsAreImmutableAndDetachedFromTheSourceList() {
        List<Violation> source = new ArrayList<>(List.of(VIOLATION));
        RuleOutcome outcome = RuleOutcome.failed(source);

        source.clear();

        assertThat(outcome.violations()).containsExactly(VIOLATION);
        assertThatThrownBy(() -> outcome.violations().add(VIOLATION))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void passedHasNoViolations() {
        RuleOutcome outcome = RuleOutcome.passed();

        assertThat(outcome.outcome()).isEqualTo(Outcome.PASSED);
        assertThat(outcome.violations()).isEmpty();
    }
}
