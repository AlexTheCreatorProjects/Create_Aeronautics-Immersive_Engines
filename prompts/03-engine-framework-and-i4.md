# Stage 3 — EngineController framework and first gasoline I4 engine

Read `CLAUDE.md`, `SPEC.md`, and `PROGRESS.md`. Confirm the multiblock is stable. Work only on this stage.

## Goal

Implement the shared engine runtime architecture and make the Simple 4 Stroke I4 gasoline Engine operate as the first real engine using that architecture.

## Required architecture

- Implement a shared Java `EngineController` base class/abstraction for common engine behavior.
- Specialized engine controller logic should extend or compose it cleanly.
- The registered `simple_4_stroke_i4_gasoline_engine_controller` is the controller/interaction point for this engine.
- Each engine type should be able to provide its own configuration/limits/behavior without duplicating common lifecycle and simulation logic.
- Keep multiblock validation, runtime simulation, resource storage, drivetrain output, and client GUI concerns separated.

## Tasks

1. Define clear engine states such as stopped, starting, running, stopping, stalled, and faulted. Use only states that have meaningful transitions.
2. Define and document units for RPM, torque, power, fuel, temperature, and energy. Keep formulas consistent and avoid magic constants.
3. Implement an engine tick/update model that is server-authoritative and does not perform needless work every tick when stopped or unloaded.
4. Implement gasoline storage/delivery in the agreed fuel tank component, including persistence and safe handling of invalid/empty fuel state. Do not invent compatibility with an external fluid API; inspect the selected baseline/API first and report the choice.
5. Implement the electric starter using FE through a verified NeoForge energy capability/API. It should consume energy while cranking and transition to running only when start conditions are met.
6. Provide a clean interface for mechanical starting from another engine later in the drivetrain stage. Do not fake this by changing RPM directly from a client interaction.
7. Implement I4 RPM, torque, available power, and load response with documented assumptions and conservative initial balancing values. Keep the simulation easy to tune.
8. Implement initial temperature buildup/cooling behavior and sensible shutdown/stall conditions. Full maintenance/failure complexity belongs to Stage 7.
9. Implement a practical controller GUI/screen or menu using correct NeoForge 1.21.1 client/server menu patterns. It should show relevant engine state and expose safe controls (start/stop and appropriate configuration). Validate all serverbound actions.
10. Synchronize only the state necessary for the GUI and other clients. Ensure the dedicated server does not load client-only classes.
11. Ensure an invalidated multiblock cannot continue running or output power.
12. Add tests for calculation/state-transition logic where possible. Document manual gameplay testing otherwise.

## Constraints

- Do not implement the IE-RPM graph network in this stage. Expose a clear output interface that the next stage can consume.
- Do not implement Sable thrust or the Create converter.
- Do not claim the engine is realistic; document simplifying assumptions.

## Acceptance criteria

- A formed I4 can be started with sufficient FE and gasoline.
- The engine transitions through appropriate states and stops/stalls safely when requirements fail.
- RPM/torque/power/load values are internally consistent and observable in the GUI or debug display.
- Fuel and energy are persisted and consumed server-side.
- Invalid structure stops engine output.
- Build/tests pass; GUI and runtime manual test checklist supplied.

## Report to user

Explain the engine state machine, units/formulas, energy/fuel interfaces, exact tasks/tests run, whether the client actually launched, and the in-game sequence the user should test. Clearly flag any unimplemented cooling/GUI/starting aspects. Stop after Stage 3.
