# `net.alexthecreator.immersive_engines.simulation.propeller`

## GiganticRotor

*enum* · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/propeller/GiganticRotor.java)

The rotors that can be mounted on a Gigantic Propeller (one item each). Numbers: `PropellerSpec#giganticRotor`.

<details><summary>Public members (4)</summary>

- `radiusBlocks()`
- `spec()`
- `id()` — Stable id for NBT/sync and asset names (`radius_16`).
- `byId(id)` *(static)*

</details>

## PropellerMath

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/propeller/PropellerMath.java)

Pure model of the High-Speed Large Propeller (no Minecraft or Sable classes, unit-tested). The formulas live in
`PropellerSpec` (`PropellerSpec#LARGE`); gigantic rotors are scaled from these numbers.

### Model

Fixed-pitch propeller laws (thrust and torque both scale with n², so absorbed power scales with n³):

```
T(n) = T_design · (min(n, n_cap) / n_design)²        thrust              [pN, Sable "pixel newton"]
  Q(n) = Q_design · (n / n_design)²                    shaft load torque   [N·m]
  P(n) = Q(n) · ω                                      absorbed power      [W]
  v(n) = v_design · n / n_design                       airflow             [m/s = blocks/s]
```

The propeller is a load on the IE-RPM network like any other member: the engine(s) speed it up until their torque
equals Q(n). So the available mechanical power decides the speed it settles at, and the speed decides the thrust
(static thrust grows like P^(2/3)). There is no separate "power input": power is torque × speed through the solver.

### Units and calibration (gameplay, NOT a validated aerodynamic model)

Sable measures mass in kpg (1 kpg = one default block) and force in pN; default gravity is 11 m/s², so one default
block weighs 11 pN. Aeronautics' Andesite Propeller gives 256 pN at Create's 256 RPM. The design point here
(6000 pN at 5000 RPM, absorbing ≈ 52 kW) makes one I4 at full throttle worth roughly two dozen andesite propellers
(Aeronautics' 12-sail propeller bearing gives ≈ 2.1 kpN for the same power), enough to lift several hundred default blocks. Sable reduces the applied thrust when the ship's speed along the
thrust axis approaches the airflow and with air pressure (altitude); see `BlockEntityPropeller#getScaledThrust`.

### Overspeed

Above `SAFE_RPM` the blades accumulate fatigue: dF/dt = (n / n_safe − 1) · `FATIGUE_RATE_PER_SECOND`.
Below that, the blades still wear very slowly while turning (`WEAR_LIFETIME_HOURS` of running at full safe
speed). At `FATIGUE_LIMIT` the propeller breaks. Fatigue never decays (it is permanent blade damage) and is saved.
Examples: 10 % over the limit breaks after 10 s, 20 % after 5 s, 1 % after 100 s (cumulative).

<details><summary>Public members (21)</summary>

- `SAFE_RPM` *(static)* — double: Speed above which the blades take damage, IE-RPM.
- `DESIGN_RPM` *(static)* — double
- `DESIGN_THRUST_PN` *(static)* — double
- `DESIGN_TORQUE_NM` *(static)* — double
- `DESIGN_AIRFLOW_MS` *(static)* — double
- `THRUST_RPM_CAP` *(static)* — double: Thrust stops growing above this speed (bounds the force even if an overspeeding propeller has not broken yet).
- `BEARING_FRICTION_NM` *(static)* — double: Bearing and hub friction, N·m (constant while turning).
- `INERTIA_KG_M2` *(static)* — double: Rotor inertia, kg·m².
- `ACTIVE_RPM` *(static)* — double: Below this speed the propeller counts as stopped (no thrust, no particles/forces).
- `LARGE_ROTOR_RADIUS_BLOCKS` *(static)* — double: Blade radius of the large propeller's rotor, blocks (visual; also the reference size for gigantic rotors).
- `WEAR_LIFETIME_HOURS` *(static)* — double: Normal blade wear: a propeller running continuously at `SAFE_RPM` reaches `FATIGUE_LIMIT` after this many hours of running (proportionally longer at lower speed; no wear while stopped).
- `FATIGUE_RATE_PER_SECOND` *(static)* — double
- `FATIGUE_LIMIT` *(static)* — double
- `thrustPn(rpm)` *(static)* — Thrust magnitude at this speed, pN (≥ 0).
- `shaftResistTorqueNm(rpm)` *(static)* — Total resisting torque on the shaft: aerodynamic load plus bearing friction, N·m (0 at rest).
- `loadTorqueNm(rpm)` *(static)* — Aerodynamic load torque on the shaft at this speed, N·m (≥ 0).
- `airflowMs(rpm)` *(static)* — Airflow speed through the disk at this speed, m/s (≥ 0).
- `accumulateFatigue(fatigue, rpm, dtSeconds)` *(static)* — Fatigue after spending `dtSeconds` at `rpm`.
- `fatigueColor(percent)` *(static)* — Analyzer colour for a fatigue percentage: green while young, yellow past half, red when close to breaking.
- `isBroken(fatigue)` *(static)*
- `formatForce(pn)` *(static)* — Force for players: below 1000 in pN, then kpN, then MpN (3 significant digits), e.g.

</details>

## PropellerRotor

*class* `implements RotatingMember` · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/propeller/PropellerRotor.java)

Runtime state of a propeller as a drivetrain member (pure Java, no Minecraft/Sable classes). Load torque, thrust
and fatigue follow its `PropellerSpec` (default: the large propeller). The gigantic propeller swaps the spec
when a rotor is mounted or removed (only allowed while stopped). Fatigue is accumulated per sub-step from the solved
speed, so it is independent of how often the block entity ticks.

<details><summary>Public members (19)</summary>

- `spec()`
- `setSpec(spec)` — Changes the propeller type (e.g.
- `setFatigue(fatigue)` — Sets blade fatigue (e.g.
- `rotorRpm()` — Rotor (blade) speed, RPM; equals `rpm()` unless the hub has a reduction gear.
- `fatigue()`
- `isBroken()`
- `thrustPn()`
- `airflowMs()`
- `loadTorqueNm()`
- `isSpinning()`
- `load(rpm, fatigue)` — Restores saved state (clamped).
- `inertiaKgM2()`
- `rpm()`
- `isAtRest()`
- `beginStep()`
- `driveTorqueNm(currentRpm)`
- `resistTorqueNm(currentRpm)`
- `afterSubstep(rpmAfter, dtSeconds, shaftTorqueNm)`
- `endStep(finalRpm)`

</details>

## PropellerSpec

*record* `(double designRpm, double designThrustPn, double designTorqueNm, double designAirflowMs, double safeRpm, double thrustRpmCap, double bearingFrictionNm, doubl...` · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/propeller/PropellerSpec.java)

Pure numbers of one propeller type, as seen from the **input shaft** (what the IE-RPM drivetrain turns). The
formulas are those documented in `PropellerMath`; `LARGE` is the High-Speed Large Propeller.

### Gigantic rotors (`giganticRotor`)

Scaled from the large propeller (radius `PropellerMath#LARGE_ROTOR_RADIUS_BLOCKS`) with the fixed-pitch
propeller laws T ∝ n²D⁴, Q ∝ n²D⁵ (same coefficients), s = R / R_large:

  
- The hub has a built-in reduction gear g = s^(5/3), chosen so the load torque seen at the input shaft is
      *identical* to the large propeller's at every input speed: an engine turns a gigantic rotor at the
      same input RPM and absorbs the same power. (Rotor speed = input / g: 10.1:1 for R = 16, 32:1 for R = 32.)
  
- Thrust at the same input speed (= same power) grows by s^(2/3) (×2.52 for 16 blocks, ×4 for 32), the
      momentum-theory result T ∝ (P·D)^(2/3): a bigger, slower disk moves more air more gently.
  
- Airflow (disk air speed) falls by s^(−2/3) (×0.40, ×0.25): Sable fades thrust as the ship's speed approaches
      the airflow, so gigantic rotors lift heavy, slow ships; small fast propellers suit fast ships.
  
- Rotor inertia scales with s⁴ (blade thickness not scaled), reflected through the gear: I_input = I·s⁴/g²
      = I·s^(2/3).
  
- Safe speed: the hub gearbox is rated at the same input speed as the large propeller.

Gameplay calibration derived from the large propeller, not a validated aerodynamic model.

- **@param** rotorSpeedRatio input RPM per rotor RPM (1 = direct drive)

<details><summary>Public members (9)</summary>

- `LARGE` *(static)* — PropellerSpec
- `HUB_ONLY` *(static)* — PropellerSpec: Gigantic propeller hub with no rotor mounted: no thrust; bearing friction 6 N·m, hub-gear windage 10 N·m at 5000 RPM and a light 0.1 kg·m² hub, so a free hub coasts from 5000 RPM to rest in ≈ 6 s (with 2 N·m and 0.2 k...
- `giganticRotor(radiusBlocks)` *(static)* — A gigantic rotor of `radiusBlocks`, scaled from `LARGE` (see the class comment).
- `thrustPn(rpm)` — Thrust magnitude at this input speed, pN (≥ 0).
- `loadTorqueNm(rpm)` — Aerodynamic load torque at the input shaft, N·m (≥ 0).
- `shaftResistTorqueNm(rpm)` — Load plus bearing friction, N·m (0 at rest).
- `airflowMs(rpm)` — Air speed through the disk, m/s (≥ 0).
- `accumulateFatigue(fatigue, rpm, dtSeconds)` — Fatigue after `dtSeconds` at input speed `rpm`; never decreases.
- `rotorRpm(inputRpm)` — Rotor (blade) speed for an input speed, RPM.

</details>

## Unit tests

- `PropellerMathTest`
- `PropellerSpecTest`

