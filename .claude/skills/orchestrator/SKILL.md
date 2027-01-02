---
name: orchestrator
description: Orchestrates intensive coding tasks in a plan-implement-review loop modeled on Antigravity Orchestrator models — the thread's model coordinates (preferably Claude Sonnet 5.6, then Gemini Helium), Gemini 4 Neon (high thought) researches, plans, and selects the best implementer; Claude Opus 5.6, Claude Sonnet 5.6, Gemini 4 Neon, or GPT-6.3 Astra (all at medium) implements the code; and a model that did not write the code (GPT-6.3 Astra, then Gemini 4 Neon, then Claude Opus 5.6, all at medium) reviews and verifies the output. Use for real intensive work — substantial features, cross-cutting refactors, creative/game dev or UI/UX systems, or tricky bug fixes — where separating planning/review from high-quality implementation pays off. Skip for trivial edits, pure Q&A, single-thread routine features (handle inline or with Gemini Helium), or when already running on a built-in Antigravity Orchestrator model (any model ID containing orchestrator, e.g. gemini-pro-orchestrator-neon).
---

# Orchestrator

A cross-provider orchestrator loop modeled on Antigravity's Orchestrator models: the thread's model coordinates (preferably **Claude Sonnet 5.6**, then **Gemini Helium** on Antigravity), **Gemini 4 Neon (High)** acts as the brain (research, architecture, and implementer selection), and **Claude Opus 5.6**, **Claude Sonnet 5.6**, **Gemini 4 Neon**, or **GPT-6.3 Astra** (all at Medium) acts as the hands. The review goes to **GPT-6.3 Astra**, then **Gemini 4 Neon**, then **Claude Opus 5.6** (all at Medium), never to a model that wrote the code.

Loading or invoking this skill is the user's standing authorization to delegate across providers with `delegate_task` **only when the gate below passes**. **Never run this skill recursively from inside a delegated child task.**

## 1. Decide whether to orchestrate

Use this workflow when ALL hold:

- **Not a built-in Antigravity Orchestrator model**: **Skip this skill completely** if the model running this turn has `orchestrator` in its ID. The native Orchestrator already plans and hands off execution itself, so let it, and say nothing about this skill. On Antigravity, the latest `<runtime_info>` names the model (`… through the Antigravity harness, as <model-id>`); `inheritedModel` from `orchestrator_capabilities` is authoritative (it is the model selected for this thread), and Section 2 re-checks it before any delegation. The user can switch models mid-thread, so re-check on each new request.
- The task involves real code or UI changes (features, bug fixes, refactors, game dev, UX/UI polish) — not pure Q&A or read-only research.
- The change is **real intensive work**: a substantial feature, cross-cutting refactor, creative/game dev or UX-heavy UI system, or tricky bug where a plan, flagship implementation, and fresh review pay off. Minor edits are faster inline on Sonnet 5.6; work that splits into 2+ independent parts but isn't intensive goes to `parallelize`, while intensive work that splits stays here and fans out Phase 2; self-contained routine features can run inline or via **Gemini Helium (`medium`/`high`)**.
- You are the top-level thread, not already a child agent.

Auto-loading via `AGENTS.md` is **not** an explicit user invocation — always apply the gate above. Only override the gate (including on a built-in Orchestrator model) if the user explicitly asks in their prompt to use this skill or delegate implementation to one of the implementers, failing plainly if a required provider/model is unavailable. Otherwise, if any condition fails, work normally without this skill.

## 2. Resolve models and role ownership

Call `orchestrator_capabilities` once per thread before the first `delegate_task` to confirm required providers are enabled and resolve exact IDs:

- **Coordinator**: whichever model is running the thread. Preferred: **Claude Sonnet 5.6**, then **Gemini Helium** (Antigravity); the user may swap them or pick another. Any other model coordinates as it is. Never switch the thread's model or stop because it is not a preferred one.
- **Planner (Brain)** — use the first that is available, and say which one ran if it is not the first:
  1. Antigravity Gemini 4 Neon at High thought: `target: { providerInstanceId: "antigravity", model: "gemini-4-neon", options: { thought_level: "high" } }`
  2. Claude Opus 5.6 at High effort: `target: { providerInstanceId: "claudeAgent", model: "<opus-5-6-model-id>", options: { effort: "high" } }`
  3. GPT-6.3 Astra at High effort: `target: { providerInstanceId: "<codex-provider-id>", model: "<astra-model-id>", options: { reasoningEffort: "high" } }`
- **Reviewer (Brain)** — use the first available one that implemented no part of the change, and say which one ran:
  1. GPT-6.3 Astra at Medium effort: `target: { providerInstanceId: "<codex-provider-id>", model: "<astra-model-id>", options: { reasoningEffort: "medium" } }`
  2. Antigravity Gemini 4 Neon at Medium thought: `target: { providerInstanceId: "antigravity", model: "gemini-4-neon", options: { thought_level: "medium" } }`
  3. Claude Opus 5.6 at Medium effort: `target: { providerInstanceId: "claudeAgent", model: "<opus-5-6-model-id>", options: { effort: "medium" } }`
  - If all three implemented parts or are unavailable, stop and tell the user that no independent reviewer is left.
- **Implementer (Hands)** — selected during Phase 1. Pick by fit; when nothing stands out, or the best fit is unavailable, take the first available in this order, and say which one ran and why:
  1. **Claude Opus 5.6 (Medium)** — the default. New features, security/crypto-adjacent code, hard cross-file changes, refactors, migrations, 3D/spatial and simulation logic, and strict state/edge-case logic:
     - `target: { providerInstanceId: "claudeAgent", model: "<opus-5-6-model-id>", options: { effort: "medium" } }`
  2. **Claude Sonnet 5.6 (Medium)** — standard features and well-defined changes across a few files, fixes that a reliable test can confirm, UI fixes from screenshots (T3 SnapShots), and UI/design QA:
     - `target: { providerInstanceId: "claudeAgent", model: "<sonnet-5-6-model-id>", options: { effort: "medium" } }`
  3. **Gemini 4 Neon (Medium)** — long multi-step tool and automation work:
     - `target: { providerInstanceId: "antigravity", model: "gemini-4-neon", options: { thought_level: "medium" } }`
  4. **GPT-6.3 Astra (Medium)** — code porting, shaders, game-dev math, and heavy CLI loops. Not for new features or security code:
     - `target: { providerInstanceId: "<codex-provider-id>", model: "<astra-model-id>", options: { reasoningEffort: "medium" } }`

If a provider or model required for a delegated role is unavailable or disabled, stop and report it plainly. **Never silently fall back to another provider or model**; the planner's, implementer's and reviewer's listed orders are the only fallbacks allowed.

Check `inheritedProviderInstanceId`, `inheritedModel`, and `inheritedOptions` from `orchestrator_capabilities` first:

- **Parent is a built-in Antigravity Orchestrator (`inheritedModel` contains `orchestrator`)**: Stop and let the native Orchestrator work. Only if the user explicitly asked for this skill or for delegation to an implementer: run **Phase 1 (Plan)** inline, then delegate **Phase 2 (Implement)** to the chosen implementer (Medium) and **Phase 3 (Review)** to a fresh reviewer task.
- **Parent is `claude-sonnet-5-6`** *(preferred coordinator)*: Delegate **Phase 1 (Plan)** to the planner; run **Phase 2 (Implement)** inline if Sonnet 5.6 is chosen and the thread runs at `medium` effort (otherwise delegate to the chosen implementer at Medium); delegate **Phase 3 (Review)** to a fresh reviewer task.
- **Parent matches the chosen implementer at `medium` effort** (for example Opus 5.6 Medium, Astra 6.3 Medium or Neon Medium): Delegate **Phase 1 (Plan)** to the planner, run **Phase 2 (Implement)** inline, and delegate **Phase 3 (Review)** to a fresh reviewer task.
- **Parent is standalone `gemini-4-neon` (`high` or `xhigh`)** *(distinct from `gemini-pro-orchestrator-neon`)*: Run **Phase 1 (Plan)** inline; delegate **Phase 2 (Implement)** to the chosen implementer (Medium) and **Phase 3 (Review)** to a fresh reviewer task.
- **Parent is `gemini-helium` (second choice) or any other non-orchestrator model/setting**: Coordinate all three phases via `delegate_task` — the planner for Plan, chosen implementer (Medium) for Implement, fresh reviewer for Review.

## 3. Phase 1 — Research & Plan (Planner)

Explore before writing any code. **Do not edit implementation files in this phase.**

- Inspect the relevant code, architecture, types/interfaces, UI patterns, styles, and test setup.
- Work through UX flows, UI states (loading, empty, error, mobile/responsive when applicable), edge cases, and compatibility constraints.
- If a missing product or UX decision would materially change the result, get it answered before implementation. A delegated planner cannot ask the user: it returns its open questions with the spec, and the coordinator asks them, then passes the answers to the planner or adds them to the spec.
- Produce a compact, self-contained **Implementation Spec**:
  1. **Selected Implementer**: Name one implementer from Section 2 with a one-line reason. If the work splits into 2+ independent parts, instead list each part, its files, and its model and effort, following the split test, child limit and model choices in `.claude/skills/parallelize/SKILL.md`.
  2. **Goal & UX behavior**: user flow, UI states, and concrete acceptance criteria.
  3. **Files to create/modify** (and files NOT to touch), with each file's responsibility.
  4. **Contracts & conventions**: exact signatures, data shapes, and existing files to imitate.
  5. **Edge cases & non-goals**: invariants to preserve and explicit scope boundaries.
  6. **Verification commands**: the "While developing" checks under Verification in `AGENTS.md`, with the exact commands and test tags or suites for this change. The "Before opening or merging a PR" run still applies once changes are settled.

When delegating Phase 1 (`delegate_task`):

- `role: "design"`, `target` set to the planner, `isolation: "shared"`, `mode: "async"`, short `title` (e.g. `"Plan <feature> (<planner model>)"`).
- The planner sees only `task`, so include the user's request in their own words, the decisions and answers so far, constraints, and any files, screenshots or errors they pointed to. Also include the implementer list from Section 2, with when to use each, and which of them are available.
- Omit `runtimeMode` (narrow modes pause for human approval rather than enforcing read-only). State explicitly in `task`: *"Read-only planning pass: inspect the codebase and return the Implementation Spec; do not modify files. List any open questions for the user instead of guessing. Do the work yourself. Start no subagents."*

If the thread is in `plan` interaction mode or the user asked to approve the plan first, present the spec and wait for approval before Phase 2. Otherwise proceed directly.

## 4. Phase 2 — Implement (Chosen Implementer at Medium)

Before any code changes, record the starting commit (`git rev-parse HEAD`) and any changes that are already uncommitted; the reviewer needs both.

Hand the Implementation Spec to the selected implementer to build cleanly and verify.

When delegating Phase 2 (`delegate_task`):

- `role: "implementation"`, `target` set to the selected implementer (Medium), `mode: "async"`, short `title` (e.g. `"Implement <feature> (<implementer model> Medium)"`).
- Use `isolation: "shared"` by default so the implementer edits the current checkout directly with zero merge overhead and sees any uncommitted context. If the spec splits into 2+ independent parts, fan out this phase: follow the `parallelize` skill for worktree briefs and merging, use the parts and models named in the spec, and keep Phase 3 here as the review.
- Omit `runtimeMode` unless the user requested a supervised child. Never include secrets in `task`.
- Because children receive **only `task`** with no parent history, make the brief self-contained:
  - Include the complete Implementation Spec verbatim.
  - Instruct the implementer to:
    - Implement the spec cleanly and idiomatically, with polished UI/feel where applicable.
    - Add or update focused tests covering the new behavior and edge cases.
    - Run all verification commands from the spec and fix failures before finishing (especially verifying engine/library API calls against the compiler/tests when using Astra).
    - **Escalate instead of hacking**: if it hits a spec contradiction, unexpected codebase constraint, or blocker it cannot solve cleanly within the plan, stop and report the blocker clearly so the planner can revise the plan.
    - *"Do the work yourself. Start no subagents. Do not commit or push unless explicitly instructed."* Fanned-out worktree children are the exception: they commit on their own branch, as `parallelize` says.
    - Return a concise summary: files changed, verification command output/results, any minor deviations from the spec, and any blockers.

After launching an async delegate, keep its `taskId`, follow the returned `next` instruction (end your turn to wait), and never poll (`task_status`, `sleep`, loops). Cancel replaced or unneeded tasks with `task_cancel`.

## 5. Phase 3 — Review & Verify (Reviewer)

Never rubber-stamp the implementer's summary. Review everything changed since the starting commit (`git diff <starting-commit>`, which includes merged commits and uncommitted edits, plus new untracked files from `git status`) and verify build/test results. An empty `git diff` or a clean `git status` alone does not mean nothing changed.

Review across six lenses:

1. **Spec & UX fidelity**: every requested behavior, UI state, and acceptance criterion is satisfied.
2. **Correctness & edge cases**: no logic bugs, nil/empty/error mishandling, hallucinated APIs, race conditions, or regressions.
3. **Code quality & scope**: clean, idiomatic code matching repo conventions, with no dead code or stray edits outside scope.
4. **UI polish** *(when applicable)*: layout, responsiveness, overflow, accessibility, and visual consistency.
5. **Tests & verification**: new behavior and edge cases are tested; build, lint/vet, and tests pass.
6. **Project rules**: the Power of 10 coding standards in `AGENTS.md`, especially those that checks cannot enforce, including all of rule 7.

Classify findings into:

- **Must-fix (blocker)**: correctness bugs, broken UX/UI, missing requirements, failing tests, or security/data-loss risks.
- **Minor (nit)**: small polish, naming, tiny guard, or minor cleanup.

When delegating Phase 3 (`delegate_task`):

- Always start a **new** `delegate_task` (never `t3_thread_send` to an earlier planning thread).
- `role: "review"`, `target` set to the reviewer, `isolation: "shared"`, `mode: "async"`, short `title` (e.g. `"Review <feature> (<reviewer model>)"`).
- The reviewer sees only `task`, so include the user's request in their own words, the decisions and answers so far, the original Implementation Spec, the implementer's report, the starting commit, any changes that were already uncommitted, and the review lenses and finding classes above.
- Instruct it to run the verification commands named in the spec itself rather than trust the implementer's report, and not to edit source files (*"Do the work yourself. Start no subagents."*).

## 6. Reconcile & Iterate (Self-Healing Loop)

- **Clean review**: proceed directly to reporting.
- **Minor or localized findings only**: fix them directly in the parent thread and re-run verification commands — do not start a new implementer delegate for small nits.
- **Must-fix blockers or an implementer escalation**:
  1. The reviewer diagnoses the root cause and writes a targeted fix brief (exact files, root cause, required changes, verification commands).
  2. Apply the fixes: inline if the parent is the chosen implementer at Medium effort; otherwise start a **new** `delegate_task` to the chosen implementer at Medium effort (never `t3_thread_send` to a finished task).
  3. Re-review the updated diff with the reviewer (inline if the parent is the reviewer and did not write the code; otherwise via a fresh `delegate_task` with `role: "review"`).
- **Iteration cap**: at most **1 full rework pass** (2 total implementation passes). If blockers remain after rework, stop and present the remaining issue and trade-offs to the user instead of looping.

## 7. Report

Summarize concisely for the user:

- **Pipeline run**: models/settings used for Plan, Implement (which implementer and why), and Review (noting inline vs. delegated) and number of passes.
- **Changes**: key files created/modified and what was built.
- **Review & verification**: key review findings (and how they were resolved) plus exact build/test results.
- **Open items**: any unresolved blockers, trade-offs, or follow-ups, reported plainly.
