# Stage 7 — Gearboxes, ports, configuration, and compatibility

Read `CLAUDE.md`, `SPEC.md`, `PROGRESS.md`, this prompt, and current source. Work only on this stage. Stage 6 is a prerequisite for ship-facing integrations; if it is incomplete, inspect and report the dependency without silently implementing Stage 6.

## Goal

Extend the established IE-RPM system with user-requested gearbox and port behavior, configuration, optional ComputerCraft support, registry-class cleanup, and verified gasoline-tag behavior.

## Tasks

1. **Mechanical gearbox:** design a 3×3×5 multiblock. Input and output occupy opposite 3×3 end faces; its dedicated controller is on a 3×5 side face. The user enters a target RPM and the gearbox automatically selects from a defined set of available internal ratios to approach it. Internal cogs are theoretical and never rendered. Validate controller placement/orientation and preserve constituent-block behavior consistently with the current multiblock framework.
2. Model speed, torque, and power consistently across the ratio. State the sign/magnitude convention (rotation direction remains out of scope), units, rounding, saturation, and behavior when the target is unreachable or input is zero. Investigate compound two-stage gearing for precision and computational cost; do not assume it is expensive. Add tests for ratio selection, compound ratios, and conservation/efficiency assumptions. Choose and document a defensible mechanical-loss model rather than silently creating or destroying power.
3. **Advanced gearbox:** a smaller CVT with finer target tracking. Its distinguishing penalty is higher crafting cost only; do not add extra operating loss or other gameplay penalty. Share drivetrain integration where useful, but do not force identical internals or abstractions that obscure the different mechanisms.
4. **Engine telemetry:** do not add a standalone Advanced Engine Manager item/block/port. Put useful stable telemetry on a second engine-controller GUI page and/or Maintenance Hatch, choosing the least cluttered fit to the existing menus. Keep diagnostics distinct from live control.
5. **Redstone Control Port:** add selectable start/stop and throttle submodes driven by redstone power. Define edge/level behavior, signal mapping, persistence, synchronization, invalid-structure behavior, and interaction with GUI/player controls. Avoid repeated start/stop spam while signal remains steady.
6. **Redstone output modes:** expose a bounded set of useful engine/network telemetry (for example running state and RPM/load bands) as redstone output. Define update cadence and avoid neighbor-notification loops.
7. **ComputerCraft:** investigate the exact compatible CC:Tweaked API/version and optional dependency mechanism. Implement a small optional adapter only if the API is verified and CC absence leaves the mod loadable. Otherwise report a concrete compatibility plan and blocker; do not guess APIs or add a mandatory dependency.
8. **Configuration and validation:** add independent options for disabling selected recipes (including the analyzer recipe) and for periodic network validation and engine-structure validation backstop checks. Event-driven invalidation must remain active. A disabled periodic check must not disable correctness on known block/connection changes. Document defaults, semantics, and safe recovery behavior.
9. **Gasoline tag:** inspect current engine fuel checks and data tags. Ensure engines accept the project gasoline tag rather than hardcoded fluid identity; verify datapack extension and tests with a second tagged fluid if the existing architecture permits it.
10. Remove the standalone I4 engine item while preserving the engine controller and any deliberate guide/recipe function. Do not remove the controller or break existing worlds without documenting migration.
11. Rename registration classes to `IEBlocks`, `IEItems`, etc. where this improves clarity. Preserve all registry IDs, saved data compatibility, and public behavior; update every reference mechanically and review for accidental renames of IDs.
12. Ponder: infrastructure only. Confirm the engine item/registration can support later scenes and document the relevant entry points. Do not author scenes, examples, structure scenes, or Ponder content; the user will attempt those from scratch.
13. Choose focused automated tests and run relevant datagen/build/unit/GameTests with cached dependencies. Keep manual in-game checks separate. Follow `CLAUDE.md` Git safety and metered-download rules; do not push.

## Constraints

- Preserve target game/loader/Java/Create versions and current event-driven invalidation.
- Keep optional integrations optional and isolated.
- Never change registry IDs as part of class renaming.
- No visual internal gears, standalone engine manager, or Ponder scenes.
- Avoid recipe disabling approaches that leave invalid recipe references or damage unrelated datapacks; explain the selected mechanism.

## Acceptance criteria

- Both gearboxes form at their documented dimensions/orientations and meet their distinct ratio-selection behavior.
- Ratio math and tests show internally consistent speed/torque/power behavior.
- Redstone modes and telemetry work without client authority or notification loops.
- Optional CC absence is safe; recipe and periodic-check settings are independent and tested.
- Gasoline uses a tag; the I4 item is removed while controller remains; registry IDs are unchanged.
- No Ponder scenes were authored. Existing systems pass relevant regression checks.

## Report and stop

Update `PROGRESS.md` with exact behavior, configuration defaults, optional API/version findings, commands and results, manual checks, and next stage. Stop after Stage 7.
