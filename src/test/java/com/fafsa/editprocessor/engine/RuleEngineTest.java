package com.fafsa.editprocessor.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import org.junit.jupiter.api.Test;

import com.fafsa.editprocessor.domain.FafsaApplication;

class RuleEngineTest {

    // Late evening UTC, so the evaluation date proves the clock's zone is used.
    private static final Instant NOW = Instant.parse("2026-03-01T23:30:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    private static final FafsaApplication APPLICATION =
            new FafsaApplication(null, "independent", "single", null, null, null, "CA");
    private static final Violation VIOLATION = new Violation("field", "message", "remediation");

    @Test
    void resultsAreSortedByIdRegardlessOfInjectionOrder() {
        RuleEngine engine = new RuleEngine(List.of(passing("E003"), passing("E001"), passing("E002")), CLOCK);

        ValidationReport report = engine.evaluate(APPLICATION);

        assertThat(report.results()).extracting(RuleResult::ruleId).containsExactly("E001", "E002", "E003");
    }

    @Test
    void throwingRuleIsSkippedAndOtherRulesStillRun() {
        EditRule throwing = stub("E002", Severity.REJECT, context -> {
            throw new IllegalStateException("boom");
        });
        RuleEngine engine = new RuleEngine(List.of(passing("E001"), throwing, passing("E003")), CLOCK);

        ValidationReport report = engine.evaluate(APPLICATION);

        assertThat(report.results()).extracting(RuleResult::outcome)
                .containsExactly(Outcome.PASSED, Outcome.SKIPPED, Outcome.PASSED);
        assertThat(report.results().get(1).note()).isEqualTo("Rule could not be evaluated");
        assertThat(report.status()).isEqualTo(ApplicationStatus.REVIEW_REQUIRED);
    }

    @Test
    void ruleReturningNullIsSkipped() {
        RuleEngine engine = new RuleEngine(List.of(stub("E001", Severity.REJECT, context -> null)), CLOCK);

        assertThat(engine.evaluate(APPLICATION).results()).extracting(RuleResult::outcome)
                .containsExactly(Outcome.SKIPPED);
    }

    @Test
    void duplicateIdsFailAtConstruction() {
        assertThatIllegalStateException()
                .isThrownBy(() -> new RuleEngine(List.of(passing("E001"), passing("E001")), CLOCK))
                .withMessageContaining("E001");
    }

    @Test
    void nullApplicationIsRejected() {
        RuleEngine engine = new RuleEngine(List.of(passing("E001")), CLOCK);

        assertThatNullPointerException().isThrownBy(() -> engine.evaluate(null));
    }

    @Test
    void evaluatedAtIsTheClockInstant() {
        RuleEngine engine = new RuleEngine(List.of(passing("E001")), CLOCK);

        assertThat(engine.evaluate(APPLICATION).evaluatedAt()).isEqualTo(NOW);
    }

    @Test
    void everyRuleReceivesTheSameEvaluationDate() {
        List<LocalDate> seen = new ArrayList<>();
        Function<RuleContext, RuleOutcome> recording = context -> {
            seen.add(context.evaluationDate());
            return RuleOutcome.passed();
        };
        RuleEngine engine = new RuleEngine(List.of(
                stub("E001", Severity.REJECT, recording),
                stub("E002", Severity.REJECT, recording),
                stub("E003", Severity.REJECT, recording)), CLOCK);

        engine.evaluate(APPLICATION);

        assertThat(seen).hasSize(3).containsOnly(LocalDate.of(2026, 3, 1));
    }

    @Test
    void resultCarriesTheRulesDefaultSeverityAndViolations() {
        RuleEngine engine = new RuleEngine(
                List.of(stub("E001", Severity.WARNING, context -> RuleOutcome.failed(VIOLATION))), CLOCK);

        ValidationReport report = engine.evaluate(APPLICATION);

        assertThat(report.results()).singleElement().satisfies(result -> {
            assertThat(result.ruleId()).isEqualTo("E001");
            assertThat(result.description()).isEqualTo("stub E001");
            assertThat(result.severity()).isEqualTo(Severity.WARNING);
            assertThat(result.outcome()).isEqualTo(Outcome.FAILED);
            assertThat(result.violations()).containsExactly(VIOLATION);
        });
        assertThat(report.status()).isEqualTo(ApplicationStatus.VALID_WITH_WARNINGS);
    }

    @Test
    void summaryCountsEachOutcome() {
        RuleEngine engine = new RuleEngine(List.of(
                passing("E001"),
                passing("E002"),
                stub("E003", Severity.REJECT, context -> RuleOutcome.failed(VIOLATION)),
                stub("E004", Severity.REJECT, context -> RuleOutcome.notApplicable("n/a")),
                stub("E005", Severity.REJECT, context -> {
                    throw new IllegalStateException("boom");
                })), CLOCK);

        ValidationReport report = engine.evaluate(APPLICATION);

        assertThat(report.summary()).isEqualTo(new Summary(5, 2, 1, 1, 1));
        assertThat(report.status()).isEqualTo(ApplicationStatus.INVALID);
        assertThat(report.ruleSetVersion()).isEqualTo("unversioned");
    }

    private static EditRule passing(String id) {
        return stub(id, Severity.REJECT, context -> RuleOutcome.passed());
    }

    private static EditRule stub(String id, Severity severity, Function<RuleContext, RuleOutcome> behavior) {
        return new EditRule() {
            @Override
            public String id() {
                return id;
            }

            @Override
            public String description() {
                return "stub " + id;
            }

            @Override
            public Severity defaultSeverity() {
                return severity;
            }

            @Override
            public RuleOutcome evaluate(FafsaApplication application, RuleContext context) {
                return behavior.apply(context);
            }
        };
    }
}
