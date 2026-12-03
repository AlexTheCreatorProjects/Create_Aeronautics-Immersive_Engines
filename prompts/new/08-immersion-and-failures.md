# Stage 8 — Maintenance, cooling, audio, wear, and failure behavior

Read `CLAUDE.md`, `SPEC.md`, `PROGRESS.md`, this prompt, and current source. Work only on this stage. This preserves the intent of the original Stage 7 prompt, renumbered to follow the new Stage 7.

## Goal

Complete the I4 operating and maintenance loop and integrate failures with the mature engine, IE-RPM, gearbox, redstone, Create, and (if completed) Sable systems without duplicating existing behavior.

## Tasks

1. Audit existing temperatures, cooling, faults, stalls, overspeed and persistence before changing code. Identify implemented versus missing behavior.
2. Implement coherent temperature buildup/cooling from load, RPM, running/stopped state, and existing parts. Document equations and units; avoid implying physical accuracy beyond the model.
3. Add engine condition/wear and service actions through the Maintenance Hatch. Define items, actions, recipes, defaults, and recovery. Do not add component block types without approval.
4. Implement justified failure states/transitions (fuel starvation, overheating, starter failure, wear-related faults, and mechanical faults only where supported), with clear causes and recovery paths.
5. Add state-aware start/idle/load/shutdown/stall/fault sounds. Drive playback from synchronized server state; avoid per-tick restarts and clean up on shutdown, removal, invalidation, and unload.
6. Verify save/reload and synchronization for every new gameplay-critical field. Define behavior for unloaded structures and broken/missing members.
7. Review automatic clutch limits and propeller overspeed behavior for duplicate damage or conflicting thresholds. Keep each consequence owned by one authoritative subsystem.
8. Improve telemetry presentation in the existing controller pages/Maintenance Hatch where it helps operations. Do not reintroduce a standalone Engine Manager or clutter the primary control page.
9. Add focused tests for calculations, transitions, persistence, and regression. Run appropriate cached/offline datagen, build, unit, and GameTests; launch only when dependencies are available without unapproved downloads.

## Constraints

- Server authority for simulation and failures; no client-only gameplay state.
- Keep dedicated-server loading safe; client audio/screen classes must remain client-only.
- Avoid per-tick scans, sounds, particles, and log spam.
- Follow `CLAUDE.md` metered-data and Git rules; no push or destructive Git action.

## Acceptance criteria

- Temperature, wear, maintenance, and failure behavior is coherent, recoverable, and persistent.
- Sounds track actual state and stop cleanly.
- GUI communicates useful state without excessive clutter.
- Existing multiblocks, drivetrain, gearboxes, optional integrations, redstone, and Create behavior pass regression checks.
- Test/launch evidence and unverified manual behavior are clearly distinguished.

## Report and stop

Update `PROGRESS.md` with feature status, balance assumptions, exact checks, launch evidence, manual checklist (start/load/overheat/service/stall/audio/clutches/propeller), and next stage. Stop after Stage 8.
