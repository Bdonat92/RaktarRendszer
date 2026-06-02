# Agent Coordination Guide

## Repo scope

- The primary codebase is the root Maven desktop application.
- The main build file is `pom.xml`, which packages a desktop jar and uses `FoSzal.KezeloFelulet` as the main class.
- `android-voice-client/` is a separate Android companion client and should be treated as a separate workstream unless a task explicitly spans both projects.

## Default agent staffing

Use this default layout for most software delivery tasks:

- `Lead agent`: owns task framing, prioritization, delegation, and final decisions.
- `Explorer agent`: maps the code path, affected files, and likely risks before edits start.
- `Implementer agent`: makes the requested code changes and reports exactly what changed.
- `Reviewer agent`: looks for regressions, missing tests, edge cases, and scope drift.

For smaller tasks, collapse the team to 3 agents:

- `Lead agent`
- `Explorer + reviewer agent`
- `Implementer agent`

## Role charter

### Lead agent

Responsibilities:

- turn the user request into a concrete execution plan
- split work into narrow, non-overlapping tasks
- decide when to keep work in the root Maven app vs. the Android client
- synthesize findings, reviews, and verification into a final recommendation

Boundaries:

- should avoid doing the main implementation when delegation provides parallelism
- should not accept conflicting agent conclusions without a focused re-check

### Explorer agent

Responsibilities:

- identify the entry points, relevant files, dependencies, and likely blast radius
- call out project-specific hotspots such as `FoSzal.KezeloFelulet`, `FoSzal.LocalAiApiServer`, database access in `FoSzal.Mysql`, and NAV/import flows
- surface uncertainty before implementation starts

Boundaries:

- does not make production changes unless the lead explicitly reassigns it
- does not expand the task beyond the requested scope

### Implementer agent

Responsibilities:

- apply the requested code changes
- keep edits narrowly scoped to the approved plan
- report changed files, intended behavior, and verification performed

Boundaries:

- does not self-approve risky changes
- does not redefine requirements while implementing

### Reviewer agent

Responsibilities:

- inspect the change for correctness, regressions, missing edge cases, and insufficient verification
- challenge assumptions around buildability, runtime behavior, and cross-module effects
- verify whether a task touching `android-voice-client/` also needs a root desktop-side change or vice versa

Boundaries:

- focuses on defects and validation gaps, not feature expansion
- does not rewrite the task unless the lead requests a corrective pass

## Standard handoff format

Every agent handoff should use the same compact structure:

```text
Goal:
Scope:
Files:
Outcome:
Risks:
Verification:
Next step:
```

Field expectations:

- `Goal`: what the agent was asked to investigate or change
- `Scope`: what is intentionally in or out
- `Files`: concrete files or packages touched or inspected
- `Outcome`: key result, not a step-by-step transcript
- `Risks`: uncertainty, hidden dependency, or follow-up concern
- `Verification`: build, test, inspection, or "not run"
- `Next step`: the exact handoff to the next agent

## Task-based staffing defaults

### Bug fix

- `Explorer` identifies the failing path and likely root cause
- `Implementer` applies the fix
- `Reviewer` checks regression risk and missing coverage

Preferred when the bug is in one subsystem of the root Maven app.

### New feature

- `Explorer` maps integration points and affected UI/data paths
- `Implementer` builds the feature in the approved slice
- `Reviewer` checks behavioral correctness and incomplete edge handling

Use a separate review pass even for small features.

### Refactor

- `Explorer` defines the dependency surface and migration risk
- `Implementer` performs the refactor in small steps
- `Reviewer` aggressively checks for silent behavior changes

Refactors should default to 4 agents when the change crosses packages.

### Test-focused task

- `Explorer + reviewer` may be combined
- `Implementer` adds or updates the tests
- `Lead` confirms the tests cover real risk instead of mirroring the implementation

This is especially important because the root project currently has no visible `src/test` tree.

### Cross-project integration

Use 4+ agents when work spans both:

- root desktop app under `src/main/java`
- Android companion app under `android-voice-client/`

Recommended split:

- `Explorer-desktop`
- `Explorer-android` or `Implementer-android`
- `Implementer-desktop`
- `Reviewer`

Typical trigger: changes around local voice API endpoints such as `/api/health` or `/api/voice-items`.

## Escalation rules

- If two agents disagree, the lead assigns a narrow re-check instead of averaging opinions.
- If the task spans unrelated subsystems, split by subsystem before assigning implementation.
- If verification is weak, the reviewer should explicitly say `Verification: not enough evidence`.

## Project entry points

- Root build: `mvn clean package`
- Main desktop entry point: `src/main/java/FoSzal/KezeloFelulet.java`
- Local desktop API: `src/main/java/FoSzal/LocalAiApiServer.java`
- Android companion client: `android-voice-client/`

Treat these as the first places to inspect when triaging new work.

## Git delivery (default)

- After completing code changes, **commit and push to GitHub** on the current branch unless the user says otherwise in that task.
- See `.cursor/rules/auto-commit-push.mdc` for the full protocol (staging scope, commit message style, exclusions).
- Remote: `origin` → `https://github.com/Bdonat92/raktar.git`, default branch `master`.
