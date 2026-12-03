# Stage 6 — Sable/Aeronautics large propeller physics integration

Read `CLAUDE.md`, `SPEC.md`, `PROGRESS.md`, this prompt, and the current source. Work only on this stage.

## Goal

Make the existing High-Speed Large Propeller produce real thrust on an Aeronautics ship/sublevel through the actual Sable/Aeronautics API used by this project. Preserve the existing IE-RPM drivetrain and establish whether formed engines and their state survive ship assembly.

## Mandatory investigation before implementation

1. Inspect exact project dependency declarations and cached/resolved artifacts. Do not rely on version notes alone. Keep Minecraft 1.21.1, NeoForge 21.1.x, Java 21, and Create 6.0.10 unless compatibility evidence and user discussion justify a change.
2. Verify Sable/Aeronautics types, method signatures, threading, lifecycle, force units, and server authority against the exact artifact sources or source JARs. Treat the attached research in `PROGRESS.md` and examples such as Simulated-Project/Create Simple Thrusters as leads, not proof.
3. Determine how blocks and block entities are moved during assembly, whether engine state/NBT survives, and whether current removal hooks invalidate formation/network state during the move.
4. If required artifacts are not cached, follow `CLAUDE.md`'s metered-data rule: stop before downloading and ask for approval, describing what is needed and the alternative. Do not begin dependent implementation while blocked.
5. If no stable public API can safely apply ship force, stop and report the blocker and options. Do not fake thrust or use unsupported reflection.

## Tasks after verification

1. Add only the smallest required optional/required dependency arrangement, with exact versions and a clear runtime setup. Keep Sable-specific code behind a small adapter.
2. Connect the propeller to the IE-RPM network and obtain available shaft speed and mechanical power/load safely.
3. Define and document a bounded thrust model from RPM and available power, including units, orientation, limits, and assumptions. Do not claim aerodynamic accuracy without validation.
4. Apply force to the correct ship/sublevel using verified APIs. Keep gameplay decisions server-authoritative and safe for dedicated servers and multiplayer.
5. Define safe RPM and persistent overspeed damage. At the threshold, atomically replace the propeller with `large_propeller_mount`, with no break animation and no duplicate drops/replacements.
6. Handle assembly, disassembly, save/reload, chunk unload, and invalidation without leaving ghost members or losing engine state. If preserving an engine during assembly requires broad architectural changes, stop and report before taking that risk.
7. Add focused unit/GameTests for pure calculations, lifecycle, and replacement. Run relevant cached/offline checks; do not trigger downloads without approval.
8. If feasible with available runtime setup, test on an actual Aeronautics ship/sublevel. Clearly distinguish automated tests, client launch, and actual in-game ship verification.

## Constraints

- No entity-velocity shortcut, client-only force, guessed API, or reflection hack.
- No rotation-direction simulation; IE-RPM remains a magnitude.
- Do not alter unrelated engine/network/Create behavior.
- Keep Ponder scenes out of scope. The user will create engine scenes from scratch; this stage may only preserve/register existing Ponder infrastructure if necessary.
- Follow `CLAUDE.md` for Git inspection, no destructive Git commands, no push, and safe local commits only after reviewing changes and results.

## Acceptance criteria

- Exact API and dependency versions are verified and recorded.
- Real force reaches the correct ship physics body and responds to the documented RPM/power model and orientation.
- Assembly and teardown do not corrupt engine state or leave stale network members; limitations are explicitly identified.
- Overspeed persists as needed and performs one abrupt server-side replacement.
- Focused checks pass, and an actual ship test is either completed with evidence or plainly marked unverified with precise manual steps.

## Report and stop

Update `PROGRESS.md` with implementation state, exact checks/results, blockers, and the next stage. Report API classes/methods, versions, force model, whether an actual ship was tested, whether the client launched, and manual checks. Stop after Stage 6.
