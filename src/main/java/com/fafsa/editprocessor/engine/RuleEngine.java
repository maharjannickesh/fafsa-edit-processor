package com.fafsa.editprocessor.engine;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.fafsa.editprocessor.config.EditRulesProperties;
import com.fafsa.editprocessor.config.EditRulesProperties.RuleSettings;
import com.fafsa.editprocessor.domain.FafsaApplication;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;

/**
 * Runs every enabled edit rule against an application and aggregates the results.
 *
 * <p>The rule set is resolved against configuration once, at construction, and is immutable,
 * so every request is evaluated against the same rules.
 */
@Service
public class RuleEngine {

    private static final Logger log = LoggerFactory.getLogger(RuleEngine.class);

    static final String RULE_OUTCOMES_METRIC = "fafsa.edits.rule.outcomes";
    static final String APPLICATIONS_METRIC = "fafsa.edits.applications";
    static final String EVALUATION_METRIC = "fafsa.edits.evaluation";

    private final List<ConfiguredRule> configuredRules;
    private final String ruleSetVersion;
    private final Clock clock;
    private final MeterRegistry meterRegistry;
    private final Timer evaluationTimer;

    public RuleEngine(List<EditRule> rules, Clock clock, EditRulesProperties properties,
            MeterRegistry meterRegistry) {
        Set<String> ids = new HashSet<>();
        for (EditRule rule : rules) {
            if (!ids.add(rule.id())) {
                throw new IllegalStateException("Duplicate edit rule id: " + rule.id());
            }
        }

        Set<String> unknownIds = new TreeSet<>(properties.rules().keySet());
        unknownIds.removeAll(ids);
        if (!unknownIds.isEmpty()) {
            throw new IllegalStateException("Configuration refers to unknown edit rule ids: " + unknownIds);
        }

        this.configuredRules = rules.stream()
                .sorted(Comparator.comparing(EditRule::id))
                .map(rule -> configure(rule, properties.rules().get(rule.id())))
                .toList();
        this.ruleSetVersion = properties.ruleSetVersion();
        this.clock = clock;
        this.meterRegistry = meterRegistry;
        this.evaluationTimer = meterRegistry.timer(EVALUATION_METRIC);
    }

    private static ConfiguredRule configure(EditRule rule, RuleSettings settings) {
        boolean enabled = settings == null || settings.enabled() == null || settings.enabled();
        Severity severity = settings == null || settings.severity() == null
                ? rule.defaultSeverity()
                : settings.severity();
        RuleParameters parameters = settings == null ? RuleParameters.empty() : new RuleParameters(settings.params());
        return new ConfiguredRule(rule, enabled, severity, parameters);
    }

    public String ruleSetVersion() {
        return ruleSetVersion;
    }

    /** Every known rule with its resolved configuration, sorted by id, including disabled rules. */
    public List<ConfiguredRule> configuredRules() {
        return configuredRules;
    }

    public ValidationReport evaluate(FafsaApplication application) {
        Objects.requireNonNull(application, "application");
        long startNanos = System.nanoTime();

        Instant evaluatedAt = clock.instant();
        LocalDate evaluationDate = LocalDate.ofInstant(evaluatedAt, clock.getZone());

        List<RuleResult> results = new ArrayList<>(configuredRules.size());
        for (ConfiguredRule configured : configuredRules) {
            if (!configured.enabled()) {
                continue;
            }
            EditRule rule = configured.rule();
            RuleOutcome outcome = run(configured, application, evaluationDate);
            results.add(new RuleResult(rule.id(), rule.description(), configured.severity(),
                    outcome.outcome(), outcome.violations(), outcome.note()));
        }
        results = List.copyOf(results);

        ApplicationStatus status = StatusAggregator.aggregate(results);
        Summary summary = Summary.from(results);
        long durationNanos = System.nanoTime() - startNanos;

        recordMetrics(status, results, durationNanos);
        // Status, counts, version and duration only: never application data.
        log.info("Evaluated application: status={}, evaluated={}, passed={}, failed={}, notApplicable={}, "
                + "skipped={}, ruleSetVersion={}, durationMs={}",
                status, summary.evaluated(), summary.passed(), summary.failed(), summary.notApplicable(),
                summary.skipped(), ruleSetVersion, TimeUnit.NANOSECONDS.toMillis(durationNanos));

        return new ValidationReport(status, ruleSetVersion, evaluatedAt, summary, results);
    }

    private void recordMetrics(ApplicationStatus status, List<RuleResult> results, long durationNanos) {
        for (RuleResult result : results) {
            meterRegistry.counter(RULE_OUTCOMES_METRIC, "rule", result.ruleId(), "outcome", result.outcome().name())
                    .increment();
        }
        meterRegistry.counter(APPLICATIONS_METRIC, "status", status.name()).increment();
        evaluationTimer.record(durationNanos, TimeUnit.NANOSECONDS);
    }

    private RuleOutcome run(ConfiguredRule configured, FafsaApplication application, LocalDate evaluationDate) {
        EditRule rule = configured.rule();
        try {
            RuleContext context = new RuleContext(evaluationDate, configured.parameters());
            return Objects.requireNonNull(rule.evaluate(application, context), "rule returned no outcome");
        } catch (RuntimeException e) {
            log.error("Rule {} could not be evaluated", rule.id(), e);
            return RuleOutcome.skipped("Rule could not be evaluated");
        }
    }
}
