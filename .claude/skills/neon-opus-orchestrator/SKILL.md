---
name: neon-opus-orchestrator
description: Orchestrates coding tasks in a plan-implement-review loop modeled on Antigravity Orchestrator models — Gemini 4 Neon (high thought) researches, plans, and designs UX; Claude Opus (medium effort) implements the code and UI; and Gemini 4 Neon (high thought) reviews and verifies the output. Use for real intensive work — substantial features, UI/UX work, refactors, or tricky bug fixes — where separating planning/review from fast high-quality implementation pays off; minor items go inline or to parallelize. Skip for trivial edits, pure Q&A, or when already running on a built-in Antigravity Orchestrator model (any model ID containing orchestrator, e.g. gemini-pro-orchestrator-neon).
---

# Neon–Opus Orchestrator

A cross-provider orchestrator loop modeled on Antigravity's Orchestrator models: **Gemini 4 Neon (High)** acts as the brain (research, architecture, UX, and final review) and **Claude Opus (Medium)** acts as the hands (fast, high-quality code, UI, and tests).

Loading or invoking this skill is the user's standing authorization to delegate across providers with `delegate_task` **only when the gate below passes**. **Never run this skill recursively from inside a delegated child task.**

## 1. Decide whether to orchestrate

Use this workflow when ALL hold:

- **Not a built-in Antigravity Orchestrator model**: **Skip this skill completely** if the model running this turn has `orchestrator` in its ID — today `gemini-pro-orchestrator-neon` (Orchestrator (Neon)), `gemini-pro-orchestrator` (Orchestrator (Carbon)), and `gemini-pro-orchestrator-argon` (Orchestrator (Argon)). The native Orchestrator already plans and hands off execution itself, so let it, and say nothing about this skill. On Antigravity, the latest `<runtime_info>` names the model (`… through the Antigravity harness, as <model-id>`); `inheritedModel` from `orchestrator_capabilities` is authoritative (it is the model selected for this thread), and Section 2 re-checks it before any delegation. The user can switch models mid-thread, so re-check on each new request.
- The task involves real code or UI changes (features, bug fixes, refactors, UX/UI polish) — not pure Q&A or read-only research.
- The change is real intensive work: a substantial feature, cross-cutting refactor, UX-heavy UI, or tricky bug where a plan, Opus-quality implementation, and review pay off. Minor changes are faster inline, or through `parallelize` when there are 2+ independent ones.
- You are the top-level thread, not already a child agent.

Auto-loading via `AGENTS.md` is **not** an explicit user invocation — always apply the gate above. Only override the gate (including on a built-in Orchestrator model) if the user explicitly asks in their prompt to use `neon-opus-orchestrator` or delegate implementation to Opus, failing plainly if a required provider/model is unavailable. Otherwise, if any condition fails, work normally without this skill.

## 2. Resolve models and role ownership

Call `orchestrator_capabilities` once per thread before the first `delegate_task` to confirm both providers are enabled and resolve exact IDs:

- **Planner / Reviewer (Brain)**: Antigravity Gemini 4 Neon at High thought
  - `target: { providerInstanceId: "antigravity", model: "gemini-4-neon", options: { thought_level: "high" } }`
- **Implementer (Hands)**: Claude Opus at Medium effort (use the current Opus ID from `orchestrator_capabilities`, e.g. `claude-opus-5-5`)
  - `target: { providerInstanceId: "claudeAgent", model: "<opus-model-id>", options: { effort: "medium" } }`

If either provider or model is unavailable or disabled, stop and report it plainly. **Never silently fall back to another provider or model.**

Check `inheritedProviderInstanceId`, `inheritedModel`, and `inheritedOptions` from `orchestrator_capabilities` first:

- **Parent is a built-in Antigravity Orchestrator (`inheritedModel` contains `orchestrator`)**: Stop and let the native Orchestrator work. Only if the user explicitly asked for this skill or for Opus delegation: run **Phase 1 (Plan)** inline, then delegate **Phase 2 (Implement)** to Opus Medium and **Phase 3 (Review)** to a fresh Neon High task.
- **Parent is standalone `gemini-4-neon` (`high` or `xhigh`)** *(recommended; distinct from `gemini-pro-orchestrator-neon`)*: Run **Phase 1 (Plan)** and **Phase 3 (Review)** inline to keep full conversation context; delegate **Phase 2 (Implement)** to Opus Medium.
- **Parent is Opus (`medium`)**: Delegate **Phase 1 (Plan)** to Neon High, run **Phase 2 (Implement)** inline, and delegate **Phase 3 (Review)** to a fresh Neon High task.
- **Parent is any other non-orchestrator model/setting** (including `gemini-4-neon` at `low`/`medium` or Opus at `high`/`xhigh`): Coordinate all three phases via `delegate_task` — Neon High for Plan, Opus Medium for Implement, fresh Neon High for Review.

## 3. Phase 1 — Research & Plan (Neon High)

Explore before writing any code. **Do not edit implementation files in this phase.**

- Inspect the relevant code, architecture, types/interfaces, UI patterns, styles, and test setup.
- Work through UX flows, UI states (loading, empty, error, mobile/responsive when applicable), edge cases, and compatibility constraints.
- If a missing product or UX decision would materially change the result, ask the user a concise question **now** before delegating implementation.
- Produce a compact, self-contained **Implementation Spec**:
  1. **Goal & UX behavior**: user flow, UI states, and concrete acceptance criteria.
  2. **Files to create/modify** (and files NOT to touch), with each file's responsibility.
  3. **Contracts & conventions**: exact signatures, data shapes, and existing files to imitate.
  4. **Edge cases & non-goals**: invariants to preserve and explicit scope boundaries.
  5. **Verification commands**: exact build, lint/vet, and test commands to run.

When delegating Phase 1 (`delegate_task`):

- `role: "design"`, `target` set to Neon High, `isolation: "shared"`, `mode: "async"`, short `title` (e.g. `"Plan <feature> (Neon High)"`).
- Omit `runtimeMode` (narrow modes pause for human approval rather than enforcing read-only). State explicitly in `task`: *"Read-only planning pass: inspect the codebase and return the Implementation Spec; do not modify files. Do the work yourself. Start no subagents."*

If the thread is in `plan` interaction mode or the user asked to approve the plan first, present the spec and wait for approval before Phase 2. Otherwise proceed directly.

## 4. Phase 2 — Implement (Opus Medium)

Hand the Implementation Spec to Claude Opus Medium to build cleanly and verify.

When delegating Phase 2 (`delegate_task`):

- `role: "implementation"`, `target` set to Opus Medium, `mode: "async"`, short `title` (e.g. `"Implement <feature> (Opus Medium)"`).
- Use `isolation: "shared"` by default so Opus edits the current checkout directly with zero merge overhead and sees any uncommitted context. Only use `isolation: "worktree"` if intentionally fanning out 2+ concurrent Opus tasks on disjoint files (commit prerequisites first, then merge before review).
- Omit `runtimeMode` unless the user requested a supervised child. Never include secrets in `task`.
- Because children receive **only `task`** with no parent history, make the brief self-contained:
  - Include the complete Implementation Spec verbatim.
  - Instruct Opus to:
    - Implement the spec cleanly and idiomatically, with polished UI where applicable.
    - Add or update focused tests covering the new behavior and edge cases.
    - Run all verification commands from the spec and fix failures before finishing.
    - **Escalate instead of hacking**: if it hits a spec contradiction, unexpected codebase constraint, or blocker it cannot solve cleanly within the plan, stop and report the blocker clearly so Neon High can revise the plan.
    - *"Do the work yourself. Start no subagents. Do not commit or push unless explicitly instructed."*
    - Return a concise summary: files changed, verification command output/results, any minor deviations from the spec, and any blockers.

After launching an async delegate, keep its `taskId`, follow the returned `next` instruction (end your turn to wait reactively, or use `t3_background_wait` if your harness directs it), and never poll (`task_status`, `sleep`, loops). Cancel replaced or unneeded tasks with `task_cancel`.

## 5. Phase 3 — Review & Verify (Neon High)

Never rubber-stamp the implementer's summary. Inspect the actual working tree (`git status`, `git diff`, and any newly created untracked files) and verify build/test results.

Review across five lenses:

1. **Spec & UX fidelity**: every requested behavior, UI state, and acceptance criterion is satisfied.
2. **Correctness & edge cases**: no logic bugs, nil/empty/error mishandling, race conditions, or regressions.
3. **Code quality & scope**: clean, idiomatic code matching repo conventions, with no dead code or stray edits outside scope.
4. **UI polish** *(when applicable)*: layout, responsiveness, overflow, accessibility, and visual consistency.
5. **Tests & verification**: new behavior and edge cases are tested; build, lint/vet, and tests pass.

Classify findings into:

- **Must-fix (blocker)**: correctness bugs, broken UX/UI, missing requirements, failing tests, or security/data-loss risks.
- **Minor (nit)**: small polish, naming, tiny guard, or minor cleanup.

When delegating Phase 3 (`delegate_task`):

- Always start a **new** `delegate_task` (never `t3_thread_send` to an earlier planning thread).
- `role: "review"`, `target` set to Neon High, `isolation: "shared"`, `mode: "async"`, short `title` (e.g. `"Review <feature> (Neon High)"`).
- Include the original Implementation Spec, Opus's report, and instructions to inspect `git status`/`git diff`/new files and run read-only verification without editing files (*"Do the work yourself. Start no subagents."*).

## 6. Reconcile & Iterate (Self-Healing Loop)

- **Clean review**: proceed directly to reporting.
- **Minor or localized findings only**: fix them directly in the parent thread and re-run verification commands — do not start a new implementer delegate for small nits.
- **Must-fix blockers or an Opus escalation**:
  1. Neon High diagnoses the root cause and writes a targeted fix brief (exact files, root cause, required changes, verification commands).
  2. Apply the fixes: inline if the parent is Opus Medium; otherwise start a **new** `delegate_task` to Claude Opus Medium (never `t3_thread_send` to a finished task).
  3. Re-review the updated diff with Neon High (inline if the parent is standalone `gemini-4-neon` at `high`/`xhigh`; otherwise via a fresh `delegate_task` with `role: "review"`).
- **Iteration cap**: at most **1 full rework pass** (2 total implementation passes). If blockers remain after rework, stop and present the remaining issue and trade-offs to the user instead of looping.

## 7. Report

Summarize concisely for the user:

- **Pipeline run**: models/settings used for Plan, Implement, and Review (noting inline vs. delegated) and number of passes.
- **Changes**: key files created/modified and what was built.
- **Review & verification**: key review findings (and how they were resolved) plus exact build/test results.
- **Open items**: any unresolved blockers, trade-offs, or follow-ups, reported plainly.
