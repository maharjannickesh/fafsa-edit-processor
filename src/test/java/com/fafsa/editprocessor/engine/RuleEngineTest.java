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
import java.util.Map;
import java.util.function.Function;

import org.junit.jupiter.api.Test;

import com.fafsa.editprocessor.config.EditRulesProperties;
import com.fafsa.editprocessor.config.EditRulesProperties.RuleSettings;
import com.fafsa.editprocessor.domain.FafsaApplication;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

class RuleEngineTest {

    // Late evening UTC, so the evaluation date proves the clock's zone is used.
    private static final Instant NOW = Instant.parse("2026-03-01T23:30:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);
    private static final FafsaApplication APPLICATION =
            new FafsaApplication(null, "independent", "single", null, null, null, "CA");
    private static final Violation VIOLATION = new Violation("field", "message", "remediation");
    private static final EditRulesProperties NO_CONFIG = new EditRulesProperties("unversioned", null);

    @Test
    void resultsAreSortedByIdRegardlessOfInjectionOrder() {
        RuleEngine engine = engine(List.of(passing("E003"), passing("E001"), passing("E002")), CLOCK, NO_CONFIG);

        ValidationReport report = engine.evaluate(APPLICATION);

        assertThat(report.results()).extracting(RuleResult::ruleId).containsExactly("E001", "E002", "E003");
    }

    @Test
    void throwingRuleIsSkippedAndOtherRulesStillRun() {
        EditRule throwing = stub("E002", Severity.REJECT, context -> {
            throw new IllegalStateException("boom");
        });
        RuleEngine engine = engine(List.of(passing("E001"), throwing, passing("E003")), CLOCK, NO_CONFIG);

        ValidationReport report = engine.evaluate(APPLICATION);

        assertThat(report.results()).extracting(RuleResult::outcome)
                .containsExactly(Outcome.PASSED, Outcome.SKIPPED, Outcome.PASSED);
        assertThat(report.results().get(1).note()).isEqualTo("Rule could not be evaluated");
        assertThat(report.status()).isEqualTo(ApplicationStatus.REVIEW_REQUIRED);
    }

    @Test
    void ruleReturningNullIsSkipped() {
        RuleEngine engine = engine(List.of(stub("E001", Severity.REJECT, context -> null)), CLOCK, NO_CONFIG);

        assertThat(engine.evaluate(APPLICATION).results()).extracting(RuleResult::outcome)
                .containsExactly(Outcome.SKIPPED);
    }

    @Test
    void duplicateIdsFailAtConstruction() {
        assertThatIllegalStateException()
                .isThrownBy(() -> engine(List.of(passing("E001"), passing("E001")), CLOCK, NO_CONFIG))
                .withMessageContaining("E001");
    }

    @Test
    void nullApplicationIsRejected() {
        RuleEngine engine = engine(List.of(passing("E001")), CLOCK, NO_CONFIG);

        assertThatNullPointerException().isThrownBy(() -> engine.evaluate(null));
    }

    @Test
    void evaluatedAtIsTheClockInstant() {
        RuleEngine engine = engine(List.of(passing("E001")), CLOCK, NO_CONFIG);

        assertThat(engine.evaluate(APPLICATION).evaluatedAt()).isEqualTo(NOW);
    }

    @Test
    void everyRuleReceivesTheSameEvaluationDate() {
        List<LocalDate> seen = new ArrayList<>();
        Function<RuleContext, RuleOutcome> recording = context -> {
            seen.add(context.evaluationDate());
            return RuleOutcome.passed();
        };
        RuleEngine engine = engine(List.of(
                stub("E001", Severity.REJECT, recording),
                stub("E002", Severity.REJECT, recording),
                stub("E003", Severity.REJECT, recording)), CLOCK, NO_CONFIG);

        engine.evaluate(APPLICATION);

        assertThat(seen).hasSize(3).containsOnly(LocalDate.of(2026, 3, 1));
    }

    @Test
    void resultCarriesTheRulesDefaultSeverityAndViolations() {
        RuleEngine engine = engine(
                List.of(stub("E001", Severity.WARNING, context -> RuleOutcome.failed(VIOLATION))), CLOCK, NO_CONFIG);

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
        RuleEngine engine = engine(List.of(
                passing("E001"),
                passing("E002"),
                stub("E003", Severity.REJECT, context -> RuleOutcome.failed(VIOLATION)),
                stub("E004", Severity.REJECT, context -> RuleOutcome.notApplicable("n/a")),
                stub("E005", Severity.REJECT, context -> {
                    throw new IllegalStateException("boom");
                })), CLOCK, NO_CONFIG);

        ValidationReport report = engine.evaluate(APPLICATION);

        assertThat(report.summary()).isEqualTo(new Summary(5, 2, 1, 1, 1));
        assertThat(report.status()).isEqualTo(ApplicationStatus.INVALID);
    }

    @Test
    void disabledRuleIsAbsentFromResults() {
        EditRulesProperties properties = config(Map.of("E002", new RuleSettings(false, null, null)));
        RuleEngine engine = engine(List.of(passing("E001"), passing("E002"), passing("E003")), CLOCK,
                properties);

        ValidationReport report = engine.evaluate(APPLICATION);

        assertThat(report.results()).extracting(RuleResult::ruleId).containsExactly("E001", "E003");
        assertThat(report.summary().evaluated()).isEqualTo(2);
        assertThat(engine.configuredRules()).extracting(ConfiguredRule::enabled)
                .containsExactly(true, false, true);
    }

    @Test
    void disabledRuleIsNeverInvoked() {
        List<String> invoked = new ArrayList<>();
        EditRule recording = stub("E001", Severity.REJECT, context -> {
            invoked.add("E001");
            return RuleOutcome.failed(VIOLATION);
        });
        RuleEngine engine = engine(List.of(recording), CLOCK,
                config(Map.of("E001", new RuleSettings(false, null, null))));

        ValidationReport report = engine.evaluate(APPLICATION);

        assertThat(invoked).isEmpty();
        assertThat(report.status()).isEqualTo(ApplicationStatus.VALID);
    }

    @Test
    void configuredSeverityOverridesTheRulesDefault() {
        EditRule rejecting = stub("E001", Severity.REJECT, context -> RuleOutcome.failed(VIOLATION));
        RuleEngine engine = engine(List.of(rejecting), CLOCK,
                config(Map.of("E001", new RuleSettings(null, Severity.WARNING, null))));

        ValidationReport report = engine.evaluate(APPLICATION);

        assertThat(report.results()).extracting(RuleResult::severity).containsExactly(Severity.WARNING);
        assertThat(report.status()).isEqualTo(ApplicationStatus.VALID_WITH_WARNINGS);
    }

    @Test
    void settingsWithoutOverridesKeepTheRulesDefaults() {
        EditRule warning = stub("E001", Severity.WARNING, context -> RuleOutcome.failed(VIOLATION));
        RuleEngine engine = engine(List.of(warning), CLOCK,
                config(Map.of("E001", new RuleSettings(null, null, null))));

        assertThat(engine.configuredRules()).singleElement().satisfies(configured -> {
            assertThat(configured.enabled()).isTrue();
            assertThat(configured.severity()).isEqualTo(Severity.WARNING);
            assertThat(configured.parameters().values()).isEmpty();
        });
    }

    @Test
    void configuredParametersReachOnlyTheirOwnRule() {
        List<Map<String, String>> seen = new ArrayList<>();
        Function<RuleContext, RuleOutcome> recording = context -> {
            seen.add(context.parameters().values());
            return RuleOutcome.passed();
        };
        RuleEngine engine = engine(
                List.of(stub("E001", Severity.REJECT, recording), stub("E002", Severity.REJECT, recording)),
                CLOCK, config(Map.of("E001", new RuleSettings(null, null, Map.of("min-age", "18")))));

        engine.evaluate(APPLICATION);

        assertThat(seen).containsExactly(Map.of("min-age", "18"), Map.of());
    }

    @Test
    void unknownRuleIdInConfigurationFailsAtConstruction() {
        EditRulesProperties properties = config(Map.of(
                "E001", new RuleSettings(null, null, null),
                "E999_TYPO", new RuleSettings(false, null, null)));

        assertThatIllegalStateException()
                .isThrownBy(() -> engine(List.of(passing("E001")), CLOCK, properties))
                .withMessageContaining("E999_TYPO");
    }

    @Test
    void ruleSetVersionComesFromConfiguration() {
        RuleEngine engine = engine(List.of(passing("E001")), CLOCK,
                new EditRulesProperties("2026-27.1", null));

        assertThat(engine.ruleSetVersion()).isEqualTo("2026-27.1");
        assertThat(engine.evaluate(APPLICATION).ruleSetVersion()).isEqualTo("2026-27.1");
    }

    @Test
    void evaluationRecordsOutcomeStatusAndTimerMetrics() {
        MeterRegistry registry = new SimpleMeterRegistry();
        RuleEngine engine = new RuleEngine(List.of(
                passing("E001"),
                stub("E002", Severity.REJECT, context -> RuleOutcome.failed(VIOLATION))), CLOCK, NO_CONFIG, registry);

        engine.evaluate(APPLICATION);

        assertThat(registry.get("fafsa.edits.rule.outcomes").tags("rule", "E001", "outcome", "PASSED")
                .counter().count()).isEqualTo(1.0);
        assertThat(registry.get("fafsa.edits.rule.outcomes").tags("rule", "E002", "outcome", "FAILED")
                .counter().count()).isEqualTo(1.0);
        assertThat(registry.find("fafsa.edits.rule.outcomes").counters()).hasSize(2);
        assertThat(registry.get("fafsa.edits.applications").tag("status", "INVALID").counter().count())
                .isEqualTo(1.0);
        assertThat(registry.find("fafsa.edits.applications").counters()).hasSize(1);
        assertThat(registry.get("fafsa.edits.evaluation").timer().count()).isEqualTo(1L);

        engine.evaluate(APPLICATION);

        assertThat(registry.get("fafsa.edits.rule.outcomes").tags("rule", "E002", "outcome", "FAILED")
                .counter().count()).isEqualTo(2.0);
        assertThat(registry.get("fafsa.edits.evaluation").timer().count()).isEqualTo(2L);
    }

    @Test
    void disabledRuleRecordsNoOutcomeMetric() {
        MeterRegistry registry = new SimpleMeterRegistry();
        RuleEngine engine = new RuleEngine(List.of(passing("E001"), passing("E002")), CLOCK,
                config(Map.of("E002", new RuleSettings(false, null, null))), registry);

        engine.evaluate(APPLICATION);

        assertThat(registry.find("fafsa.edits.rule.outcomes").tag("rule", "E002").counters()).isEmpty();
        assertThat(registry.find("fafsa.edits.rule.outcomes").tag("rule", "E001").counters()).hasSize(1);
    }

    private static RuleEngine engine(List<EditRule> rules, Clock clock, EditRulesProperties properties) {
        return new RuleEngine(rules, clock, properties, new SimpleMeterRegistry());
    }

    private static EditRulesProperties config(Map<String, RuleSettings> rules) {
        return new EditRulesProperties("test", rules);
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
