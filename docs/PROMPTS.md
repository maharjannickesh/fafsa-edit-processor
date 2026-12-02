# AI Prompt Log

Prompts given to GitHub Copilot (Claude model) during implementation, in order. Commit timestamps in git history show when each was run.

## Phase 0 — Documentation skeletons
**Tool:** GitHub Copilot (Claude), Agent mode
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
**Tool:** GitHub Copilot (Claude), Agent mode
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
