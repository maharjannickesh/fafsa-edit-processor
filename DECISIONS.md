# Design Decisions

## Overview

_TBD_

## 1. Rule Representation

**Decision:** Each rule is a Java class implementing `EditRule`, discovered automatically as a Spring bean. Each rule declares a default severity; severity, enabled flag, and parameters will be overridable from configuration (Phase 5).

**Why:** Rules include conditional and cross-field logic that is clearer, type-safe, and unit-testable in code; a config DSL or rules engine is overkill for this scope.

**Trade-off:** New rule logic requires a deployment; severity and parameter changes will not.

## 2. Rule Priority & Ordering

**Decision:** Rules are independent and do not depend on each other's results, so order does not affect outcomes. Results are sorted by rule id for deterministic output. Duplicate rule ids fail application startup.

**Trade-off:** Rule dependencies are not modeled; each rule handles its own prerequisites (e.g., the age rule reports an unparseable date itself).

## 3. Error Handling

**Decision:** All rules run and all violations are collected. HTTP 200 for any completed evaluation, including INVALID; HTTP 400 only for unreadable requests. Each rule runs in isolation: an unexpected exception marks that rule SKIPPED and the rest continue. Rules never throw for bad input data.

**Why:** Applicants can fix everything in one pass.

## 4. Rule Conflicts

**Decision:** Rules never conflict at execution time because each reports only its own finding; contradictions in the data are modeled as explicit cross-field rules. Example: the spec's invalid sample is both married and dependent, but under FAFSA rules marriage confers independence. E008 flags this as a WARNING, not a REJECT. Separately, E009 rejects unrecognized status values.

**Why:** Flagging at WARNING leaves the spec's 7 expected rejects unchanged while the inconsistency is still surfaced. Unrecognized status values would otherwise make conditional rules (E003, E007) silently not apply.

## 5. Severity Levels

**Decision:** REJECT (must fix), WARNING (flag, non-blocking), INFO (informational). Overall status precedence: INVALID (any REJECT failure) > REVIEW_REQUIRED (a REJECT rule could not be evaluated) > VALID_WITH_WARNINGS > VALID.

**Why:** REVIEW_REQUIRED exists because reporting VALID could approve a bad application, while reporting INVALID would blame the applicant for a system error.

## 6. Extensibility

**Decision:** Adding a rule means one class implementing `EditRule` plus one test class; Spring discovers it automatically, with no registration step. Phase 4 added seven rules this way without changing the engine. Rules own their prerequisites (missing or unparseable data) so they stay independent.

## 7. Performance

_TBD_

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

_TBD_

## 10. What I Didn't Do (and Why)

_TBD_

## 11. What I'd Do Next

_TBD_

## 12. AI Usage

_TBD_

## 13. Testing Strategy

_TBD_
