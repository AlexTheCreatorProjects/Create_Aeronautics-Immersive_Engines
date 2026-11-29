# Stage 7 — Maintenance, cooling, audio, wear, and failure behavior

Read `CLAUDE.md`, `SPEC.md`, and `PROGRESS.md`. Work only on this stage.

## Goal

Complete the immersive engine operating loop for the I4 and integrate failure/maintenance behavior with the engine and high-speed network systems already implemented.

## Tasks

1. Review the current engine/network states and avoid duplicating existing systems. Identify gaps before editing.
2. Implement coherent temperature buildup and cooling behavior, including effects of load, RPM, stopped/running state, and any relevant engine components.
3. Implement engine condition/wear and maintenance interactions through the Engine Maintenance Hatch. Define what maintenance items/actions are required and document recipes/values.
4. Implement failure states and transitions such as stall, overheating, lack of fuel, starter failure, and any justified mechanical faults. Failures should have meaningful causes and recovery paths.
5. Implement state-aware sounds: starting, idle, running/load changes, shutdown, stall/fault, and other justified states. Use proper client-side sound handling driven by synchronized server state. Stop/update sounds on unload, block removal, shutdown, and invalidation.
6. Ensure all state persists correctly across saves/reloads and is synchronized safely to clients.
7. Verify automatic clutch overspeed behavior and propeller overspeed break logic still work with the mature simulation, without double-applying damage or conflicting thresholds.
8. Review GUI clarity: show useful operating state, RPM, load/output, fuel, temperature, and maintenance/fault status where appropriate. Avoid excessive screen clutter.
9. Add balancing/configuration only where there is a clear need. Document defaults and keep values centralized.
10. Add automated tests for state transitions/calculations where feasible and perform broad build/datagen/regression checks.

## Constraints

- Keep server as the authority for all gameplay-critical simulation and failures.
- Avoid excessive per-tick sounds, particles, scans, or log spam.
- Do not make cosmetic/audio work compromise dedicated-server compatibility.
- Do not add arbitrary extra engine component blocks without user approval.

## Acceptance criteria

- Temperature, cooling, wear, maintenance, and failure behavior are coherent and persistent.
- Sounds reflect actual engine states and do not leak after unload/removal.
- GUI communicates important engine conditions.
- Existing multiblock, network, Create, and Sable functionality does not regress.
- Build/tests/datagen results are documented; in-game behavior requiring a user is explicitly listed.

## Report to user

Provide a feature-by-feature completion list, balancing assumptions, exact tests and launch evidence, and an in-game checklist covering starting, load changes, overheating, maintenance, stalls, audio, clutches, and propeller overspeed. Stop after Stage 7.
