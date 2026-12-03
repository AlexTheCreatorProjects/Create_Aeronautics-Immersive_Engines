# Stage 10 — Block-independent multiblock rendering feasibility

Read `CLAUDE.md`, `SPEC.md`, `PROGRESS.md`, this prompt, and the current multiblock/rendering implementation. Work only on this stage.

## Goal

Evaluate and prototype, at limited scope, whether a unified engine structure model can be rendered independently of its component blocks while keeping the component blocks real and individually usable. This is a feasibility gate, not a mandate to replace the current architecture.

## Required component behavior

Any viable approach must preserve component blocks for collision, breaking/drops, selection outlines, Jade identification, and compatibility with Sable sublevels/ship assembly. It must not create invisible ownership, ghost visuals, or conflicting block entities. Existing formed-state chunk rendering remains the baseline until the prototype proves safer and better.

## Tasks

1. Inspect current per-block formed blockstate/chunk rendering, multiblock formation/invalidation, moving-part rendering decision from Stage 9, Jade behavior, collision/outline behavior, and assembly lifecycle from Stage 6.
2. Identify candidate mechanisms in the exact target platform/dependencies. Verify APIs and lifecycle; do not assume a single proxy block entity can survive sublevel moves.
3. Build a comparison of at least the existing per-component model and the smallest credible unified-render prototype across rendering, lighting, breaking cracks, selection, Jade, chunk unload, save/reload, multiplayer, sublevel movement, and performance.
4. Prototype only a disposable representative structure or one bounded visual. Preserve real component blocks and interactions. Avoid a whole-engine migration before the risks are tested.
5. Test formation, break/invalidation, reload/unload, client rendering, selection, and a Sable sublevel if Stage 6 runtime permits. Clearly identify unavailable tests.
6. Recommend keep current design, migrate incrementally, or stop. If implementation is very hard or risky, stop and report rather than forcing it.

## Constraints

- Do not remove/replace constituent blocks or their identities.
- Preserve collision, breaking, drops, selection, Jade and Sable compatibility requirements.
- No broad migration or new rendering dependency without verified need.
- Follow `CLAUDE.md` network/download and Git safety rules.

## Acceptance criteria

- The feasibility report addresses every required component behavior and lifecycle case.
- Any prototype keeps the real component blocks functional and is reversible.
- A clear go/no-go recommendation includes evidence, risks, estimated follow-up scope, and unverified cases.

## Report and stop

Update `PROGRESS.md` with the recommendation and evidence. Stop after Stage 10; do not proceed to the gigantic propeller assembly.
