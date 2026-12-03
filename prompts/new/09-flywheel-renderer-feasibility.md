# Stage 9 — Flywheel moving-part renderer feasibility and prototype

Read `CLAUDE.md`, `SPEC.md`, `PROGRESS.md`, this prompt, and current renderer/source. Work only on this stage.

## Goal

Determine whether moving-part rendering can be migrated from the current engine renderer to the project's exact Flywheel 1.0.6 API, and make a minimal reversible prototype only if the target API and architecture support it cleanly.

## Tasks

1. Inspect current renderer, moving-part table, synchronization/crank-angle inputs, Create/Flywheel dependency declarations, and exact cached Flywheel 1.0.6 API/source. Do not infer APIs from later versions.
2. Compare lifecycle, render-thread constraints, instancing/fallback behavior, transforms, lighting, partial ticks, resource reload, and dedicated-server class loading.
3. Identify whether the converter's existing Flywheel visual provides reusable verified patterns.
4. Make a bounded prototype for one existing moving part only if it preserves user-authored animation data and has a safe fallback. Do not redesign all formed engine rendering in this stage.
5. Add/adjust focused tests or a manual validation plan where rendering cannot be unit-tested. Run available build/datagen checks without unapproved downloads.
6. Decide: migrate in a later stage, retain the current renderer, or stop due to complexity/risk. Provide evidence and the expected scope of any follow-up.

## Constraints

- Preserve Java 21, Minecraft 1.21.1, Create 6.0.10 and Flywheel 1.0.6.
- Do not author new animation art/scenes; the user authors animations.
- No broad renderer rewrite or dependency upgrade in this feasibility stage.
- If prototype is unstable, isolate/revert only your own prototype changes and report the findings; do not discard pre-existing user work.
- Follow `CLAUDE.md` Git and network rules.

## Acceptance criteria

- Exact Flywheel API/version and rendering lifecycle are documented.
- A minimal prototype is either demonstrated with explicit evidence or the migration is rejected/deferred with concrete reasons.
- Dedicated-server safety and non-Flywheel fallback implications are addressed.

## Report and stop

Update `PROGRESS.md` with the decision, prototype scope/results, exact checks, client/render evidence, and prerequisites for future work. Stop after Stage 9; do not expand into block-independent multiblock rendering.
