# Stage 11 — Gigantic Propeller Assembly feasibility

Read `CLAUDE.md`, `SPEC.md`, `PROGRESS.md`, this prompt, and current drivetrain/Aeronautics implementation. Work only on this stage.

## Goal

Assess and prototype whether a 3×3×3 or 3×3×4 Gigantic Propeller Assembly can accept IE-RPM on one side and drive a virtual propeller with a possible 32-block radius through the verified Sable/Aeronautics physics path.

## Tasks

1. Verify current IE-RPM power/load interfaces, propeller implementation from Stage 6, Sable/Aeronautics exact APIs, force limits/units, and sublevel performance constraints.
2. Evaluate both 3×3×3 and 3×3×4 footprints and define the single input face, controller/service access, placement orientation, and relationship to the existing small propeller.
3. Determine whether a 32-block-radius virtual propeller is technically meaningful and safe: force application point, torque/reaction behavior, ship mass response, collision/visual representation, chunk/sublevel boundaries, load/performance cost, multiplayer and server authority.
4. Define a bounded RPM/torque/power/thrust model only if supported by evidence. Do not promise 32-block effective radius or thrust without a working prototype and measured/observable behavior.
5. Implement a small isolated prototype only if the API and performance path are credible. If not, stop at feasibility and report why with safer alternatives.
6. Add focused calculation/lifecycle tests where applicable and perform an actual ship test only if runtime dependencies are available under the project's data-download rules.

## Constraints

- Do not fake propulsion with ordinary entities or client visuals.
- Do not bypass IE-RPM or apply force from the client.
- No performance-heavy per-block simulation over a 32-block region without evidence it is necessary and acceptable.
- No promise of target radius/thrust before prototype validation.
- Follow `CLAUDE.md` network/download and Git safety rules.

## Acceptance criteria

- A documented go/no-go recommendation compares the two assembly sizes and evaluates the radius claim.
- Any prototype receives real server-side force on the correct ship body and is isolated from existing propeller behavior.
- Exact checks and missing runtime validation are stated plainly.

## Report and stop

Update `PROGRESS.md` with feasibility, evidence, prototype results, risks, and the recommended next step. Stop after Stage 11.
