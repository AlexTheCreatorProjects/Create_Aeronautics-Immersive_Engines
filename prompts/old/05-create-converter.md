# Stage 5 — High-Speed Converter and Create interoperability

Read `CLAUDE.md`, `SPEC.md`, and `PROGRESS.md`. Work only on this stage.

## Goal

Make the registered High-Speed Converter the explicit and only intended bridge between the addon-owned IE-RPM network and Create's rotational network.

## Critical compatibility rule

Inspect the exact Create version resolved for this Minecraft 1.21.1 / NeoForge project. Verify its actual kinetic block/entity, rotational speed, stress impact, capacity, and connection APIs from sources/Javadocs/source JARs. Do not rely on old Create examples or guessed method/class names.

## Tasks

1. Confirm the exact Create and Create Aeronautics dependency versions and ensure the versions are compatible with the target loader/game.
2. Verify whether Create is already provided transitively by Aeronautics or needs an explicit dependency declaration. Use correct Gradle scopes and mod metadata dependency constraints.
3. Implement a clean adapter/boundary between IE-RPM and Create rotation. Do not make the custom network depend on Create internals.
4. Define and document the conversion relationship between IE-RPM, Create RPM, torque, available power, ratio, and losses. Preserve power/energy consistency to the extent of the simulation model.
5. Respect Create's supported speed limits and stress/load behavior. Do not change global Create configuration, bypass safety checks, or force Create to exceed its normal maximum speed.
6. Make converter connection direction/ratio/configuration clear and persist/synchronize it safely.
7. Handle stopped, overloaded, disconnected, and invalid input states without leaving ghost kinetic networks or stale stress values.
8. Verify behavior in a real Create test setup where possible. A successful compile alone is not proof of kinetic interoperability.
9. Keep any Create-only references isolated so server/common code and optional dependencies behave correctly. If Create is a required dependency for this addon, express that requirement honestly in metadata.

## Constraints

- Do not modify Create's global speed cap.
- Do not expose IE-RPM shafts as ordinary Create shafts.
- Do not implement or claim Powergrid integration unless its separate optional API has been verified and is in scope.

## Acceptance criteria

- The converter is the controlled bridge between the two distinct networks.
- RPM/power conversion and constraints are documented.
- Create's maximum supported speed and stress behavior are respected.
- Disconnecting/removing the converter cleanly removes the bridge.
- Build succeeds and runtime tests are reported honestly. If Create cannot be launched in the test environment, give the user a precise manual test checklist.

## Report to user

State exact Create/Aeronautics versions, source/API evidence used, conversion formula, stress/load handling, exact tests, whether a client with Create actually launched, and what the user must test. Stop after Stage 5.
