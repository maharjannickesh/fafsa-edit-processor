# Design Decisions

## Overview

A Spring Boot service that evaluates FAFSA applications against independent, stateless edit rules. Rule logic is in code (one class per rule, discovered automatically); operational policy (severity, enabled flag, parameters, version) is in configuration. All rules run on every application, results are reported per rule with field-level violations and remediation, and an overall status is derived from severities.

## 1. Rule Representation

**Decision:** Each rule is a Java class implementing `EditRule`, discovered automatically as a Spring bean. Each rule declares a default severity; severity, enabled flag, and parameters will be overridable from configuration (Phase 5).

**Why:** Rules include conditional and cross-field logic that is clearer, type-safe, and unit-testable in code; a config DSL or rules engine is overkill for this scope.

**Trade-off:** New rule logic requires a deployment; severity and parameter changes will not.

**Decision (Phase 5 update):** Rule logic stays in code; operational policy lives in `application.yml`, bound to `EditRulesProperties`: rule-set version, per-rule enabled flag, severity override, and parameters (e.g., minimum age, valid state codes). Each rule supplies a default severity and default parameters, so configuration is optional. Unknown rule ids in configuration fail startup. The resolved rule set is built once at startup and is immutable.

**Why (Phase 5 update):** Failing startup means a typo can't silently do nothing. An immutable rule set means every request is evaluated against the same rules.

**Trade-off (Phase 5 update):** Configuration changes require a restart; there is no hot reload.

## 2. Rule Priority & Ordering

**Decision:** Rules are independent and do not depend on each other's results, so order does not affect outcomes. Results are sorted by rule id for deterministic output. Duplicate rule ids fail application startup.

**Trade-off:** Rule dependencies are not modeled; each rule handles its own prerequisites (e.g., the age rule reports an unparseable date itself).

## 3. Error Handling

**Decision:** All rules run and all violations are collected. HTTP 200 for any completed evaluation, including INVALID; HTTP 400 only for unreadable requests. Each rule runs in isolation: an unexpected exception marks that rule SKIPPED and the rest continue. Rules never throw for bad input data.

**Why:** Applicants can fix everything in one pass.

**Decision (Phase 6):** Malformed requests (invalid JSON, wrong types such as a string for a number, empty body) return 400 as RFC 9457 ProblemDetail with a generic message. Unexpected errors return a generic 500 and are logged server-side. The split is: structural problems → 400; business rule problems → 200 with per-rule results.

**Why (Phase 6):** Parser messages are never echoed because they can contain submitted data.

## 4. Rule Conflicts

**Decision:** Rules never conflict at execution time because each reports only its own finding; contradictions in the data are modeled as explicit cross-field rules. Example: the spec's invalid sample is both married and dependent, but under FAFSA rules marriage confers independence. E008 flags this as a WARNING, not a REJECT. Separately, E009 rejects unrecognized status values.

**Why:** Flagging at WARNING leaves the spec's 7 expected rejects unchanged while the inconsistency is still surfaced. Unrecognized status values would otherwise make conditional rules (E003, E007) silently not apply.

## 5. Severity Levels

**Decision:** REJECT (must fix), WARNING (flag, non-blocking), INFO (informational). Overall status precedence: INVALID (any REJECT failure) > REVIEW_REQUIRED (a REJECT rule could not be evaluated) > VALID_WITH_WARNINGS > VALID.

**Why:** REVIEW_REQUIRED exists because reporting VALID could approve a bad application, while reporting INVALID would blame the applicant for a system error.

## 6. Extensibility

**Decision:** Adding a rule means one class implementing `EditRule` plus one test class; Spring discovers it automatically, with no registration step. Phase 4 added seven rules this way without changing the engine. Rules own their prerequisites (missing or unparseable data) so they stay independent.

**Decision (Phase 5 update):** Changing a threshold, a severity, or disabling a rule is a configuration-only change. `GET /api/v1/rules` shows exactly which rules, severities, and parameters are active, and the version.

**Why (Phase 5 update):** This makes rule changes during the year auditable.

## 7. Performance

**Decision:** Each rule is a small, stateless, in-memory check (O(1) per rule), so one application takes microseconds and the engine is thread-safe with no shared mutable state. The rule set is resolved once at startup. Batch items are evaluated sequentially on purpose. The batch size is capped by configuration.

**Why:** The work is CPU-bound and tiny, so parallel streams on the shared ForkJoin pool would add contention without real gain; throughput comes from the server handling concurrent requests. The cap protects memory and latency.

**At larger scale:** The service is stateless and scales horizontally behind a load balancer; very large files would move to asynchronous processing (queue + workers) rather than synchronous HTTP.

## 8. Assumptions

| Area | Assumption | Rationale |
|------|------------|-----------|
| State codes | 50 states + DC + U.S. territories (AS, GU, MP, PR, VI); case-insensitive; list is configurable | Territory residents are eligible FAFSA applicants |
| Age | Calculated as of the evaluation date via an injectable Clock (UTC) | Spec gives no reference date; Clock keeps tests deterministic |
| SSN | Accept exactly 9 digits or the 123-45-6789 format; reject anything else | Spec requires 9 digits; dashed format is common user input |
| Income | 0 is valid; null means missing; non-negative check applies to all income fields | Zero income is a legitimate value |
| Spouse info | First name, last name, and SSN required when married | Spec lists spouse info as name and SSN |
| Household | numberInHousehold ≥ 1; numberInCollege ≥ 0 and ≤ numberInHousehold | The applicant is part of the household |
| Status values | dependencyStatus ∈ {dependent, independent}, maritalStatus ∈ {single, married}, case-insensitive; anything else is rejected | Unrecognized values would otherwise silently bypass conditional rules |
| Missing data | Each rule reports missing data it needs as a violation | Keeps every check visible in the per-rule results |
| Married + dependent | Flagged as WARNING, not REJECT | Marriage confers independence under FAFSA rules; keeps the spec's 7 expected rejects unchanged |

## 9. Production Considerations

**Decision:** SSNs are PII and never appear in responses, violation messages, or logs. Violation messages never echo submitted values. The domain records override `toString()` to mask SSNs.

**Why:** The record-generated `toString()` would print SSNs if an object were ever logged.

**Decision (Phase 7):** Micrometer metrics per rule outcome and per application status, plus an evaluation timer, exposed via Actuator. One INFO log line per evaluation with status, counts, version, and duration, and no PII. A `prod` profile switches to structured JSON (ECS) logs; local development keeps readable logs.

**Why (Phase 7):** A rule that suddenly fails much more often (e.g., the state code rule after a list change) is visible immediately. Structured logs are for log aggregation.

## 10. What I Didn't Do (and Why)

**Decision:** No hot reload of rules. In production I'd load versioned rule sets from a config service or database and swap them atomically (AtomicReference) so in-flight requests always finish on one consistent rule set.

**Why:** A restart is simple and safe at this scope.

**Decision:** No persistence. **Why:** The service is a stateless evaluator and nothing in the requirements calls for storing applications or results.

**Decision:** No authentication or authorization. **Why:** Out of scope for the exercise, but required in production given the PII.

**Decision:** No rules DSL or external rules engine. **Why:** Unnecessary for nine rules and harder to test and debug.

**Decision:** No rule-to-rule dependencies. **Why:** Each rule handles its own prerequisites.

## 11. What I'd Do Next

- Versioned rule sets per award year, selected by application date.
- Hot-reloadable configuration with an atomic swap.
- Startup validation of rule parameters (an invalid `min-age` currently surfaces at evaluation time as SKIPPED / REVIEW_REQUIRED).
- Asynchronous bulk processing for large files.
- Authentication, audit logging of evaluations, and an OpenAPI specification.

## 12. AI Usage

Design and prompt planning were done in a conversation with Claude; implementation was done with Claude Code, guided by project conventions in `.github/copilot-instructions.md`. Every prompt is logged verbatim in `docs/PROMPTS.md`. All generated code was reviewed before submission, and every design decision in this document was made and verified by me.

## 13. Testing Strategy

**Decision:** Four layers.

1. **Unit tests** for each rule, with parameterized pass, fail, boundary, null/missing, and not-applicable cases. These are most of the tests; they are fast and need no Spring context.
2. **Engine tests** with stub rules and a fixed Clock, testing ordering, exception isolation, severity, status aggregation, and configuration handling separately from real rule logic.
3. **Component tests** (`*IT`, run by Failsafe during `verify`): the full Spring context through the HTTP layer via MockMvc, with real rules and real configuration. The spec's sample applications are the golden cases (the invalid sample must produce exactly 7 REJECT failures + 1 WARNING), plus malformed requests, disabled-rule configuration, batch limits, and checks that no SSN appears in responses.
4. A **Postman collection** of black-box checks against the running service.

**Trade-off:** Component tests use MockMvc instead of a real HTTP port; it's faster and sufficient because the service has no external dependencies. A real-port smoke test would be the next addition.
