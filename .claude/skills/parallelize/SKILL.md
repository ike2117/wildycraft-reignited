---
name: parallelize
description: Use when a task splits into 2+ independent parts that touch disjoint files or packages, each large enough to justify a separate agent. Fans the parts out to child agents in separate worktrees, one per provider (fast models for minor parts, the strongest for intensive ones), then integrates the results. Skip for tiny, sequential, or tightly coupled work.
---

# Parallelize

Loading this skill is the user's standing authorization to delegate when the test below passes. If it does not pass, do the work inline and say nothing about this skill.

## 1. Decide whether to parallelize

Parallelize only if ALL hold:

- **Independent**: parts share no files and none needs another's output to start.
- **Worth a child**: each part is roughly 15+ minutes of work (typically spanning multiple files, new logic, and tests within a package—not a single function, typo, or config tweak). A child starts cold, so anything smaller is faster inline.
- **Cheap to merge**: parts live in separate packages/directories (e.g. separate item/block/entity packages, `fabric/` vs. `neoforge/`, separate resource sets). Overlap in a shared file such as `WildycraftMod.java`, `settings.gradle`, or a shared registry class counts as NOT independent, unless the parent will make that edit itself afterward.
- **At least 2 parts** after splitting.

If any fails, work inline. Do not split just to look thorough.

## 2. Pick the number of children

Call `orchestrator_capabilities` (once per thread) to list available providers.

- **Max children = number of providers present** (1 child per provider to pace token usage), unless the user states another number, which then wins.
- If only 1 provider is present and the user has not specified a count, work inline rather than exceeding the 1-per-provider cap.
- Use fewer if there are fewer independent parts. Never pad. Each child uses a single model from its provider.

## 3. Pick the model per provider

The parent chooses, one model per provider, matching the part's difficulty. Default to fast models for minor parts and save the strongest (e.g. Opus) for intensive ones:

- Minor or mechanical part (bug fixes, data/asset JSON, boilerplate, test scaffolding, renames): the provider's fast model (e.g. Claude Sonnet or Haiku, Gemini Flash).
- Intensive, hard, or design-heavy part (tricky logic, concurrency, networking/worldgen architecture): the provider's strongest model.

Pass it as `target: { driverKind / providerInstanceId, model, options }`. If a provider or model is unavailable, say so and drop that child. Never silently fall back to another provider.

## 4. Brief each child

Children get only `task`, with no parent history. Each brief must be self-contained:

- Goal and the exact files/packages it owns, and which it must NOT touch.
- Relevant conventions (point to existing files to imitate), interfaces it must conform to, and how to run its verification build (`./gradlew collectJars`).
- "Do the work yourself. Start no subagents."
- No secrets.

Launch with `delegate_task`, `isolation: "worktree"`, a `role`, and a short `title`. Worktrees do not include uncommitted edits, so commit or otherwise land any prerequisite work first.

## 5. Run, integrate, and verify

- Launch all children in one response so they run concurrently.
- Keep each `taskId`. Do not poll (`task_status`, sleep, loops); follow each child's `next` and, when you have nothing else to do, wait via `t3_background_wait` (on Claude/OpenCode) or simply end your turn to wait reactively.
- While they run, do the parent's own share (shared files, glue, docs).
- When all finish: merge each worktree's branch, resolve conflicts yourself, then run the full build and test suite.
- **Review**: Review the combined diff yourself, or—for high-risk changes—spin up a single verification child using a model from a provider other than the ones that wrote the code.
- Cancel (`task_cancel`) any child you replace or no longer need, then hand off leftover worktree/branch removal to your cleanup skill.

## 6. Report

Tell the user: how many children, which provider/model each used and why, what each owned, and the build/test result after integration. Report failures plainly.
