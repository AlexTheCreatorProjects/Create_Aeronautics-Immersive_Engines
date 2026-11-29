# Stage 6 — Sable/Aeronautics large propeller physics integration

Read `CLAUDE.md`, `SPEC.md`, and `PROGRESS.md`. Work only on this stage.

## Goal

Make High-Speed Large Propeller generate real thrust on an Aeronautics ship/sublevel using the actual Sable/Aeronautics physics API for the resolved target versions.

## Exact content

- `high_speed_large_propeller` — High-Speed Large Propeller
- `large_propeller_mount` — Large Propeller Mount

When the propeller fails from overspeed, it must break abruptly with no break animation and be replaced by `large_propeller_mount`.

## Mandatory API investigation before implementation

1. Inspect the exact Aeronautics and Sable artifacts/versions resolved by this project.
2. Read their source code, source JARs, Javadocs, and relevant sample/reference implementations. Use the supplied Simulated-Project and Create Simple Thrusters repositories as leads, then verify against the exact dependency version.
3. Identify how a block/entity is associated with the correct ship/sublevel and how forces/torque are applied to its physics body.
4. Check threading, server-authority, lifecycle, chunk/unload, and multiplayer requirements.
5. Do not assume class names or methods mentioned in old notes exist. Do not guess an API such as `BlockEntitySubLevelPropellerActor` or `BlockEntityPropeller`; verify actual classes and signatures.
6. If no stable public API exists for the needed operation, stop and report the blocker and the safest options. Do not fake thrust through visual movement or unsupported reflection hacks.

## Tasks after API verification

1. Implement a small Aeronautics integration adapter so engine/network classes do not depend on scattered Sable internals.
2. Connect the propeller to the IE-RPM network and read available RPM and mechanical power/load safely.
3. Convert RPM and available power into a documented thrust model with explicit limits. Avoid claiming real aerodynamic accuracy unless validated.
4. Apply thrust to the correct ship/sublevel physics body using the verified API. Ensure direction/orientation is correct for all supported block orientations.
5. Define safe maximum RPM and accumulated overspeed damage. Damage should increase predictably when over the safe limit and reset/decay only if the design explicitly specifies it.
6. When the failure threshold is reached, make the server perform one atomic break/replacement operation: remove the propeller and place `large_propeller_mount`, with no break animation. Avoid duplicate replacements, item duplication, or client/server disagreement.
7. Persist any damage state required across saves/reloads and synchronize only what clients need.
8. Test a propeller on an actual Aeronautics ship/sublevel. Verify thrust direction, response to RPM/power, and the break behavior.

## Constraints

- No fake thrust via entity velocity, client-only force, or ordinary world motion.
- No unsupported reflection hacks or guessed API calls.
- No break animation for the specified propeller failure.
- Do not bypass the high-speed network or Create converter architecture.

## Acceptance criteria

- Verified Sable/Aeronautics API applies real force to the correct ship/sublevel.
- Thrust responds to IE-RPM and available power in the documented manner.
- Orientation and server authority are correct.
- Overspeed damage persists as needed and causes a single abrupt replacement with Large Propeller Mount.
- Runtime test evidence is provided. If a true ship test cannot be run, state that clearly and give the user exact in-game tests.

## Report to user

Name the exact dependency versions and API classes/methods actually used, explain the thrust/damage model, say whether you tested on a real Aeronautics ship, state whether the client launched, and list manual tests. Stop after Stage 6.
