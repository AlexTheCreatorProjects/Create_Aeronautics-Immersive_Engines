# `net.alexthecreator.immersive_engines.simulation.gearbox`

## ClutchCoupling

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/gearbox/ClutchCoupling.java)

Per-tick state of a gearbox's built-in clutch (pure, unit-tested). Call `update` once per tick before both
networks are stepped; apply `torqueOutNm()` as drive on the output and `torqueInNm()` as resistance on
the input. The other torques on each side are estimated from last tick's accelerations minus the clutch torque applied
then (J·a = Q_other ∓ clutch); see `GearboxMath#couplingTorqueOutNm`.

<details><summary>Public members (14)</summary>

- `setMode(mode)`
- `mode()`
- `update(ratio, inputRpm, outputRpm, jIn, jOut, dtSeconds, maxOutputRpm)`
- `heatLimitJ()` — Slip energy that seizes this clutch, J (scaled with its mode).
- `heatJ()`
- `heatFraction()` — Heat as a fraction of the seizing limit, 0..1.
- `isSeized()`
- `restoreHeat(heatJ, seized)` — Restores saved heat (after `reset`, which keeps the heat anyway).
- `torqueOutNm()` — Torque on the output side this tick, N·m (≥ 0).
- `torqueInNm()` — Reaction torque on the input side this tick, N·m (≥ 0).
- `ratio()`
- `slipLossW(inputRpm, outputRpm)` — Slip power, W (≥ 0 while transmitting).
- `state(inputRpm, outputRpm)`
- `reset(inputRpm, outputRpm)` — Clears the history (structure re-formed, speeds reset, or loaded from disk).

</details>

## ClutchMode

*enum* · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/gearbox/ClutchMode.java)

The gearbox's clutch setting, chosen by the player in the gearbox GUI. Pure.

  
- `STANDARD`: the centrifugal clutch for fast engines (the I4s): engages from
      `GearboxMath#CLUTCH_ENGAGE_RPM` input RPM, full `GearboxMath#CLUTCH_RATED_NM` N·m from
      `GearboxMath#CLUTCH_FULL_RPM`; shift points as in `GearboxMath#upshiftRpm`.
  
- `HEAVY_DUTY`: for slow engines with enormous torque (the Gigantic Marine Diesel): engages from 150 input
      RPM, 15 000 N·m from 350; the shift points are scaled to 9 % (upshift 180–495, downshift 135–405 input RPM).
      Its heat limit and cooling grow with its rating, so it takes about as much abuse relative to its size. Behind a
      fast engine it would grab at idle: use STANDARD there.

<details><summary>Public members (8)</summary>

- `engageRpm()`
- `fullRpm()`
- `ratedNm()`
- `shiftScale()` — Multiplier on the shift-point speeds.
- `heatScale()` — Multiplier on the clutch's heat limit, cooling and seized grip (its size relative to the standard clutch).
- `capacityNm(inputRpm)` — Torque the clutch can transmit, referred to the input shaft, N·m: 0 below engagement, rising to the rating.
- `next()`
- `byOrdinal(ordinal)` *(static)*

</details>

## CompoundGearSelector

*class* `implements RatioControl` · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/gearbox/CompoundGearSelector.java)

Mechanical gearbox: picks one of `GearboxMath#COMPOUND_RATIOS` with hysteresis and a dwell time.

<details><summary>Public members (7)</summary>

- `current()`
- `index()`
- `ratio()`
- `meshingStages()`
- `tick(inputRpm, outputRpm, outputTorqueNm, demand, targetRpm, mode)`
- `saveState()`
- `loadState(state)`

</details>

## CvtRatioControl

*class* `implements RatioControl` · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/gearbox/CvtRatioControl.java)

Advanced gearbox (CVT): rate-limited continuous ratio, updated every `GearboxMath#CVT_UPDATE_TICKS`.

<details><summary>Public members (5)</summary>

- `ratio()`
- `meshingStages()` — A CVT always has one variator "stage" carrying the load.
- `tick(inputRpm, outputRpm, outputTorqueNm, demand, targetRpm, mode)`
- `saveState()`
- `loadState(state)`

</details>

## GearboxKind

*enum* · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/gearbox/GearboxKind.java)

The two gearbox multiblocks. Both are horizontal boxes 3 high and 3 deep; the controller sits in the middle of one
long side face, and input/output are the centres of the two end faces: input on the controller's left, output on
its right (as seen by a player looking at the controller's front).

<details><summary>Public members (3)</summary>

- `halfLength()`
- `length()`
- `newRatioControl()`

</details>

## GearboxMath

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/gearbox/GearboxMath.java)

Pure gearbox mathematics (unit-tested). Rotation direction is not modelled, so every quantity is a magnitude.

### Convention

**Ratio r = output speed / input speed** (r > 1 = overdrive/speeds up, r < 1 = reduction). For a gear pair
r = driver teeth / driven teeth. Units: RPM (IE-RPM), NÂ·m, W.

  
- speed: n_out = r Â· n_in
  
- torque: Ï_out = (Ï_in â Ï_loss) / r
  
- power: P_out = P_in â P_loss, with P_loss = Ï_loss Â· Ï_in â¥ 0

Input and output are **separate drivetrain networks** joined by the gearbox's built-in clutch (below), so
changing the ratio never rebuilds a network or redistributes momentum. `lossTorqueNm` is a resisting torque
on the input shaft.

### Built-in clutch: centrifugal, with freewheel

Each tick the gearbox computes one torque Ï_out on the output (and rÂ·Ï_out resisting on the input):

  
- **Freewheel:** it only ever drives the output. If the output turns faster than r Â· input (engine slowing
      down or stopped, ratio lowered), Ï = 0 and the sides spin independently: a propeller coasts on its own and never
      keeps the engine turning.
  
- **Centrifugal capacity:** at most `clutchCapacityNm` on the input â 0 below
      `CLUTCH_ENGAGE_RPM` input RPM, rising linearly to `CLUTCH_RATED_NM` NÂ·m at
      `CLUTCH_FULL_RPM`. An idling engine is not stalled by a heavy load; while the clutch slips the engine
      speeds the load up gradually.
  
- **Speed governor:** if r Â· n_in exceeds the limit (`guardRpm`: target for the CVT,
      `OVERSPEED_GUARD` Ã target for the mechanical gearbox), the clutch slips just enough to hold the output
      at the limit (load feed-forward + proportional correction) instead of switching off and on.
  
- **Heat:** slip power heats the clutch (`CLUTCH_HEAT_LIMIT_J`, cooling `CLUTCH_COOLING_W` W
      + `CLUTCH_COOLING_PER_SECOND` of the heat per second). Overheated, it **seizes**: it grips with
      `CLUTCH_SEIZED_NM` N·m at any speed and no longer governs, so an overload drags the engine down and can
      stall it, until the clutch has cooled to `CLUTCH_RELEASE_FRACTION` of the limit. A slipping clutch
      protects the engine only for a while.
  
- **Lock:** below capacity, the torque that keeps both sides at n_out = r Â· n_in (`couplingTorqueOutNm`),
      from the other torques acting on each side (estimated from last tick) plus a correction of half the slip per tick.

Slip dissipates power (Ï_out Â· (rÂ·Ï_in â Ï_out) â¥ 0); the clutch never creates any.

### Loss model (choice and limits)

Per *meshing* stage a speed-dependent spin loss Ï = `SPIN_LOSS_NM` NÂ·m + `SPIN_LOSS_NM_PER_KRPM`
NÂ·m per 1000 input RPM (bearing drag + oil churning). A locked (direct) stage meshes no teeth and loses nothing. At
the I4's full-load speed (â 5250 RPM) that is â 0.7 kW per stage, â 1.2 % of its â 60 kW. Real mesh friction also
grows with transmitted torque; that part is **not** modelled because the rigid-group solver does not know which
members are downstream of a gearbox (the loss is the same at no load and full load). The loss is applied on the
input side, so it always removes power.

### Mechanical gearbox: compound two-stage selection

Two stages in series, each choosing one of `STAGE_PAIRS` (or direct drive). The compound ratio set is the
de-duplicated products, built once (`COMPOUND_RATIOS`); selection is a scan of that list (tens of entries),
so compound gearing is not computationally expensive. The best ratio minimises |ln(r / r_desired)|, ties going to
fewer meshing stages (less loss). A shift needs an improvement of more than `SHIFT_HYSTERESIS` (log units)
and at least `SHIFT_DWELL_TICKS` since the previous shift (no hunting when engine speed reacts to the shift).

### Advanced gearbox: CVT

Continuous ratio in [`CVT_MIN_RATIO`, `CVT_MAX_RATIO`], moved towards the desired ratio by at most
`CVT_MAX_STEP` (log units) every `CVT_UPDATE_TICKS` tick(s), deadband `CVT_DEADBAND`. Loss equal to one
meshing stage (no extra operating loss; its only penalty is the crafting cost).

### Edge cases

  
- Target clamped to [0, `MAX_TARGET_RPM`]. **Target 0 = neutral**: the clutch never drives (the
      limit is 0); the lowest ratio is selected.
  
- Governor: the mechanical gearbox's closest ratio is well within its limit, so there it only acts in transients
      (engine revving faster than the ratio follows) and protects e.g. propellers.
  
- Unreachable target: the closest end of the ratio range is used (saturation). If that is still too fast (CVT
      at 0.25 with a fast engine), the governor holds the target by slipping; the slip shows as clutch loss.
  
- Input below `MIN_INPUT_RPM` (stopped/idle drivetrain): the current ratio is held, nothing shifts.
  
- Zero input: the clutch is open (below its engagement speed), the output freewheels.

<details><summary>Public members (54)</summary>

- `MIN_INPUT_RPM` *(static)* — double
- `MAX_TARGET_RPM` *(static)* — int
- `SPIN_LOSS_NM` *(static)* — double
- `SPIN_LOSS_NM_PER_KRPM` *(static)* — double
- `SHIFT_HYSTERESIS` *(static)* — double: Minimum improvement in |ln(r/desired)| for a shift (â 4 %).
- `SHIFT_DWELL_TICKS` *(static)* — int
- `CLUTCH_ENGAGE_RPM` *(static)* — double
- `CLUTCH_FULL_RPM` *(static)* — double
- `CLUTCH_RATED_NM` *(static)* — double
- `CLUTCH_HEAT_LIMIT_J` *(static)* — double: Clutch heat (see `ClutchCoupling`): slip energy that seizes the clutch, J.
- `CLUTCH_COOLING_W` *(static)* — double: Cooling: constant part, W, plus `CLUTCH_COOLING_PER_SECOND` of the stored heat per second.
- `CLUTCH_COOLING_PER_SECOND` *(static)* — double
- `CLUTCH_RELEASE_FRACTION` *(static)* — double: A seized clutch frees itself once it has cooled to this fraction of the limit.
- `CLUTCH_SEIZED_NM` *(static)* — double: A seized clutch transmits up to this (input side) at any speed: in practice rigid, so the load reaches the engine.
- `LOCK_GAIN` *(static)* — double: Fraction of the current slip removed per tick by the lock torque.
- `FREEWHEEL_TOLERANCE_RPM` *(static)* — double: Output overrun (RPM) treated as "locked" rather than freewheeling (numerical tolerance).
- `CVT_MIN_RATIO` *(static)* — double
- `CVT_MAX_RATIO` *(static)* — double
- `CVT_MAX_STEP` *(static)* — double: Per update, log units: â 2.7Ã per second.
- `CVT_DEADBAND` *(static)* — double
- `CVT_UPDATE_TICKS` *(static)* — int
- `UPSHIFT_RPM_IDLE` *(static)* — double: Shift points on the input (engine) speed, like an automatic gearbox with kickdown: the ratio only goes up while the input turns at least the upshift speed; below the downshift speed it goes down to the ratio that woul...
- `UPSHIFT_RPM_FULL` *(static)* — double
- `DOWNSHIFT_RPM_IDLE` *(static)* — double
- `DOWNSHIFT_RPM_FULL` *(static)* — double
- `upshiftRpm(demand)` *(static)* — Upshift speed for a power demand 0..1 (`NaN`: no engine on the input, 0 = no shift point).
- `upshiftRpm(demand, mode)` *(static)* — As above, scaled for the clutch mode (`ClutchMode#shiftScale`).
- `downshiftRpm(demand)` *(static)* — Downshift speed for a power demand 0..1 (`NaN`: no engine on the input, 0 = no shift point).
- `downshiftRpm(demand, mode)` *(static)* — As above, scaled for the clutch mode (`ClutchMode#shiftScale`).
- `UPSHIFT_CLUTCH_LOAD` *(static)* — double: Upshifts load the clutch (input side) to at most this fraction of `CLUTCH_RATED_NM` at the current output torque.
- `OVERSPEED_GUARD` *(static)* — double: Mechanical gearbox: the clutch holds the output at most at this multiple of the target (see `guardRpm`).
- `DIRECT` *(static)* — GearPair
- `STAGE_PAIRS` *(static)* — List<GearPair>: Choices per stage, index = stage selector value.
- `COMPOUND_RATIOS` *(static)* — List<CompoundRatio>: Every distinct compound ratio, ascending.
- `directIndex()` *(static)* — Index of the 1:1 (both stages direct) ratio.
- `clampTarget(targetRpm)` *(static)*
- `bestCompoundIndex(inputRpm, targetRpm)` *(static)* — Best compound ratio for the target, ignoring hysteresis.
- `desiredRatio(currentRatio, inputRpm, outputRpm, outputTorqueNm, demand, targetRpm)` *(static)* — Ratio the gearbox aims for: target / input, limited by the shift points: with a slipping clutch at most output / input; upshifts only above `upshiftRpm` and at most to output / `downshiftRpm`; below `downshiftRpm` at ...
- `desiredRatio(currentRatio, inputRpm, outputRpm, outputTorqueNm, demand, targetRpm, mode)` *(static)* — As above for a clutch mode (its capacity and shift points).
- `isClutchSaturated(ratio, inputRpm, outputRpm, outputTorqueNm)` *(static)* — Whether the clutch slips because it cannot carry more (open below its engagement speed, or transmitting its full centrifugal capacity) while the output lags behind ratio × input.
- `isClutchSaturated(ratio, inputRpm, outputRpm, outputTorqueNm, mode)` *(static)* — As above for a clutch mode.
- `SATURATED_LOAD` *(static)* — double: Fraction of the clutch capacity that counts as saturated (`isClutchSaturated`).
- `selectCompoundIndex(inputRpm, outputRpm, outputTorqueNm, demand, targetRpm, currentIndex)` *(static)* — Shift decision of the mechanical gearbox with shift points (`desiredRatio`) and hysteresis (dwell time is handled by the caller): returns the new index, possibly `currentIndex`.
- `selectCompoundIndex(inputRpm, outputRpm, outputTorqueNm, demand, targetRpm, currentIndex, mode)` *(static)* — As above for a clutch mode.
- `selectCompoundIndex(inputRpm, targetRpm, currentIndex)` *(static)* — Shift decision with hysteresis (dwell time is handled by the caller): returns the new index, possibly `currentIndex`.
- `nextCvtRatio(currentRatio, inputRpm, outputRpm, outputTorqueNm, demand, targetRpm)` *(static)* — CVT: next ratio from the current one (see class doc and `desiredRatio`).
- `nextCvtRatio(currentRatio, inputRpm, outputRpm, outputTorqueNm, demand, targetRpm, mode)` *(static)* — As above for a clutch mode.
- `clampCvt(ratio)` *(static)*
- `guardRpm(targetRpm)` *(static)* — Mechanical limit: `OVERSPEED_GUARD` Ã target; 0 for target 0 (neutral).
- `guardRpm(kind, targetRpm)` *(static)* — Output speed limit held by the clutch.
- `clutchCapacityNm(inputRpm)` *(static)* — Torque the centrifugal clutch can transmit, referred to the input shaft, NÂ·m.
- `couplingTorqueOutNm(ratio, inputRpm, outputRpm, jIn, jOut, qInOther, qOutOther, dtSeconds, maxOutputRpm)` *(static)* — Torque on the output for the next tick, NÂ·m, in [0, capacity / r].
- `couplingTorqueOutNm(ratio, inputRpm, outputRpm, jIn, jOut, qInOther, qOutOther, dtSeconds, maxOutputRpm, capacityInNm)` *(static)* — As above with an explicit clutch capacity (input side, N·m), e.g.
- `lossTorqueNm(meshingStages, inputRpm)` *(static)* — Spin loss on the input shaft, NÂ·m (â¥ 0).

</details>

## RatioControl

*interface* `permits CompoundGearSelector, CvtRatioControl` · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/gearbox/RatioControl.java)

Ratio state machine of one gearbox, stepped once per server tick. Pure.

## Unit tests

- `ClutchCouplingTest`
- `ClutchModeTest` — The gearbox clutch modes.
- `GearboxMathTest`

