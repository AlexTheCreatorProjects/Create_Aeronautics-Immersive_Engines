# Stage 12 — Integration review and release audit

Read `CLAUDE.md`, `SPEC.md`, `PROGRESS.md`, this prompt, and inspect the complete current source/build configuration. Work only on this final audit; fix only concrete release-blocking issues that are in scope and safe.

## Goal

Establish an honest release-readiness picture for the completed stages, verify compatibility and packaging, close documentation gaps, and provide a prioritized list of remaining work.

## Tasks

1. Inspect Git status/history first and preserve all user work. Review each stage's status and evidence in `PROGRESS.md`; classify features as planned, partial, implemented, compiled, tested, client-launched, or manually verified.
2. Audit dependency versions/ranges, optional integrations (ComputerCraft and any optional energy integration), mods metadata, licensing/attribution, registry IDs, datagen resources, recipes/tags, config defaults, and dedicated-server boundaries against actual files and resolved metadata.
3. Review the engine, multiblock, IE-RPM, both gearboxes, redstone ports, Create converter, Sable/Aeronautics propellers, maintenance/audio/failures, Ponder infrastructure boundary, and feasibility outcomes for cross-system regressions and contradictory documentation.
4. Check persistence and upgrade behavior, invalidation/backstop settings, recipe-disable semantics, server authority, and absence of standalone I4 engine item/Advanced Engine Manager. Confirm no Ponder scenes were authored on the user's behalf.
5. Run available relevant data generation, build, unit tests, GameTests, and packaging checks using cached/offline dependencies. Follow `CLAUDE.md` before any download or game launch that could transfer assets. Do not add tests unless needed to verify a concrete fix; don't claim runtime verification from compilation.
6. Inspect produced artifact contents and metadata if a jar can be built locally. Do not publish, upload, tag, or push.
7. Update `SPEC.md` and `PROGRESS.md` with the achieved design, exact current versions, test evidence, known limitations, user decisions, and next actions. Keep project context concise and consistent with source.
8. Make only narrow release-blocking fixes discovered by the audit; for each, add the minimum verification and preserve unrelated work. If a fix requires a new feature stage or dependency download, document it rather than widening scope.

## Constraints

- Preserve Minecraft 1.21.1, NeoForge 21.1.x, Java 21, Create 6.0.10 unless an explicit compatibility discussion changes them.
- No remote push/publication or destructive Git operations.
- Never equate code presence/build success with working gameplay; report evidence level per feature.
- Observe all `CLAUDE.md` metered-data, commit, and user-work safeguards.

## Acceptance criteria

- Release checklist and artifact state are documented and reproducible.
- Exact automated checks, client launch state, manual gameplay evidence, and remaining gaps are distinguished.
- No unresolved critical dependency/API guess is represented as verified.
- `SPEC.md` and `PROGRESS.md` agree on decisions, scope, status, and next steps.

## Report and stop

Provide a concise release readiness summary, exact checks/results, artifact location if built, remaining blockers, and user manual-test list. Update `PROGRESS.md`, then stop; do not publish or start another stage.
