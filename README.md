# FAFSA Edit Rule Processor

A Spring Boot REST service that applies FAFSA validation rules ("edits") to student aid application data. It runs every rule, collects every violation, and returns a per-rule report with an overall status, so an applicant can fix all problems in one pass. Rule severity, parameters, and enabled state are configurable without code changes.

## Prerequisites

- Java 21. Maven is provided by the wrapper (`./mvnw`); no separate install is needed.

## Build, Run, Test

```bash
./mvnw clean verify        # compile, unit tests, component (*IT) tests, coverage report
./mvnw spring-boot:run     # start on http://localhost:8080
```

`verify` writes a JaCoCo coverage report to `target/site/jacoco/index.html`.

To run with the `prod` profile (structured JSON logs):

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=prod
```

## API

| Method | Path | Purpose |
|--------|------|---------|
| POST | `/api/v1/applications/validate` | Validate one application |
| POST | `/api/v1/applications/validate/batch` | Validate a JSON array of applications (up to `edits.batch.max-size`, default 500) |
| GET | `/api/v1/rules` | List the active rule set: version, severities, parameters, enabled flags |
| GET | `/actuator/health` | Health check |

Per-rule metrics are available at `/actuator/metrics/fafsa.edits.rule.outcomes`.

## Example

```bash
curl -X POST http://localhost:8080/api/v1/applications/validate \
  -H "Content-Type: application/json" \
  -d @src/test/resources/samples/invalid-application.json
```

Response (trimmed to one of the nine results):

```json
{
  "status": "INVALID",
  "ruleSetVersion": "2026-27.1",
  "evaluatedAt": "2026-12-02T03:35:00.365968Z",
  "summary": { "evaluated": 9, "passed": 1, "failed": 8, "notApplicable": 0, "skipped": 0 },
  "results": [
    {
      "ruleId": "E003_DEPENDENT_PARENT_INCOME",
      "description": "Parent income is required for dependent students",
      "severity": "REJECT",
      "outcome": "FAILED",
      "violations": [
        {
          "field": "income.parentIncome",
          "message": "Parent income is required for dependent students",
          "remediation": "Enter parent income; enter 0 if parents had no income"
        }
      ],
      "note": null
    }
  ]
}
```

## Status codes

| Code | Meaning |
|------|---------|
| 200 | The request was evaluated, even if the application is `INVALID` |
| 400 | Malformed request (invalid JSON, wrong value type, empty body) or invalid batch (empty, too large, null element) |
| 415 | Wrong content type; requests must be `application/json` |

Errors are returned as RFC 9457 problem details and never echo submitted data.

## Application statuses

- `VALID` — no rule failed at REJECT or WARNING severity.
- `VALID_WITH_WARNINGS` — at least one WARNING rule failed; the application can still be processed.
- `REVIEW_REQUIRED` — a REJECT rule could not be evaluated, so the application cannot be certified valid.
- `INVALID` — at least one REJECT rule failed; the application must be corrected.

## Rules

| Id | Description | Default severity |
|----|-------------|------------------|
| `E001_STUDENT_MIN_AGE` | Student must be at least the minimum age (default 14) | REJECT |
| `E002_SSN_FORMAT` | SSN must be 9 digits | REJECT |
| `E003_DEPENDENT_PARENT_INCOME` | Parent income is required for dependent students | REJECT |
| `E004_INCOME_NON_NEGATIVE` | Income values cannot be negative | REJECT |
| `E005_HOUSEHOLD_COLLEGE_COUNT` | Number in college cannot exceed number in household | REJECT |
| `E006_STATE_CODE` | State must be a valid U.S. state or territory code | REJECT |
| `E007_MARRIED_SPOUSE_INFO` | Spouse information is required for married students | REJECT |
| `E008_MARRIED_DEPENDENT_CONSISTENCY` | Married students are considered independent under FAFSA rules | WARNING |
| `E009_STATUS_VALUES` | Dependency and marital status must be recognized values | REJECT |

## Configuration

Rule policy lives under `edits` in `src/main/resources/application.yml`. Every entry is optional; a rule with no entry uses its own defaults.

```yaml
edits:
  rule-set-version: "2026-27.1"
  rules:
    "[E001_STUDENT_MIN_AGE]":
      params:
        min-age: "16"          # change a parameter
    "[E006_STATE_CODE]":
      enabled: false           # disable a rule; it no longer appears in results
    "[E007_MARRIED_SPOUSE_INFO]":
      severity: WARNING        # change a severity
```

- Rule ids must be written in bracket notation (`"[E001_STUDENT_MIN_AGE]"`). Spring Boot strips underscores from plain map keys, so an unbracketed id would not match.
- A configured id that matches no rule fails startup, so a typo cannot be silently ignored.
- Changes take effect on restart. `GET /api/v1/rules` shows what is active.

## Adding a new rule

1. Create a class implementing `EditRule` in `rules/`, annotated `@Component`.
2. Add a test class for it.
3. Optionally add an entry under `edits.rules` to override its severity or parameters.

No registration is needed; Spring discovers the rule automatically.

## Postman

Import `postman/fafsa-edit-processor.postman_collection.json` into Postman (Import → select the file). Start the service, then send requests individually or run the whole collection; each request has tests for its status code and key fields. The collection variable `baseUrl` defaults to `http://localhost:8080`.

## Project structure

```
src/main/java/com/fafsa/editprocessor/
├── api/      controllers, batch and rule-catalog DTOs, error handling
├── config/   Clock bean, rule and batch configuration properties
├── domain/   application records, SSN masking
├── engine/   EditRule contract, rule engine, status aggregation, report types
└── rules/    one class per edit rule (E001–E009)
src/test/resources/samples/   sample request bodies
postman/                      Postman collection
```

## Documentation

- [DECISIONS.md](DECISIONS.md) — design decisions and assumptions
- [docs/PLANNING.md](docs/PLANNING.md) — planned vs. actual implementation by phase
- [docs/PROMPTS.md](docs/PROMPTS.md) — AI prompts used

## Time spent

About 1 hour 15 minutes of implementation in one session, measured as elapsed time between commits. See [docs/PLANNING.md](docs/PLANNING.md) for the per-phase breakdown.
