# Stage 4 — Standalone IE-RPM high-speed drivetrain network

Read `CLAUDE.md`, `SPEC.md`, and `PROGRESS.md`. Confirm the engine exposes a stable output interface. Work only on this stage.

## Goal

Implement the addon-owned high-speed network using IE-RPM. This network must be fully separate from Create's kinetic network.

## Required components

- `high_speed_shaft` — High-Speed Shaft: simple straight box/shaft, no rotation animation required, connects only through opposite faces along its axis.
- `high_speed_gearbox` — High-Speed Gearbox: can route/take connections on all six sides and applies a documented ratio/load relationship.
- `high_speed_clutch` — High-Speed Clutch: manual connect/disconnect.
- `high_speed_automatic_clutch` — High-Speed Automatic Clutch: disconnects when configured RPM threshold is exceeded.
- `high_speed_converter` is registered already, but Create conversion behavior belongs to Stage 5.

## Tasks

1. Research and design a network graph/topology representation suitable for NeoForge 1.21.1. Explain how connection discovery, caching, invalidation, chunk loading, and persistence work.
2. Define IE-RPM, torque, power, load, and ratio semantics precisely. Approximately 10,000 IE-RPM is the intended upper operating range, but component-specific safe limits should be explicit.
3. Implement server-authoritative propagation/simulation for RPM and mechanical capacity. Define how multiple sources, consumers, conflicting speeds, disconnected paths, and overloaded networks behave. Do not silently average incompatible sources.
4. Implement the High-Speed Shaft's opposite-face-only connection rules.
5. Implement the Gearbox's six-sided routing and its ratio/load behavior. Keep its connection topology deterministic.
6. Implement manual clutch state and safe switching behavior.
7. Implement the automatic clutch threshold, persistence/configuration, and reconnect behavior with hysteresis or another documented anti-chatter approach.
8. Connect the I4 engine's output interface to this network without coupling the core engine classes directly to block-specific implementation details.
9. Avoid a full-world scan every tick. Cache topology and invalidate it on block changes, chunk events, and clutch state changes.
10. Add focused unit/integration tests for ratio calculations, topology, and clutch transitions where possible.
11. Add debugging/diagnostic information suitable for development without spamming logs or exposing expensive per-tick data in production.

## Constraints

- Do not connect this network directly to Create's kinetic network in this stage.
- Do not implement propeller thrust.
- Do not invent client-side physics or claim performance characteristics without measurement.

## Acceptance criteria

- Network paths connect only through valid ports/faces.
- Gearbox routing and ratios are deterministic and documented.
- Manual and automatic clutches correctly disconnect/reconnect.
- Engine output propagates through the custom network with consistent units and load handling.
- Block changes/chunk transitions do not leave stale network paths.
- Build/tests pass and performance caveats are documented.

## Report to user

Describe the network model, connection rules, ratio/load equations, chunk/invalidation strategy, exact validation performed, whether the client launched, and a practical test layout to build in-game. Stop after Stage 4.
