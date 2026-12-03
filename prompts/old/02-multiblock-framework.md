# Stage 2 — Multiblock framework and I4 structure

Read `CLAUDE.md`, `SPEC.md`, and `PROGRESS.md`. Confirm registrations and baseline are healthy. Work only on this stage.

## Goal

Implement a reusable, server-safe multiblock framework and use it to form, validate, invalidate, and disassemble the Simple 4 Stroke I4 gasoline Engine structure.

## Design requirements

- Follow the Immersive Engineering-like visible-constituent approach described in `SPEC.md`.
- Forming the engine should primarily change structure state/model/behavior; constituent blocks should remain present and individually identifiable wherever possible.
- Jade should be able to identify the individual constituent blocks. Do not replace the entire structure with one hidden block/entity.
- Breaking any required component must invalidate the structure immediately and stop/disassemble it safely. Prevent ghost structures and stale controller references.
- Use the engine controller as the interaction/anchor point and validate the structure relative to it.
- Keep structure definitions/data separate from generic validation mechanics so future engine layouts can reuse the framework.

## Tasks

1. Inspect relevant NeoForge block, block entity, level event, neighbor-update, chunk-load/unload, and synchronization APIs for the exact target version.
2. Design a data structure for the I4 layout: dimensions, relative offsets, required block types/states, orientation, and any optional positions. Document the final layout in code comments or project documentation.
3. Implement formation validation with bounded work. Avoid a full-world scan every tick.
4. Implement formed/unformed state persistence and client synchronization. Avoid making client state authoritative.
5. Implement safe invalidation when a required part changes, is removed, replaced, or becomes unavailable. Account for chunk boundaries/unloaded chunks without causing false permanent destruction.
6. Ensure the engine is stopped and its runtime state safely cleared when the structure becomes invalid.
7. Preserve each constituent block's normal registry identity and usable Jade identification. If Jade compatibility requires an optional integration, keep it isolated and verify the actual API before adding it.
8. Prevent duplicate formation, duplicated ticking, orphaned block entities, and stale structure membership after reload or chunk transitions.
9. Add focused automated tests where the Minecraft test environment supports them. Otherwise make the validation logic as testable as possible and document manual tests.

## Constraints

- Do not implement the complete combustion simulation, high-speed network, Create converter, or propeller thrust.
- Do not conceal API uncertainties with guessed event names or placeholder callbacks.
- Keep the I4 structure reasonably simple and document it so the user can build it in-game.

## Acceptance criteria

- The I4 structure forms only when the correct arrangement exists.
- Invalid/incomplete structures remain unformed.
- Breaking or replacing a required component invalidates the structure promptly and safely.
- Reload/chunk boundary behavior does not create duplicate or ghost structures.
- Constituent blocks remain identifiable.
- Build/tests pass and manual validation steps are documented.

## Report to user

Show the final structure layout clearly (a coordinate table or ASCII diagram), explain formation/invalidation behavior, state what was actually tested, whether the client was launched, and give a step-by-step in-game test checklist. Stop after Stage 2.
