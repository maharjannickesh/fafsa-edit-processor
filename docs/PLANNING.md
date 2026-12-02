# Implementation Plan

Tracks planned vs. actual implementation by phase. Design rationale lives in [DECISIONS.md](../DECISIONS.md); AI prompts used are logged in [PROMPTS.md](PROMPTS.md).

## Summary

| Phase | Goal | Planned | Actual | Status |
|-------|------|---------|--------|--------|
| 0 | Planning — assumptions and doc skeletons | 15 min | 2 min | ✅ Done |
| 1 | Project Setup — scaffold, gitignore, Copilot conventions, CI | 10 min | 9 min | ✅ Done |
| 2 | Contracts — domain model, engine contracts | 15 min | 6 min | ✅ Done |
| 3 | Vertical Slice — SSN rule + engine + controller + tests | 30 min | 14 min | ✅ Done |
| 4 | Remaining Rules — six required rules + consistency checks | 35 min | 13 min | ✅ Done |
| 5 | Configuration — externalized severity/enabled/params, GET /rules | 15 min | 4 min | ✅ Done |
| 6 | Edge Cases — malformed JSON, SSN masking | 15 min | 5 min | ✅ Done |
| 7 | Production Extras (optional) — batch, metrics, logging | 15 min | 15 min | ✅ Done |
| 8 | Docs & Wrap-up — README, Postman, final review | 20 min | 8 min | ✅ Done |

## Phase 0 — Planning

**Goal:** Planning

**Scope:** Assumptions and doc skeletons

**Done when:** Docs exist before any application code is written.

**Status:** ✅ Done

**Commits:** Add documentation skeletons

**Notes:**

## Phase 1 — Project Setup

**Goal:** Project Setup

**Scope:** Scaffold, gitignore, Copilot conventions, CI

**Done when:** `./mvnw verify` passes on the scaffold.

**Status:** ✅ Done

**Commits:** Initial Spring Boot scaffold · Add Copilot project conventions · Add CI workflow

**Notes:**

## Phase 2 — Contracts

**Goal:** Contracts

**Scope:** Domain model, engine contracts

**Done when:** Both PDF sample applications deserialize; contract tests pass.

**Status:** ✅ Done

**Commits:** Add FAFSA application domain model with sample data · Add rule engine contracts

**Notes:**

## Phase 3 — Vertical Slice

**Goal:** Vertical Slice

**Scope:** SSN rule + engine + controller + tests

**Done when:** POST with the invalid sample returns INVALID with an SSN failure; all tests pass.

**Status:** ✅ Done

**Commits:** Add SSN format rule with tests · Add rule engine with status aggregation · Add validation endpoint with API tests

**Notes:** The "no message contains the input SSN" test uses 987-series inputs, because the required format message quotes `123456789` as an example and so contains the invalid input `12345678` as a substring. `ruleSetVersion` is the temporary placeholder `"unversioned"` until Phase 5; `ApplicationStatus` gained `REVIEW_REQUIRED`, extending the Phase 2 contract. Registered `maven-failsafe-plugin` in `pom.xml` (version managed by the Spring Boot parent) so `*IT` tests run in `verify`; no dependency added, since `spring-boot-starter-webmvc-test` was already present for `@AutoConfigureMockMvc`.

## Phase 4 — Remaining Rules

**Goal:** Remaining Rules

**Scope:** Six required rules + consistency checks

**Done when:** Invalid sample returns exactly 7 REJECT failures plus 1 WARNING.

**Status:** ✅ Done

**Commits:** Add income and state code rules · Add student age and household rules · Add dependent parent income and spouse info rules · Add consistency rules and full sample coverage

**Notes:** `StateCodeRule` also normalizes the configured `valid-codes` entries (trim + upper case), so a lower-case list in configuration still matches.

## Phase 5 — Configuration

**Goal:** Configuration

**Scope:** Externalized severity/enabled/params, GET /rules

**Done when:** Disabling a rule in configuration removes it from results.

**Status:** ✅ Done

**Commits:** Externalize rule configuration and add rules endpoint

**Notes:** The Phase 3 `"unversioned"` placeholder constant is removed; it survives only as the `@DefaultValue` when no version is configured. `application.properties` was replaced by `application.yml`. No dependency added.

## Phase 6 — Edge Cases

**Goal:** Edge Cases

**Scope:** Malformed JSON, SSN masking

**Done when:** Malformed JSON returns 400 with a clear message; no raw SSN appears in logs or responses.

**Status:** ✅ Done

**Commits:** Add error handling and SSN masking

**Notes:** `GlobalExceptionHandler` extends Spring's `ResponseEntityExceptionHandler`; a bare catch-all `Exception` handler would otherwise have turned the default 405/415 responses into 500s. No dependency added.

## Phase 7 — Production Extras (optional)

**Goal:** Production Extras (optional)

**Scope:** Batch, metrics, logging

**Done when:** Batch endpoint tested; per-rule metrics visible via Actuator.

**Status:** ✅ Done

**Commits:** Add batch validation endpoint · Add evaluation metrics and logging · Add JaCoCo coverage report

**Notes:** `statusCounts` lists only statuses that occur in the batch. The batch test does not assert the absence of `123456789`, because the SSN format message quotes it as an example. No dependency added. Metrics use Micrometer, which `spring-boot-starter-actuator` already brings in, so 7b added no dependency either. 7c added the build plugin `org.jacoco:jacoco-maven-plugin:0.8.16` (no runtime dependency, no threshold). Coverage from unit + `*IT` tests: 97.9% of lines overall (327/334); `rules` 100% (130/130); `engine` 99.2% (128/129).

## Phase 8 — Docs & Wrap-up

**Goal:** Docs & Wrap-up

**Scope:** README, Postman, final review

**Done when:** Fresh clone → build → run → Postman tests pass.

**Status:** ✅ Done

**Commits:** Add README and Postman collection · Finalize design decisions and planning summary

**Notes:** The Postman requests were replayed against a locally running service with a script and returned the expected status codes and fields; the `pm.test` scripts themselves have not yet been run in Postman or Newman. Actual times in the Summary table are elapsed time between commits in git history, not separately tracked effort.

## Summary

- **Planned vs. actual:** 170 min planned, about 76 min actual (elapsed time between commits on 2026-12-01, 21:25–22:41). Every phase except Phase 7 (15 planned, 15 actual) came in under plan.
- **Biggest deviation:** Phase 4, at 13 min against 35 planned; once the engine and the first rule existed, each further rule was one class plus one test class. In scope, Phase 3 grew beyond the plan: it added the `REVIEW_REQUIRED` status to the Phase 2 contract and registered the Failsafe plugin so `*IT` tests run in `verify`.
- **What I'd change next time:** Settle the full status model in the contracts phase rather than extending it later; set up build plumbing (Failsafe, JaCoCo) with the CI workflow in Phase 1; and pick an example SSN for the format message that is not also sample data, which complicated the "no SSN in responses" checks.
