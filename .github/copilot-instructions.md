# Copilot Instructions — FAFSA Edit Rule Processor

## Project
Spring Boot 4 REST service that applies FAFSA validation rules ("edits")
to application data and returns per-rule results.

## Tech conventions
- Java 21. Use records for DTOs and value objects. No Lombok.
- Constructor injection only; no field injection.
- Maven. Do not add dependencies unless explicitly asked.
- Packages: api, domain, engine, rules, config.

## Rule engine conventions
- Each edit rule is its own @Component implementing EditRule, in the rules package.
- Rules are stateless and never throw for bad input data. They return a
  RuleOutcome with outcome PASSED, FAILED, NOT_APPLICABLE, or SKIPPED.
- Rules declare a default severity via defaultSeverity(); configuration may
  override severity, the enabled flag, and parameters.
- Rule parameters are read from RuleContext.parameters(), always with a
  constant default defined in the rule.
- Time-dependent logic uses RuleContext.evaluationDate() or the injected
  java.time.Clock; never call LocalDate.now() without a Clock.
- Request models keep rule-checked fields lenient (String / boxed types) so
  business rules, not JSON parsing, report bad values.

## Security
- Never log or return a raw SSN. Mask to last 4 digits (***-**-1234).
- Violation messages never echo submitted SSN or date-of-birth values.

## Testing
- JUnit 5 + AssertJ. One test class per rule.
- Prefer @ParameterizedTest for boundary cases.
- Cover: pass, fail, boundary, null/missing, not-applicable.
- Every change must keep `./mvnw verify` green.

## Working style
- Make the smallest change that satisfies the request.
- Do not modify files outside the stated scope.
- Do not generate code for future phases unless asked.

## Documentation upkeep
Applies to every prompt labeled with a phase (e.g., "Phase 3a"), after the
code changes pass `./mvnw verify`:
- docs/PLANNING.md: update that phase's section and the Summary table.
    - Status: "✅ Done" only when the prompt says it completes the phase;
      otherwise "🔄 In progress".
    - Commits: append the commit message given in the prompt.
    - Notes: one or two lines on any deviation from the plan, any dependency
      added, and any temporary placeholder introduced.
    - Actual: fill in only if the prompt provides a time.
- DECISIONS.md: only if the prompt contains a "Decisions to record" block,
  update the named sections using **Decision / Why / Trade-off**, based only
  on that block. Never invent decisions or rationale.
- docs/PROMPTS.md: append an entry in this format:

  ## Phase N — <short name>
  **Tool:** GitHub Copilot (Claude), Agent mode
  **Commit:** <commit message from the prompt>

  <details><summary>Prompt</summary>

  <the full prompt, copied verbatim: no summarizing, shortening, or rewording>

  </details>

  Never edit or remove existing entries.
- These three files are always in scope for these updates, even when the
  prompt says not to modify other files.