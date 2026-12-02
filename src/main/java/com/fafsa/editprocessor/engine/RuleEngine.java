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

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.fafsa.editprocessor.domain.FafsaApplication;

/** Runs every registered edit rule against an application and aggregates the results. */
@Service
public class RuleEngine {

    private static final Logger log = LoggerFactory.getLogger(RuleEngine.class);

    /** Temporary placeholder until rule-set versioning arrives in Phase 5. */
    private static final String RULE_SET_VERSION = "unversioned";

    private final List<EditRule> rules;
    private final Clock clock;

    public RuleEngine(List<EditRule> rules, Clock clock) {
        Set<String> ids = new HashSet<>();
        for (EditRule rule : rules) {
            if (!ids.add(rule.id())) {
                throw new IllegalStateException("Duplicate edit rule id: " + rule.id());
            }
        }
        this.rules = rules.stream().sorted(Comparator.comparing(EditRule::id)).toList();
        this.clock = clock;
    }

    public ValidationReport evaluate(FafsaApplication application) {
        Objects.requireNonNull(application, "application");

        Instant evaluatedAt = clock.instant();
        LocalDate evaluationDate = LocalDate.ofInstant(evaluatedAt, clock.getZone());

        List<RuleResult> results = new ArrayList<>(rules.size());
        for (EditRule rule : rules) {
            RuleOutcome outcome = run(rule, application, evaluationDate);
            results.add(new RuleResult(rule.id(), rule.description(), rule.defaultSeverity(),
                    outcome.outcome(), outcome.violations(), outcome.note()));
        }
        results = List.copyOf(results);

        ApplicationStatus status = StatusAggregator.aggregate(results);
        Summary summary = Summary.from(results);
        log.debug("Evaluated application: status={}, evaluated={}, passed={}, failed={}, notApplicable={}, skipped={}",
                status, summary.evaluated(), summary.passed(), summary.failed(), summary.notApplicable(),
                summary.skipped());

        return new ValidationReport(status, RULE_SET_VERSION, evaluatedAt, summary, results);
    }

    private RuleOutcome run(EditRule rule, FafsaApplication application, LocalDate evaluationDate) {
        try {
            RuleContext context = new RuleContext(evaluationDate, RuleParameters.empty());
            return Objects.requireNonNull(rule.evaluate(application, context), "rule returned no outcome");
        } catch (RuntimeException e) {
            log.error("Rule {} could not be evaluated", rule.id(), e);
            return RuleOutcome.skipped("Rule could not be evaluated");
        }
    }
}
