# AI Prompt Log

Prompts given to Claude Code during implementation, in order. Commit timestamps in git history show when each was run.

## Phase 0 — Documentation skeletons
**Tool:** Claude Code
**Commit:** Add documentation skeletons

<details><summary>Prompt</summary>

**Phase 0 — Documentation skeletons.** Create exactly three files: `DECISIONS.md` at the repository root, `docs/PLANNING.md`, and `docs/PROMPTS.md`. Do not create or modify any other files.

**docs/PLANNING.md**
- Title: "Implementation Plan"
- Intro line: "Tracks planned vs. actual implementation by phase. Design rationale lives in [DECISIONS.md](../DECISIONS.md); AI prompts used are logged in [PROMPTS.md](PROMPTS.md)."
- A "Summary" table with columns: Phase, Goal, Planned, Actual, Status. Rows:
  - 0 | Planning — assumptions and doc skeletons | 15 min
  - 1 | Project Setup — scaffold, gitignore, Copilot conventions, CI | 10 min
  - 2 | Contracts — domain model, engine contracts | 15 min
  - 3 | Vertical Slice — SSN rule + engine + controller + tests | 30 min
  - 4 | Remaining Rules — six required rules + consistency checks | 35 min
  - 5 | Configuration — externalized severity/enabled/params, GET /rules | 15 min
  - 6 | Edge Cases — malformed JSON, SSN masking | 15 min
  - 7 | Production Extras (optional) — batch, metrics, logging | 15 min
  - 8 | Docs & Wrap-up — README, Postman, final review | 20 min
  Leave Actual empty. Status: "✅ Done" for phase 1, "🔄 In progress" for phase 0, "⏳ Planned" for all others.
- Then one section per phase, headed "## Phase N — Name", with these bold fields: Goal, Scope, Done when, Status, Commits, Notes. "Done when" values:
  - 0: Docs exist before any application code is written.
  - 1: `./mvnw verify` passes on the scaffold.
  - 2: Both PDF sample applications deserialize; contract tests pass.
  - 3: POST with the invalid sample returns INVALID with an SSN failure; all tests pass.
  - 4: Invalid sample returns exactly 7 REJECT failures plus 1 WARNING.
  - 5: Disabling a rule in configuration removes it from results.
  - 6: Malformed JSON returns 400 with a clear message; no raw SSN appears in logs or responses.
  - 7: Batch endpoint tested; per-rule metrics visible via Actuator.
  - 8: Fresh clone → build → run → Postman tests pass.
  Fill Goal and Scope from the table. Phase 1 Commits: "Initial Spring Boot scaffold · Add Copilot project conventions". Leave all other Commits and all Notes empty.
- End with an empty "## Summary" section.

**DECISIONS.md**
- Title: "Design Decisions"
- Sections, each containing only "_TBD_" unless specified: Overview, 1. Rule Representation, 2. Rule Priority & Ordering, 3. Error Handling, 4. Rule Conflicts, 5. Severity Levels, 6. Extensibility, 7. Performance, 8. Assumptions, 9. Production Considerations, 10. What I Didn't Do (and Why), 11. What I'd Do Next, 12. AI Usage, 13. Testing Strategy.
- Under "8. Assumptions", a table with columns Area | Assumption | Rationale:
  - State codes | 50 states + DC + U.S. territories (AS, GU, MP, PR, VI); case-insensitive; list is configurable | Territory residents are eligible FAFSA applicants
  - Age | Calculated as of the evaluation date via an injectable Clock (UTC) | Spec gives no reference date; Clock keeps tests deterministic
  - SSN | Accept exactly 9 digits or the 123-45-6789 format; reject anything else | Spec requires 9 digits; dashed format is common user input
  - Income | 0 is valid; null means missing; non-negative check applies to all income fields | Zero income is a legitimate value
  - Spouse info | First name, last name, and SSN required when married | Spec lists spouse info as name and SSN
  - Household | numberInHousehold ≥ 1; numberInCollege ≥ 0 and ≤ numberInHousehold | The applicant is part of the household
  - Status values | dependencyStatus ∈ {dependent, independent}, maritalStatus ∈ {single, married}, case-insensitive; anything else is rejected | Unrecognized values would otherwise silently bypass conditional rules
  - Missing data | Each rule reports missing data it needs as a violation | Keeps every check visible in the per-rule results
  - Married + dependent | Flagged as WARNING, not REJECT | Marriage confers independence under FAFSA rules; keeps the spec's 7 expected rejects unchanged

**docs/PROMPTS.md**
- Title: "AI Prompt Log"
- Intro line: "Prompts given to GitHub Copilot (Claude model) during implementation, in order. Commit timestamps in git history show when each was run."
- Then append this prompt as the first entry, following the documentation upkeep rules.

Keep all three files concise. No content beyond what is described. This prompt completes Phase 0.

Commit message: "Add documentation skeletons"

</details>

## Phase 1 — CI workflow
**Tool:** Claude Code
**Commit:** Add CI workflow

<details><summary>Prompt</summary>

**Phase 1 — CI workflow.** Create `.github/workflows/ci.yml` only (plus documentation upkeep files).

- Name: "CI". Triggers: push and pull_request on any branch.
- One job `build` on `ubuntu-latest`:
  - `actions/checkout@v4`
  - `actions/setup-java@v4` with distribution `temurin`, java-version `21`, cache `maven`
  - Run `./mvnw -B verify`
- No other steps, no deployment, no secrets.

This prompt completes Phase 1.

Commit message: "Add CI workflow"

</details>

## Phase 2a — Domain model
**Tool:** Claude Code
**Commit:** Add FAFSA application domain model with sample data

<details><summary>Prompt</summary>

**Phase 2a — Domain model.** Create the FAFSA application model as Java records in package `com.fafsa.editprocessor.domain`. Apart from documentation upkeep files, do not create anything outside the files listed here.

Records and fields (use exactly these names and types):
- `FafsaApplication(StudentInfo studentInfo, String dependencyStatus, String maritalStatus, SpouseInfo spouseInfo, Household household, Income income, String stateOfResidence)`
- `StudentInfo(String firstName, String lastName, String ssn, String dateOfBirth)`
- `SpouseInfo(String firstName, String lastName, String ssn)`
- `Household(Integer numberInHousehold, Integer numberInCollege)`
- `Income(BigDecimal studentIncome, BigDecimal parentIncome, BigDecimal spouseIncome)`

Design constraints:
- `ssn`, `dateOfBirth`, `stateOfResidence`, `dependencyStatus` and `maritalStatus` must stay `String`, so invalid values like `"invalid"` or `"2015-13-45"` deserialize successfully and are reported by business rules later, not rejected by JSON parsing.
- Use boxed types (`Integer`, `BigDecimal`) so missing values are `null`, distinct from zero.
- On `FafsaApplication`, add `isDependent()` and `isMarried()`, case-insensitive and null-safe (return false for null), e.g. `"dependent".equalsIgnoreCase(dependencyStatus)`.
- No validation annotations and no business logic in these records.

Test resources: create `src/test/resources/samples/valid-application.json`:
```json
{
  "studentInfo": { "firstName": "Jane", "lastName": "Smith", "ssn": "123456789", "dateOfBirth": "2003-05-15" },
  "dependencyStatus": "dependent",
  "maritalStatus": "single",
  "household": { "numberInHousehold": 4, "numberInCollege": 1 },
  "income": { "studentIncome": 5000, "parentIncome": 65000 },
  "stateOfResidence": "CA"
}
```
and `src/test/resources/samples/invalid-application.json`:
```json
{
  "studentInfo": { "firstName": "John", "lastName": "Doe", "ssn": "invalid", "dateOfBirth": "2015-01-01" },
  "dependencyStatus": "dependent",
  "maritalStatus": "married",
  "household": { "numberInHousehold": 2, "numberInCollege": 5 },
  "income": { "studentIncome": -1000 },
  "stateOfResidence": "XX"
}
```

Test: create `FafsaApplicationDeserializationTest` (plain JUnit 5 + AssertJ, no Spring context). Use the Jackson mapper on the classpath — Spring Boot 4 uses Jackson 3 (`tools.jackson.databind`); check which version is present and use that. Assert:
1. Both samples deserialize without error.
2. Invalid sample: `ssn` is `"invalid"`, `stateOfResidence` is `"XX"`, `parentIncome` is `null`, `spouseInfo` is `null`.
3. Invalid sample: `isDependent()` and `isMarried()` are true. Valid sample: `isDependent()` true, `isMarried()` false.

Run `./mvnw verify` and confirm it passes.

Commit message: "Add FAFSA application domain model with sample data"

</details>

## Phase 2b — Engine contracts
**Tool:** Claude Code
**Commit:** Add rule engine contracts

<details><summary>Prompt</summary>

**Phase 2b — Engine contracts.** Create the following types in package `com.fafsa.editprocessor.engine`. Contracts only: no engine implementation, no rules, no Spring components.

1. `enum Severity { REJECT, WARNING, INFO }` — Javadoc: REJECT = must be corrected, application cannot be processed; WARNING = flagged for review, does not block; INFO = informational only.
2. `enum Outcome { PASSED, FAILED, NOT_APPLICABLE, SKIPPED }` — Javadoc: NOT_APPLICABLE = the rule's condition does not apply (e.g., spouse rule for a single applicant); SKIPPED = the rule could not be evaluated (e.g., an unexpected error).
3. `record Violation(String field, String message, String remediation)` — `field` is a JSON path such as `studentInfo.ssn`.
4. `record RuleOutcome(Outcome outcome, List<Violation> violations, String note)` — what a rule returns. Static factories: `passed()`, `notApplicable(String note)`, `skipped(String note)`, `failed(List<Violation> violations)`, `failed(Violation violation)`. Compact constructor makes `violations` immutable and never null (`List.copyOf`, null → empty). `failed` requires at least one violation (`IllegalArgumentException` otherwise).
5. `record RuleParameters(Map<String, String> values)` — per-rule configuration values. Compact constructor: null → empty map, otherwise `Map.copyOf`. Methods:
   - `static RuleParameters empty()`
   - `int getInt(String key, int defaultValue)` — absent → default; present but not an integer → `IllegalStateException` naming the key.
   - `Set<String> getStringSet(String key, Set<String> defaultValue)` — absent → default; otherwise split on commas, trim, drop empty entries, return an immutable set.
6. `record RuleContext(LocalDate evaluationDate, RuleParameters parameters)` — the evaluation date is fixed once per evaluation so every rule sees the same date.
7. `interface EditRule` with:
   - `String id()` (e.g., `"E002_SSN_FORMAT"`)
   - `String description()`
   - `default Severity defaultSeverity()` returning `Severity.REJECT`
   - `RuleOutcome evaluate(FafsaApplication application, RuleContext context)`
   Javadoc: implementations must be stateless and must not throw for invalid input data; they return FAILED or NOT_APPLICABLE instead. `defaultSeverity()` is the rule's recommended severity; configuration may override it.
8. `record RuleResult(String ruleId, String description, Severity severity, Outcome outcome, List<Violation> violations, String note)` — the engine's per-rule output.
9. `enum ApplicationStatus { VALID, VALID_WITH_WARNINGS, INVALID }`
10. `record Summary(int evaluated, int passed, int failed, int notApplicable, int skipped)`
11. `record ValidationReport(ApplicationStatus status, String ruleSetVersion, Instant evaluatedAt, Summary summary, List<RuleResult> results)`

Tests:
- `RuleOutcomeTest`: `failed` with an empty list throws; `violations` is never null and is immutable; `passed()` has no violations.
- `RuleParametersTest`: default returned when key absent; valid int parsed; invalid int throws `IllegalStateException` mentioning the key; string set split/trimmed with empty entries dropped; null map → empty.

Run `./mvnw verify`. This prompt completes Phase 2.

Commit message: "Add rule engine contracts"

</details>

## Phase 3a — SSN format rule
**Tool:** Claude Code
**Commit:** Add SSN format rule with tests

<details><summary>Prompt</summary>

**Phase 3a — SSN format rule.** Create `SsnFormatRule` in `com.fafsa.editprocessor.rules` implementing `EditRule`, annotated `@Component`, plus its test class. Apart from documentation upkeep files, do not create or modify anything else.

- `id()` = `"E002_SSN_FORMAT"`, `description()` = `"SSN must be 9 digits"`, default severity REJECT.
- Valid format regex: `^(\d{9}|\d{3}-\d{2}-\d{4})$`, precompiled as `private static final Pattern`.
- Student SSN: if `studentInfo` is null or `ssn` is null/blank → violation on `studentInfo.ssn`: "Student SSN is required". If present but not matching → violation on `studentInfo.ssn`: "Student SSN must be 9 digits (e.g., 123456789 or 123-45-6789)".
- Spouse SSN: only if `spouseInfo` is non-null and its `ssn` is non-null/non-blank, apply the same format check with field `spouseInfo.ssn`. A missing spouse SSN is NOT this rule's concern (E007 owns that).
- Collect all violations; `RuleOutcome.failed(violations)` if any, else `RuleOutcome.passed()`.
- Never include the SSN value in any message. Each violation gets a short remediation, e.g., "Enter the 9-digit Social Security Number".

Test `SsnFormatRuleTest` (plain JUnit 5 + AssertJ, no Spring). Build applications with a small private helper. Use `@ParameterizedTest` for:
- Valid: `123456789`, `123-45-6789`
- Invalid: `12345678`, `1234567890`, `12345-6789`, `123 45 6789`, `abcdefghi`, `invalid`, `123-45-678a`
- Also: null SSN, blank SSN, null `studentInfo` (→ required); valid student + invalid spouse (one violation on `spouseInfo.ssn`); both invalid (two violations); spouse with null SSN (passes); no violation message contains the input SSN.

Run `./mvnw verify`.

Commit message: "Add SSN format rule with tests"

</details>

## Phase 3b — Rule engine
**Tool:** Claude Code
**Commit:** Add rule engine with status aggregation

<details><summary>Prompt</summary>

**Phase 3b — Rule engine.** Create the engine in `com.fafsa.editprocessor.engine` plus a Clock bean. Do not create the controller yet.

1. Update `ApplicationStatus` to `VALID, VALID_WITH_WARNINGS, REVIEW_REQUIRED, INVALID` with Javadoc. REVIEW_REQUIRED = a REJECT-severity rule could not be evaluated, so the application cannot be certified valid.
2. `config/ClockConfig`: `@Configuration` exposing `@Bean Clock clock()` returning `Clock.systemUTC()`.
3. `Summary`: add `static Summary from(List<RuleResult> results)` counting each outcome.
4. `StatusAggregator`: final class, private constructor, one static method `ApplicationStatus aggregate(List<RuleResult> results)`. Precedence:
   - any FAILED with REJECT → INVALID
   - else any SKIPPED with REJECT → REVIEW_REQUIRED
   - else any FAILED with WARNING → VALID_WITH_WARNINGS
   - else VALID
   - INFO failures never affect status.
5. `RuleEngine`, a `@Service`:
   - Constructor takes `List<EditRule> rules` and `Clock clock`. Store rules as an immutable list sorted by `id()`. Duplicate ids → `IllegalStateException` at construction (fail fast at startup).
   - `ValidationReport evaluate(FafsaApplication application)`: `Objects.requireNonNull`. Compute `Instant evaluatedAt = clock.instant()` and `LocalDate evaluationDate = LocalDate.ofInstant(evaluatedAt, clock.getZone())` once per evaluation.
   - For each rule: build `new RuleContext(evaluationDate, RuleParameters.empty())` and call `evaluate`. Catch `RuntimeException` → `RuleOutcome.skipped("Rule could not be evaluated")` and log at ERROR with the rule id and exception, never application data. One failing rule must not stop the others.
   - Map each outcome to a `RuleResult` using `rule.defaultSeverity()`.
   - `ruleSetVersion` is a private constant `"unversioned"` (temporary placeholder until Phase 5).
   - Return `ValidationReport(StatusAggregator.aggregate(results), ruleSetVersion, evaluatedAt, Summary.from(results), results)`.
   - SLF4J: one DEBUG line per evaluation with status and counts only.
6. Tests:
   - `StatusAggregatorTest`: one test per precedence branch, including "INFO failure → VALID" and "REJECT failure beats WARNING failure".
   - `RuleEngineTest`: plain JUnit, small inline stub `EditRule` implementations (not real rules), `Clock.fixed(...)`. Cover: results sorted by id regardless of injection order; a rule that throws → SKIPPED and other rules still run; duplicate ids → IllegalStateException; `evaluatedAt` equals the fixed instant; every rule receives the same evaluation date; a stub with `defaultSeverity()` WARNING produces a WARNING result; summary counts correct.

Run `./mvnw verify`.

Commit message: "Add rule engine with status aggregation"

</details>

## Phase 3c — Validation endpoint
**Tool:** Claude Code
**Commit:** Add validation endpoint with API tests

<details><summary>Prompt</summary>

**Phase 3c — Validation endpoint.** Create `ValidationController` in `com.fafsa.editprocessor.api`.

- `@RestController`, `@RequestMapping("/api/v1/applications")`
- `POST /validate`, consumes and produces JSON, `@RequestBody FafsaApplication`, returns `ValidationReport` with HTTP 200 even when status is INVALID — a rule failure is a successful evaluation, not a client error.
- Constructor-inject `RuleEngine`. No logic beyond delegating.

Build: Maven Surefire does not run `*IT` classes. Register `maven-failsafe-plugin` in the `<build><plugins>` section of `pom.xml` (no version; Spring Boot's parent manages it and its executions) so `*IT` component tests run during `./mvnw verify`. Confirm in the build output that Failsafe ran `ValidationControllerIT`.

Test `ValidationControllerIT`: `@SpringBootTest` with MockMvc (`@AutoConfigureMockMvc`). Spring Boot 4 split test support into modules — if the annotation can't be resolved, add the needed test starter (e.g., `spring-boot-starter-webmvc-test`) with test scope and state exactly what you added in the PLANNING notes. Load request bodies from `src/test/resources/samples/`.
- Valid sample → 200, `status` = `VALID`, result for `E002_SSN_FORMAT` is `PASSED`
- Invalid sample → 200, `status` = `INVALID`, `E002_SSN_FORMAT` FAILED with a violation on `studentInfo.ssn`
- Valid sample → response body does not contain `"123456789"`
- Empty body → 400

Run `./mvnw verify`. This prompt completes Phase 3.

Commit message: "Add validation endpoint with API tests"

**Decisions to record**
- **1. Rule Representation:** Each rule is a Java class implementing `EditRule`, discovered automatically as a Spring bean. Each rule declares a default severity; severity, enabled flag, and parameters will be overridable from configuration (Phase 5). *Why:* rules include conditional and cross-field logic that is clearer, type-safe, and unit-testable in code; a config DSL or rules engine is overkill for this scope. *Trade-off:* new rule logic requires a deployment; severity and parameter changes will not.
- **2. Rule Priority & Ordering:** Rules are independent and do not depend on each other's results, so order does not affect outcomes. Results are sorted by rule id for deterministic output. Duplicate rule ids fail application startup. *Trade-off:* rule dependencies are not modeled; each rule handles its own prerequisites (e.g., the age rule reports an unparseable date itself).
- **3. Error Handling:** All rules run and all violations are collected, so applicants can fix everything in one pass. HTTP 200 for any completed evaluation, including INVALID; HTTP 400 only for unreadable requests. Each rule runs in isolation: an unexpected exception marks that rule SKIPPED and the rest continue. Rules never throw for bad input data.
- **5. Severity Levels:** REJECT (must fix), WARNING (flag, non-blocking), INFO (informational). Overall status precedence: INVALID (any REJECT failure) > REVIEW_REQUIRED (a REJECT rule could not be evaluated) > VALID_WITH_WARNINGS > VALID. *Why REVIEW_REQUIRED:* reporting VALID could approve a bad application; reporting INVALID would blame the applicant for a system error.

</details>

## Phase 4a — Income and state code rules
**Tool:** Claude Code
**Commit:** Add income and state code rules

<details><summary>Prompt</summary>

**Phase 4a — Income and state code rules.** In `com.fafsa.editprocessor.rules`, create two `@Component` rules and their test classes. Follow the conventions used by `SsnFormatRule`.

**`IncomeNonNegativeRule`** — id `E004_INCOME_NON_NEGATIVE`, description "Income values cannot be negative".
- If `income` is null → `notApplicable("No income reported")`.
- Check each non-null field: `studentIncome`, `parentIncome`, `spouseIncome`. Each negative value → violation on `income.<fieldName>`, message e.g. "Student income cannot be negative", remediation "Enter 0 or a positive amount".
- Null fields are not this rule's concern. Zero is valid.

**`StateCodeRule`** — id `E006_STATE_CODE`, description "State must be a valid U.S. state or territory code".
- Parameter `valid-codes` read via `context.parameters().getStringSet("valid-codes", DEFAULT_CODES)`. `DEFAULT_CODES` is a `private static final Set<String>` with the 50 states + DC + AS, GU, MP, PR, VI.
- Null/blank → violation on `stateOfResidence`: "State of legal residence is required".
- Comparison is case-insensitive and ignores surrounding whitespace (normalize with `trim().toUpperCase(Locale.ROOT)`).
- Not in the set → violation: "State of legal residence must be a valid two-letter U.S. state or territory code", remediation "Use a code such as CA, NY, or PR".

Tests (plain JUnit, `@ParameterizedTest` where useful):
- Income: all positive → PASSED; zero → PASSED; each field negative individually → one violation on the right field; student and parent both negative → two violations; income null → NOT_APPLICABLE; all fields null → PASSED.
- State: `CA`, `ca`, ` ny `, `DC`, `PR` → PASSED; `XX`, `C`, `CAL`, `12` → FAILED; null/blank → required; custom parameter `valid-codes=CA,NY` makes `TX` fail and `NY` pass.

Run `./mvnw verify`.

Commit message: "Add income and state code rules"

</details>

## Phase 4b — Student age and household rules
**Tool:** Claude Code
**Commit:** Add student age and household rules

<details><summary>Prompt</summary>

**Phase 4b — Student age and household rules.** In `com.fafsa.editprocessor.rules`, create two `@Component` rules and their test classes.

**`StudentAgeRule`** — id `E001_STUDENT_MIN_AGE`, description "Student must be at least the minimum age".
- Parameter `min-age` via `context.parameters().getInt("min-age", DEFAULT_MIN_AGE)` where `DEFAULT_MIN_AGE = 14`.
- `studentInfo` null or `dateOfBirth` null/blank → violation on `studentInfo.dateOfBirth`: "Date of birth is required".
- Parse with `LocalDate.parse` (ISO `yyyy-MM-dd`). Catch `DateTimeParseException` → violation "Date of birth must be a valid date in YYYY-MM-DD format". This is input validation, not an error.
- Date of birth after `context.evaluationDate()` → violation "Date of birth cannot be in the future".
- Age = `Period.between(dob, context.evaluationDate()).getYears()`. Age < min-age → violation "Student must be at least {min-age} years old", remediation "Verify the date of birth".
- Never include the submitted date of birth in messages.

**`HouseholdRule`** — id `E005_HOUSEHOLD_COLLEGE_COUNT`, description "Number in college cannot exceed number in household".
- `household` null, or `numberInHousehold` null → violation on `household.numberInHousehold`: "Number in household is required". `numberInCollege` null → violation on `household.numberInCollege`: "Number in college is required". Report both if both missing.
- `numberInHousehold < 1` → violation "Number in household must be at least 1". `numberInCollege < 0` → violation "Number in college cannot be negative".
- If both values are present and individually valid and `numberInCollege > numberInHousehold` → violation on `household.numberInCollege`: "Number in college ({n}) cannot exceed number in household ({m})", remediation "Check both household counts".

Tests (fixed evaluation date `2026-11-30` in RuleContext):
- Age: born exactly 14 years ago today → PASSED; one day short of 14 → FAILED; born 2003-05-15 → PASSED; born 2015-01-01 → FAILED; future date → FAILED (future message); `2015-13-45`, `not-a-date`, `01/15/2003` → FAILED (format message); null/blank DOB and null studentInfo → required; leap-day birthday `2012-02-29` evaluated on `2026-02-28` → FAILED and on `2026-03-01` → PASSED; parameter `min-age=18` makes a 16-year-old fail.
- Household: 4/1 → PASSED; 2/2 → PASSED; 2/5 → FAILED; 1/0 → PASSED; household 0 → FAILED; college −1 → FAILED; null household → required; each count null individually → required.

Run `./mvnw verify`.

Commit message: "Add student age and household rules"

</details>

## Phase 4c — Conditional rules
**Tool:** Claude Code
**Commit:** Add dependent parent income and spouse info rules

<details><summary>Prompt</summary>

**Phase 4c — Conditional rules.** In `com.fafsa.editprocessor.rules`, create two `@Component` rules and their test classes.

**`DependentParentIncomeRule`** — id `E003_DEPENDENT_PARENT_INCOME`, description "Parent income is required for dependent students".
- `!application.isDependent()` → `notApplicable("Applies only to dependent students")`.
- Dependent and (`income` null or `parentIncome` null) → violation on `income.parentIncome`: "Parent income is required for dependent students", remediation "Enter parent income; enter 0 if parents had no income".
- Otherwise PASSED. (Negative values are E004's concern.)

**`MarriedSpouseInfoRule`** — id `E007_MARRIED_SPOUSE_INFO`, description "Spouse information is required for married students".
- `!application.isMarried()` → `notApplicable("Applies only to married students")`.
- Married and `spouseInfo` null → one violation on `spouseInfo`: "Spouse information is required for married students", remediation "Provide spouse first name, last name, and SSN".
- Married and `spouseInfo` present → one violation per null/blank field: `spouseInfo.firstName`, `spouseInfo.lastName`, `spouseInfo.ssn` (e.g., "Spouse SSN is required"). SSN format is E002's concern.

Tests:
- Parent income: dependent + parent income → PASSED; dependent + parent income 0 → PASSED; dependent + null parentIncome → FAILED; dependent + null income → FAILED; independent → NOT_APPLICABLE; `"Dependent"` (capitalized) treated as dependent; null dependencyStatus → NOT_APPLICABLE.
- Spouse: single → NOT_APPLICABLE; married + complete spouse → PASSED; married + null spouseInfo → one violation; married + missing last name only → one violation on `spouseInfo.lastName`; married + all three blank → three violations; `"MARRIED"` treated as married.

Run `./mvnw verify`.

Commit message: "Add dependent parent income and spouse info rules"

</details>

## Phase 4d — Consistency rules and full sample coverage
**Tool:** Claude Code
**Commit:** Add consistency rules and full sample coverage

<details><summary>Prompt</summary>

**Phase 4d — Consistency rules and full sample coverage.** In `com.fafsa.editprocessor.rules`, create two `@Component` rules and their tests, add one sample file, and update `ValidationControllerIT`.

**`StatusValuesRule`** — id `E009_STATUS_VALUES`, description "Dependency and marital status must be recognized values". Default severity REJECT.
- `dependencyStatus` null/blank → violation on `dependencyStatus`: "Dependency status is required"; otherwise must be `dependent` or `independent` (case-insensitive) → else violation "Dependency status must be 'dependent' or 'independent'".
- `maritalStatus` null/blank → "Marital status is required"; otherwise must be `single` or `married` (case-insensitive) → else "Marital status must be 'single' or 'married'".
- Never echo the submitted value. Report both if both invalid.

**`MarriedDependentConsistencyRule`** — id `E008_MARRIED_DEPENDENT_CONSISTENCY`, description "Married students are considered independent under FAFSA rules". Override `defaultSeverity()` to return `Severity.WARNING`.
- If not (`isMarried()` and `isDependent()`) → `notApplicable("Applies only to married students marked dependent")`.
- Otherwise → violation on `dependencyStatus`: "Student is married but marked dependent; married students are considered independent for federal student aid", remediation "Confirm marital status, or change dependency status to independent".

Sample: create `src/test/resources/samples/married-dependent-application.json` — a fully valid application (SSN `987654321`, DOB `2004-08-20`, state `OH`, household 3/1, student income 12000, parent income 54000) with `"maritalStatus": "married"`, `"dependencyStatus": "dependent"`, and complete `spouseInfo` (first/last name, SSN `111223333`).

Unit tests for both rules (valid values, case variants, invalid values, null/blank, not-applicable paths, WARNING default severity).

Update `ValidationControllerIT` to assert the full rule set:
- Valid sample → `VALID`; 9 results; `E007` and `E008` are `NOT_APPLICABLE`; all others `PASSED`.
- Invalid sample → `INVALID`; exactly these REJECT failures: `E001`, `E002`, `E003`, `E004`, `E005`, `E006`, `E007` (7 total); `E008` FAILED with severity `WARNING`; `E009` PASSED.
- Married-dependent sample → `VALID_WITH_WARNINGS`; only `E008` failed.
Use rule-id prefixes or full ids consistently.

Run `./mvnw verify`. This prompt completes Phase 4.

Commit message: "Add consistency rules and full sample coverage"

**Decisions to record**
- **4. Rule Conflicts:** Rules never conflict at execution time because each reports only its own finding; contradictions in the data are modeled as explicit cross-field rules. Example: the spec's invalid sample is both married and dependent, but under FAFSA rules marriage confers independence. E008 flags this as a WARNING, not a REJECT, so the spec's 7 expected rejects are unchanged while the inconsistency is still surfaced. Separately, E009 rejects unrecognized status values, which would otherwise make conditional rules (E003, E007) silently not apply.
- **6. Extensibility:** Adding a rule means one class implementing `EditRule` plus one test class; Spring discovers it automatically, with no registration step. Phase 4 added seven rules this way without changing the engine. Rules own their prerequisites (missing or unparseable data) so they stay independent.

</details>

## Phase 5 — Externalized rule configuration
**Tool:** Claude Code
**Commit:** Externalize rule configuration and add rules endpoint

<details><summary>Prompt</summary>

**Phase 5 — Externalized rule configuration.** Make severity, enabled flag, parameters, and rule-set version configurable, and expose the active rule set.

1. `config/EditRulesProperties`: `@ConfigurationProperties(prefix = "edits")` record `EditRulesProperties(@DefaultValue("unversioned") String ruleSetVersion, Map<String, RuleSettings> rules)` with nested record `RuleSettings(Boolean enabled, Severity severity, Map<String, String> params)`. Null `rules` → empty map. Register it (e.g., `@ConfigurationPropertiesScan` on the application class).

2. `engine/ConfiguredRule`: record `(EditRule rule, boolean enabled, Severity severity, RuleParameters parameters)`.

3. Update `RuleEngine`:
   - Constructor takes `List<EditRule> rules`, `Clock clock`, `EditRulesProperties properties`.
   - At construction, build an immutable list of `ConfiguredRule` sorted by id: `enabled` = settings value or true; `severity` = settings value or `rule.defaultSeverity()`; `parameters` = settings params or empty.
   - Fail fast with `IllegalStateException` if configuration contains a rule id that matches no rule (catches typos), listing the unknown ids. Keep the duplicate-id check.
   - `evaluate` skips disabled rules entirely (they do not appear in results), passes each rule its configured `RuleParameters`, and uses the configured severity and `ruleSetVersion`. Remove the `"unversioned"` placeholder constant.
   - Add `String ruleSetVersion()` and `List<ConfiguredRule> configuredRules()` accessors.

4. Replace `src/main/resources/application.properties` with `application.yml` (keep any existing properties). Spring Boot strips underscores from map keys unless bracketed, so rule ids MUST use bracket notation:
```yaml
edits:
  rule-set-version: "2026-27.1"
  rules:
    "[E001_STUDENT_MIN_AGE]":
      severity: REJECT
      params:
        min-age: "14"
    "[E002_SSN_FORMAT]":
      severity: REJECT
    "[E003_DEPENDENT_PARENT_INCOME]":
      severity: REJECT
    "[E004_INCOME_NON_NEGATIVE]":
      severity: REJECT
    "[E005_HOUSEHOLD_COLLEGE_COUNT]":
      severity: REJECT
    "[E006_STATE_CODE]":
      severity: REJECT
      params:
        valid-codes: "AL,AK,AZ,AR,CA,CO,CT,DE,FL,GA,HI,ID,IL,IN,IA,KS,KY,LA,ME,MD,MA,MI,MN,MS,MO,MT,NE,NV,NH,NJ,NM,NY,NC,ND,OH,OK,OR,PA,RI,SC,SD,TN,TX,UT,VT,VA,WA,WV,WI,WY,DC,AS,GU,MP,PR,VI"
    "[E007_MARRIED_SPOUSE_INFO]":
      severity: REJECT
    "[E008_MARRIED_DEPENDENT_CONSISTENCY]":
      severity: WARNING
    "[E009_STATUS_VALUES]":
      severity: REJECT
```

5. `api/RulesController`: `GET /api/v1/rules` returns `RuleCatalog(String ruleSetVersion, List<RuleDescriptor> rules)` where `RuleDescriptor(String id, String description, Severity severity, boolean enabled, Map<String, String> parameters)` — include disabled rules with `enabled=false`.

6. Tests:
   - Update `RuleEngineTest` for the new constructor. Add: disabled rule absent from results; severity override applied (REJECT stub configured as WARNING); parameters reach the rule; unknown rule id in config → IllegalStateException naming it; `ruleSetVersion` comes from config.
   - `RulesControllerIT`: GET /api/v1/rules → 200, version `2026-27.1`, 9 rules, E008 severity WARNING.
   - `DisabledRuleIT`: `@SpringBootTest(properties = "edits.rules[E006_STATE_CODE].enabled=false")` → posting the invalid sample produces no E006 result.
   - Existing `ValidationControllerIT` still passes.

Run `./mvnw verify`. This prompt completes Phase 5.

Commit message: "Externalize rule configuration and add rules endpoint"

**Decisions to record**
- **1. Rule Representation (update):** Rule logic stays in code; operational policy lives in `application.yml`, bound to `EditRulesProperties`: rule-set version, per-rule enabled flag, severity override, and parameters (e.g., minimum age, valid state codes). Each rule supplies a default severity and default parameters, so configuration is optional. Unknown rule ids in configuration fail startup, so a typo can't silently do nothing. The resolved rule set is built once at startup and is immutable, so every request is evaluated against the same rules. *Trade-off:* configuration changes require a restart; there is no hot reload.
- **6. Extensibility (update):** Changing a threshold, a severity, or disabling a rule is a configuration-only change. `GET /api/v1/rules` shows exactly which rules, severities, and parameters are active, and the version, which makes rule changes during the year auditable.
- **10. What I Didn't Do (and Why):** No hot reload of rules — a restart is simple and safe at this scope. In production I'd load versioned rule sets from a config service or database and swap them atomically (AtomicReference) so in-flight requests always finish on one consistent rule set.

</details>

## Phase 6 — Error handling and SSN masking
**Tool:** Claude Code
**Commit:** Add error handling and SSN masking

<details><summary>Prompt</summary>

**Phase 6 — Error handling and SSN masking.**

1. `domain/SsnMasker`: final utility class, `static String mask(String ssn)`. null → null; strip non-digits; fewer than 4 digits → `"***-**-****"`; otherwise `"***-**-" + last 4 digits`.

2. Override `toString()` in `StudentInfo` and `SpouseInfo` so the SSN is masked via `SsnMasker` (record-generated `toString()` would print the raw SSN if an object is ever logged). Also omit `dateOfBirth` from `StudentInfo.toString()`.

3. `api/GlobalExceptionHandler` (`@RestControllerAdvice`) returning RFC 9457 `ProblemDetail`:
   - `HttpMessageNotReadableException` → 400, title "Malformed request", detail "Request body is missing, is not valid JSON, or contains a value of the wrong type." Never include the parser's message or any part of the request body (it may contain an SSN).
   - Any other unexpected `Exception` → 500, title "Internal error", detail "An unexpected error occurred." Log the exception at ERROR; do not expose internals.
   - Let Spring's defaults handle 405/415.

4. Tests:
   - `SsnMaskerTest`: `123456789` → `***-**-6789`; `123-45-6789` → `***-**-6789`; `invalid` → `***-**-****`; `12` → `***-**-****`; null → null.
   - `DomainToStringTest`: `StudentInfo`/`SpouseInfo` `toString()` never contain the raw SSN; `StudentInfo` omits the date of birth.
   - `ErrorHandlingIT` (MockMvc): invalid JSON `{"studentInfo":` → 400 with `application/problem+json` and title "Malformed request"; `"numberInHousehold": "two"` → 400; empty body → 400; a malformed body containing `"ssn":"123456789"` → response does not contain `123456789`; `Content-Type: text/plain` → 415.

Run `./mvnw verify`. This prompt completes Phase 6.

Commit message: "Add error handling and SSN masking"

**Decisions to record**
- **3. Error Handling (append):** Malformed requests (invalid JSON, wrong types such as a string for a number, empty body) return 400 as RFC 9457 ProblemDetail with a generic message. Parser messages are never echoed because they can contain submitted data. Unexpected errors return a generic 500 and are logged server-side. The split is: structural problems → 400; business rule problems → 200 with per-rule results.
- **9. Production Considerations:** SSNs are PII and never appear in responses, violation messages, or logs. Violation messages never echo submitted values. The domain records override `toString()` to mask SSNs, because the record-generated `toString()` would print them if an object were ever logged.

</details>

## Phase 7a — Batch validation endpoint
**Tool:** Claude Code
**Commit:** Add batch validation endpoint

<details><summary>Prompt</summary>

**Phase 7a — Batch validation endpoint.**

1. Add to `edits` config: `batch.max-size: 500`. Bind it via a new record `config/BatchProperties` with `@ConfigurationProperties(prefix = "edits.batch")` and `@DefaultValue("500") int maxSize`.
2. In `ValidationController`, add `POST /api/v1/applications/validate/batch` accepting `List<FafsaApplication>` and returning `BatchValidationReport(int count, Map<ApplicationStatus, Long> statusCounts, List<BatchItemResult> results)` with `BatchItemResult(int index, ValidationReport report)`. Put the new records in `api`.
3. Rules:
   - Empty list → 400 ProblemDetail "Batch must contain at least one application".
   - More than `maxSize` → 400 ProblemDetail "Batch exceeds maximum size of {maxSize}".
   - Any null element → 400 ProblemDetail "Batch contains a null application at index {i}".
   - Use a small custom exception (e.g., `InvalidBatchException`) handled in `GlobalExceptionHandler`.
   - Evaluate items sequentially, in order, preserving the index.
4. `BatchValidationIT`: batch of [valid, invalid, married-dependent] → 200, count 3, statuses in order VALID / INVALID / VALID_WITH_WARNINGS, correct statusCounts; empty → 400; over the limit (override `edits.batch.max-size=2` in the test) → 400; null element → 400.

Run `./mvnw verify`.

Commit message: "Add batch validation endpoint"

**Decisions to record**
- **7. Performance:** Each rule is a small, stateless, in-memory check (O(1) per rule), so one application takes microseconds and the engine is thread-safe with no shared mutable state. The rule set is resolved once at startup. Batch items are evaluated sequentially on purpose: the work is CPU-bound and tiny, so parallel streams on the shared ForkJoin pool would add contention without real gain; throughput comes from the server handling concurrent requests. The batch size is capped by configuration to protect memory and latency. *At larger scale:* the service is stateless and scales horizontally behind a load balancer; very large files would move to asynchronous processing (queue + workers) rather than synchronous HTTP.

</details>

## Phase 7b — Evaluation metrics and logging
**Tool:** Claude Code
**Commit:** Add evaluation metrics and logging

<details><summary>Prompt</summary>

**Phase 7b — Evaluation metrics and logging.**

1. `RuleEngine` takes an additional constructor argument `MeterRegistry`. After each evaluation record:
   - Counter `fafsa.edits.rule.outcomes` with tags `rule` (rule id) and `outcome` — one increment per rule result.
   - Counter `fafsa.edits.applications` with tag `status`.
   - Timer `fafsa.edits.evaluation` around the whole evaluation.
   Change the per-evaluation log line to INFO: status, counts, ruleSetVersion, and duration in ms — never application data.
2. `application.yml`: expose Actuator endpoints `health,info,metrics` (`management.endpoints.web.exposure.include`).
3. Create `src/main/resources/application-prod.yml` enabling structured JSON logs: `logging.structured.format.console: ecs`. The default profile keeps human-readable logs.
4. Tests: update `RuleEngineTest` to pass a `SimpleMeterRegistry`; assert that evaluating with one passing and one failing stub increments the outcome counter with the correct tags, increments the application counter for the status, and records one timer sample. `MetricsIT`: after posting the invalid sample, `GET /actuator/metrics/fafsa.edits.rule.outcomes` → 200.

Run `./mvnw verify`. This prompt completes Phase 7.

Commit message: "Add evaluation metrics and logging"

**Decisions to record**
- **9. Production Considerations (append):** Micrometer metrics per rule outcome and per application status, plus an evaluation timer, exposed via Actuator. A rule that suddenly fails much more often (e.g., the state code rule after a list change) is visible immediately. One INFO log line per evaluation with status, counts, version, and duration, and no PII. A `prod` profile switches to structured JSON (ECS) logs for log aggregation; local development keeps readable logs.

</details>

## Phase 7c — Coverage report
**Tool:** Claude Code
**Commit:** Add JaCoCo coverage report

<details><summary>Prompt</summary>

**Phase 7c — Coverage report.** Add `jacoco-maven-plugin` (latest 0.8.x, 0.8.13 or newer for current JDKs) to `pom.xml` build plugins. This is a build plugin, not a runtime dependency.

- `prepare-agent` so both Surefire (unit) and Failsafe (`*IT`) runs are instrumented.
- `report` bound to the `verify` phase, running after Failsafe, so the HTML report at `target/site/jacoco/index.html` includes unit and component test coverage.
- Do not add a coverage threshold that fails the build.
- Do not change any source or test code.

Run `./mvnw verify`, open the report, and state the overall line coverage and the coverage of the `rules` and `engine` packages in the PLANNING notes.

Commit message: "Add JaCoCo coverage report"

</details>

## Phase 8a — README and Postman collection
**Tool:** Claude Code
**Commit:** Add README and Postman collection

<details><summary>Prompt</summary>

**Phase 8a — README and Postman collection.**

1. Create `README.md` at the root with these sections:
   - Title and a one-paragraph description.
   - **Prerequisites:** Java 21 (Maven is provided by the wrapper).
   - **Build, Run, Test:** `./mvnw clean verify`, `./mvnw spring-boot:run` (port 8080), and how to run with the `prod` profile.
   - **API:** table of endpoints (POST validate, POST validate/batch, GET /api/v1/rules, GET /actuator/health).
   - **Example:** a `curl` POST using `-d @src/test/resources/samples/invalid-application.json` and a trimmed example response showing `status`, `ruleSetVersion`, `summary`, and one failed result with its violation.
   - **Status codes:** 200 = evaluated (even if INVALID); 400 = malformed request or invalid batch; 415 = wrong content type.
   - **Application statuses:** VALID, VALID_WITH_WARNINGS, REVIEW_REQUIRED, INVALID, one line each.
   - **Rules:** table of E001–E009 with description and default severity.
   - **Configuration:** how to change severity, disable a rule, change a parameter in `application.yml`, with the bracket-notation note.
   - **Adding a new rule:** 1) create a class implementing `EditRule` in `rules/` annotated `@Component`, 2) add a test class, 3) optionally add a config entry. No registration needed.
   - **Postman:** how to import the collection.
   - **Project structure:** short package tree.
   - **Documentation:** links to DECISIONS.md, docs/PLANNING.md, docs/PROMPTS.md.
   - **Time spent:** placeholder line "_To be completed_".
2. Create `postman/fafsa-edit-processor.postman_collection.json` (Postman v2.1 format) with collection variable `baseUrl` = `http://localhost:8080` and these requests, each with a `pm.test` script asserting status code and key fields:
   - Valid application → 200, status VALID
   - Invalid application → 200, status INVALID, 7 REJECT failures
   - Married + dependent → 200, status VALID_WITH_WARNINGS
   - Malformed JSON → 400
   - Wrong type (`"numberInHousehold": "two"`) → 400
   - Batch of three → 200, count 3
   - GET rules → 200, 9 rules
   - Health → 200, status UP
   Use the same JSON bodies as the files in `src/test/resources/samples/`.

Run `./mvnw verify`.

Commit message: "Add README and Postman collection"

</details>

## Phase 8b — Final documentation pass
**Tool:** Claude Code
**Commit:** Finalize design decisions and planning summary

<details><summary>Prompt</summary>

**Phase 8b — Final documentation pass.** Modify only `DECISIONS.md`, `docs/PLANNING.md`, and `README.md` as described.

- In `docs/PLANNING.md`, set Actual times: Phase 0 [__] · 1 [__] · 2 [__] · 3 [__] · 4 [__] · 5 [__] · 6 [__] · 7 [__] · 8 [__]. Fill the Summary section: total planned vs. actual, the biggest deviation, and what I'd change next time — use: [your 2–3 lines].
- In `README.md`, replace the Time spent placeholder with: "[e.g., ~X hours of implementation across N sessions, plus ~Y min of upfront design. See docs/PLANNING.md for the per-phase breakdown.]"

This prompt completes Phase 8.

Commit message: "Finalize design decisions and planning summary"

**Decisions to record**
- **Overview:** A Spring Boot service that evaluates FAFSA applications against independent, stateless edit rules. Rule logic is in code (one class per rule, discovered automatically); operational policy (severity, enabled flag, parameters, version) is in configuration. All rules run on every application, results are reported per rule with field-level violations and remediation, and an overall status is derived from severities.
- **10. What I Didn't Do (and Why) (append):** No persistence — the service is a stateless evaluator and nothing in the requirements calls for storing applications or results. No authentication or authorization — out of scope for the exercise, but required in production given the PII. No rules DSL or external rules engine — unnecessary for nine rules and harder to test and debug. No rule-to-rule dependencies — each rule handles its own prerequisites.
- **11. What I'd Do Next:** Versioned rule sets per award year, selected by application date. Hot-reloadable configuration with an atomic swap. Startup validation of rule parameters (an invalid `min-age` currently surfaces at evaluation time as SKIPPED / REVIEW_REQUIRED). Asynchronous bulk processing for large files. Authentication, audit logging of evaluations, and an OpenAPI specification.
- **12. AI Usage:** Design and prompt planning were done in a conversation with Claude; implementation was done with GitHub Copilot (Claude model) in IntelliJ, guided by project conventions in `.github/copilot-instructions.md`. Every prompt is logged verbatim in `docs/PROMPTS.md`. All generated code was reviewed before each commit, and every design decision in this document was made and verified by me.
- **13. Testing Strategy:** Four layers. (1) **Unit tests** for each rule, with parameterized pass, fail, boundary, null/missing, and not-applicable cases. These are most of the tests; they are fast and need no Spring context. (2) **Engine tests** with stub rules and a fixed Clock, testing ordering, exception isolation, severity, status aggregation, and configuration handling separately from real rule logic. (3) **Component tests** (`*IT`, run by Failsafe during `verify`): the full Spring context through the HTTP layer via MockMvc, with real rules and real configuration. The spec's sample applications are the golden cases (the invalid sample must produce exactly 7 REJECT failures + 1 WARNING), plus malformed requests, disabled-rule configuration, batch limits, and checks that no SSN appears in responses. (4) A **Postman collection** of black-box checks against the running service. *Trade-off:* component tests use MockMvc instead of a real HTTP port; it's faster and sufficient because the service has no external dependencies. A real-port smoke test would be the next addition.

</details>
