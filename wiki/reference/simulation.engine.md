# `net.alexthecreator.immersive_engines.simulation.engine`

## CompressionIgnitionEngineController

*class* `extends EngineController` · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/engine/CompressionIgnitionEngineController.java)

Diesel (compression-ignition) engine. Differences from `SparkIgnitionEngineController`, all in its
`EngineDefinition` except the governor:

  
- No throttle plate (`throttleFlowRpm = 0`): the lever sets the injected fuel quantity, torque follows it
      directly, and the (small) pumping loss does not depend on it, so it brakes little when the fuel is cut.
  
- All-speed governor (this class): the lever sets a target speed between idle and the start of the limiter band;
      the injection pump gives `idleBaseThrottle` at the target plus `idleGovernorGain` per unit of
      relative under-speed, up to full fuel. Unloaded it settles just below the target; loaded it holds the speed and
      gives full fuel when the load is more than it can carry (then it lugs down like any engine).
  
- Ignites by compression: fires from `minFiringRpm` on, without a spark, but only once cranking has heated
      the cylinders (`ignitionDelayTicks`): 3 s at 20 °C, 5 s at 0 °C, 7 s in frost, ½ s warm.

The player's lever (`throttle()`) stays the power demand the drivetrain sees (automatic gearboxes).

<details><summary>Public members (6)</summary>

- `COLD_IGNITION_TICKS` *(static)* — int: Cranking ticks before the first firing at 20 °C.
- `WARM_IGNITION_TICKS` *(static)* — int: ...
- `FROST_IGNITION_TICKS` *(static)* — int: ...
- `ignitionDelayTicksFor(temperatureC)` — This engine's cranking ticks before the first firing at `temperatureC`.
- `ignitionDelayTicks(temperatureC)` *(static)* — Cranking ticks before the first firing (longer in the cold): `WARM_IGNITION_TICKS` from 70 °C, `COLD_IGNITION_TICKS` at 20 °C, then 2 more per K colder, at most `FROST_IGNITION_TICKS` (−20 °C).
- `governedRpm()` — Lever → governed speed: idle at 0, the start of the limiter band at 1.

</details>

## ElectricMotorController

*class* `extends EngineController` · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/engine/ElectricMotorController.java)

Electric motor. Uses the shared engine model with a definition shaped like a motor: full torque from
standstill falling with speed (peak torque at 0 RPM), no idle governor (lever 0 = no torque), never stalls (stall speed
0), no starter (on at once). Its "fuel" is energy: the engine type turns each fuel unit into FE from the energy buffer,
so the definition's BSFC sets FE per shaft energy. An empty buffer only pauses it (notice "not enough energy").

## EngineController

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/engine/EngineController.java)

Shared engine runtime: lifecycle/state machine, crankshaft dynamics, starter, fuel use and temperature.
Pure Java (no Minecraft types) so it can be unit-tested; the controller block entity owns an instance, feeds it an
`EngineEnvironment` each server tick and persists/syncs its `Snapshot`.

Engine types differ through their `EngineDefinition` (limits/tuning) and by subclassing for genuinely
different behavior (e.g. ignition rules). Multiblock validation, storage, GUI and drivetrain are outside this class.

### Model (simplified — not a realistic engine simulation)

  
- Crank dynamics: J·dω/dt = τ_combustion + τ_starter + τ_external − τ_friction − τ_pumping − τ_load
      (τ_pumping = closed-throttle engine braking, see `EngineDefinition#pumpingTorque`), explicit Euler with
      `SUBSTEPS` sub-steps per tick; ω never goes below 0.
  
- τ_combustion = throttle_eff · T_peak · curve(rpm) while combustion is allowed, the engine is fueled and
      ignition is possible. throttle_eff = max(player throttle, idle governor) × soft limiter factor
      (fades to 0 over the last limiterBandRpm below redline, so the engine settles instead of bouncing).
  
- Fuel: BSFC × combustion work / density, accumulated fractionally and drained as whole mB.
  
- Temperature: C·dT/dt = k_heat · P_combustion + P_wear_friction − k_cool · f_flow(rpm) · (T − T_ambient), where
      f_flow = `STOPPED_COOLING_FRACTION` at rest rising to 1 at idle speed (the crank-driven pump and fan move
      coolant and air only while turning) and P_wear_friction is the extra friction work of a worn engine.
  
- Wear and oil: `EngineMaintenance` (condition and oil life; torque/friction effects; seizure).
  
- The electric starter draws a fixed FE/tick and only produces torque in a tick where the full amount was
      available.

<details><summary>Public members (49)</summary>

- `SUBSTEPS` *(static)* — int
- `STOPPED_COOLING_FRACTION` *(static)* — double: Cooling flow factor with the crank at rest (natural convection only).
- `AIR_PER_FUEL` *(static)* — double: Intake air per fuel and exhaust per fuel (mB per mL), and this engine's gain from a full air supply.
- `EXHAUST_PER_FUEL` *(static)* — double
- `requestStart(env)` — Request a start.
- `requestStop()`
- `setUpgrades(upgrades)` — Installed upgrades (see `EngineUpgrades`); the block entity sets this whenever its upgrade slots change.
- `upgrades()`
- `setThrottle(throttle)`
- `onStructureLost()` — The multiblock became invalid: output must stop immediately.
- `changeOil()` — Fresh oil.
- `repair(amount)` — Repairs worn parts by `amount` of condition.
- `mostWornPart()` — The part in the worst condition.
- `hasPart(part)` — Whether this engine has the part: no fuel system on an electric motor, no starter without one.
- `hasDeposits()` — Whether exhaust deposits build up (combustion engines).
- `repair(part, amount)` — Repairs one part by `amount`, same rules as `repair(double)`.
- `setAirBoost(airBoost)` — Torque gain with a full intake air supply (from the engine type).
- `airFraction()` — Share of the air this engine wanted that came from an Air In port last tick, 0..1.
- `maintenance()`
- `isAtRest(ambientC)` — True when ticking would change nothing (at rest, cooled down, no input pending).
- `tick(env)` — Advance one server tick on its own (no drivetrain coupling): the engine integrates its own crank with the external brake load set by `setLoadTorqueNm`.
- `beginStep(env)` — Start of a tick: reserves this tick's starter energy and checks fuel (whole units, up front).
- `stepDriveTorque(currentRpm)` — Driving torque at this speed: combustion + electric starter, N·m.
- `stepResistTorque(currentRpm)` — Internal resisting torque at this speed: friction + pumping (not the drivetrain load), N·m.
- `stepAfterSubstep(rpmAfter, dtSeconds, shaftTorqueNm)` — End of a sub-step: accounts combustion work at the new speed and the torque delivered to the shaft.
- `endStep(finalRpm)` — End of the tick: final speed; fuel, temperature and state transitions.
- `externalCoolingW()` — Heat the external cooling loop takes, W, averaged over about a second (0 without coolant / ports).
- `coolingFlowFactor(currentRpm)` — Coolant/air flow factor: `STOPPED_COOLING_FRACTION` at rest, 1 from idle speed up.
- `markUnavailable()` — Set by the structure owner when a part is temporarily unavailable (unloaded chunk); does not change state.
- `markDrivetrainUnavailable()` — Set by the drivetrain when the engine's network cannot be simulated this tick (unloaded part etc.).
- `clearNotice(ifEquals)`
- `outputRpm()` — Current crankshaft speed = output speed at the drivetrain port, RPM (IE-RPM).
- `availableTorqueNm()` — Net torque the engine can currently deliver at its shaft (combustion − friction − pumping, ≥ 0), N·m.
- `availablePowerW()` — `availableTorqueNm()` × ω, W.
- `setLoadTorqueNm(loadTorqueNm)` — External brake load for the standalone `tick` (tests), N·m ≥ 0.
- `definition()`
- `state()`
- `notice()`
- `rpm()`
- `temperatureC()`
- `temperatureOr(ambientC)` — The temperature, or `ambientC` while it has never been stepped (instead of 0 °C).
- `throttle()`
- `shaftTorqueNm()` — Torque delivered into the drivetrain last tick (negative = the engine was being driven), N·m.
- `combustionTorqueNm()`
- `combustionPowerW()` — Gross combustion power (before friction and load), W.
- `shaftPowerW()` — Power delivered into the drivetrain (shaft torque × ω), W; negative while being driven.
- `fuelRateMlPerSec()`
- `snapshot()`
- `restore(s)`

</details>

## EngineDefinition

*record* `( double idleRpm, double redlineRpm, double limiterBandRpm, double minFiringRpm, double runningRpm, double stallRpm, double peakTorqueNm, double peakTorqueRp...` · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/engine/EngineDefinition.java)

Type-specific limits and tuning of an engine. Immutable; one instance per engine type (see `EngineDefinitions`).
All values use the units documented in `EngineUnits`.

- **@param** idleRpm                  target speed of the idle governor at zero throttle
- **@param** redlineRpm               rev limiter: no combustion at or above this speed
- **@param** limiterBandRpm           soft limiter: throttle fades linearly to 0 over this band below redline
                                (a hard cut makes the engine bounce and readouts flicker)
- **@param** minFiringRpm             below this speed the engine cannot fire
- **@param** runningRpm               CRANKING becomes RUNNING at or above this speed
- **@param** stallRpm                 RUNNING becomes STALLED below this speed
- **@param** peakTorqueNm             full-throttle combustion torque at `peakTorqueRpm`
- **@param** peakTorqueRpm            speed of peak torque
- **@param** torqueCurveHalfWidthRpm  torque falls off parabolically: f = 1 − ((rpm − peak) / halfWidth)²
- **@param** minTorqueFraction        lower clamp of the torque curve factor
- **@param** throttleFlowRpm          throttle air-flow limit: at plate opening o the cylinders fill completely only up to
                                o × throttleFlowRpm; above that, torque scales with o × throttleFlowRpm / rpm (air
                                per second is limited, so air per revolution falls). Gives a smooth, stable part-throttle
                                speed response; at wide-open throttle it must exceed the redline (no effect).
                                `0` = no throttle plate (`hasThrottlePlate()`; diesel): the opening is the
                                injected fuel quantity, torque follows it directly, and the pumping loss does not depend
                                on it.
- **@param** idleBaseThrottle         governor throttle at exactly idle speed
- **@param** idleGovernorGain         extra governor throttle per unit of relative under-speed ((idle − rpm) / idle)
- **@param** frictionStaticNm         friction torque while turning (independent of throttle), constant part
- **@param** frictionViscousNmPerRadS friction torque, part proportional to ω
- **@param** pumpingLossNm            closed-throttle pumping loss (engine braking), constant part. Scaled by
                                (1 − throttle opening): none at wide-open throttle, full when the engine is
                                shut off. Lets a heavy crank still coast down in a reasonable time.
- **@param** pumpingLossNmPerKRpm     closed-throttle pumping loss, part proportional to speed (per 1000 RPM)
- **@param** inertiaKgM2              rotating inertia (crank, flywheel, attached rotating parts)
- **@param** bsfcGramsPerKWh          fuel mass per unit of combustion work
- **@param** fuelDensityGramsPerMl    fuel density (1 mB = 1 mL)
- **@param** starterStallTorqueNm     electric starter torque at 0 RPM (linear DC-motor line); `0` = no starter
                                (`hasStarter()`: it only starts when the drivetrain already turns it past
                                `minFiringRpm`, e.g. a gigantic engine started by a smaller one)
- **@param** starterNoLoadRpm         electric starter speed at which its torque reaches 0
- **@param** starterEnergyPerTick     FE drawn each tick while the electric starter is engaged
- **@param** minCrankTicks            minimum cranking time before RUNNING (avoids instant starts)
- **@param** maxCrankTicks            cranking timeout; then STALLED (start failed)
- **@param** heatToCoolantFraction    fraction of combustion power that heats the engine block
- **@param** coolingWattsPerKelvin    heat rejected per K above ambient
- **@param** heatCapacityJoulesPerKelvin thermal mass of the engine
- **@param** overheatC                RUNNING becomes FAULTED at or above this temperature
- **@param** restartBelowC            a FAULTED engine can only be restarted below this temperature

<details><summary>Public members (10)</summary>

- `hasStarter()` — Whether an electric starter cranks it (see `starterStallTorqueNm`).
- `hasThrottlePlate()` — Whether the air flow is throttled (spark ignition) or only the fuel quantity (diesel), see `throttleFlowRpm`.
- `torqueCurve(rpm)` — Full-throttle torque curve factor in [minTorqueFraction, 1].
- `frictionTorque(rpm)` — Friction/pumping torque at a given speed (only acts while turning).
- `pumpingTorque(rpm, throttleOpening)` — Pumping loss (engine braking) for a throttle-plate opening in [0, 1]: full when closed, none when wide open.
- `starterTorque(rpm)` — Electric starter torque (linear motor line), 0 at or above its no-load speed.
- `cylinderFill(throttleOpening, rpm)` — Cylinder fill in [0, 1] for a throttle-plate opening at this speed (see `throttleFlowRpm`).
- `governorThrottle(rpm)` — Idle governor throttle: base at idle, more when below idle, never more than 1.
- `limiterFactor(rpm)` — Soft rev limiter factor in [0, 1]: 1 below the band, falling linearly to 0 at redline.
- `fuelMlForWork(joules)` — Fuel volume (mL = mB) for a given amount of combustion work in joules.

</details>

## EngineDefinitions

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/engine/EngineDefinitions.java)

Engine type definitions. Values are conservative first-pass gameplay numbers loosely inspired by a small
naturally aspirated 1.6 L inline-four; the model is NOT a realistic engine simulation (see EngineController).

<details><summary>Public members (5)</summary>

- `GASOLINE_I4` *(static)* — EngineDefinition: Simple 4 Stroke I4 gasoline Engine.
- `DIESEL_I4` *(static)* — EngineDefinition: Simple 4 Stroke I4 Diesel Engine, loosely a small 2 L turbo-less diesel: no throttle plate (fuel-quantity control with an all-speed governor, `CompressionIgnitionEngineController`), lower revs (idle 700, limiter from ...
- `GIGANTIC_MARINE_DIESEL` *(static)* — EngineDefinition: Gigantic Marine Diesel: a slow-running ship engine (8 cylinders in the structure).
- `ELECTRIC_MOTOR` *(static)* — EngineDefinition: Electric Engine, a 3×3×3 motor: 200 N·m from standstill falling with speed (≈ 48 kW at 3500 RPM), redline 6500, no idle (lever 0 = no torque), never stalls.
- `TURBOFAN` *(static)* — EngineDefinition: Turbofan (airliner-like speeds): the displayed RPM is the fan (N1) speed: idle 1000, full power ≈ 4000, limiter from 4400, redline 4600; 400 N·m near the top (≈ 165 kW).

</details>

## EngineEnvironment

*interface* · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/engine/EngineEnvironment.java)

What the world provides to an engine for one tick. Implemented by the controller block entity (server side) and by
fakes in unit tests. Keeps the simulation free of Minecraft types.

## EngineMaintenance

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/engine/EngineMaintenance.java)

Engine condition (wear) and oil life: pure Java, owned by `EngineController`, persisted with its snapshot.
A gameplay model with plausible trends, not a tribology simulation.

### State

  
- **Condition** c ∈ [0, 1]: 1 = new. Falls while the crank turns; restored by repair kits.
  
- **Oil life** o ∈ [0, 1]: 1 = fresh oil. Falls while the crank turns; reset by an oil change.

### Rates (per second of crank rotation; nothing changes while the crank is at rest)

```
duty      = (0.25 + 0.75 · load) · clamp(rpm / peakTorqueRpm, 0.2, 1.6)       load = combustion torque / peak ∈ [0, 1]
  dc/dt     = −WEAR_PER_HOUR / 3600 · duty · oilFactor · heatFactor  −  overspeed term
  do/dt     = −OIL_PER_HOUR / 3600 · duty · (2 if hotter than HOT_C)
  oilFactor = 1 for o ≥ OIL_LOW; rises linearly to OIL_EMPTY_WEAR_FACTOR at o = 0
  heatFactor= 1 + HEAT_WEAR_PER_K · max(0, T − HOT_C)
  overspeed = OVERSPEED_WEAR_PER_SECOND · (rpm / redline − 1) / 0.1   while driven above the redline
```

At full load and peak-torque speed a fresh engine lasts ≈ 40 h of running (condition 100 % → 0 %), and an oil fill
≈ 4 h. With empty oil wear is 6× faster (≈ 7 h to ruin). Driven 10 % over the redline costs 1 % condition per second.
An overheat shutdown costs `OVERHEAT_DAMAGE` once.

### Effects

  
- Torque (compression loss): × (0.75 + 0.25 · min(1, c / 0.5)) — full torque down to 50 % condition.
  
- Friction: × (1 + max(0, (0.5 − c) / 0.5)) — up to 2× at 0 %; × 1.3 more with empty oil. The extra friction
      work heats the engine. A worn engine also cranks slower and can fail to start.
  
- Condition 0 = **seized**: the engine faults, friction × `SEIZED_FRICTION_FACTOR` brakes the
      drivetrain, and it cannot be started again until repaired to at least `MIN_START_CONDITION`.

<details><summary>Public members (50)</summary>

- `WEAR_PER_HOUR` *(static)* — double
- `OIL_PER_HOUR` *(static)* — double
- `OIL_LOW` *(static)* — double
- `OIL_EMPTY_WEAR_FACTOR` *(static)* — double
- `OIL_EMPTY_FRICTION_FACTOR` *(static)* — double
- `HOT_C` *(static)* — double
- `HEAT_WEAR_PER_K` *(static)* — double
- `OVERSPEED_WEAR_PER_SECOND` *(static)* — double
- `OVERHEAT_DAMAGE` *(static)* — double
- `SEIZED_FRICTION_FACTOR` *(static)* — double
- `MIN_START_CONDITION` *(static)* — double
- `WORN` *(static)* — double: Condition below which the screens show a part as worn.
- `REPAIR_KIT_AMOUNT` *(static)* — double: One Engine Repair Kit restores this much condition.
- `SERVICE_MAX_C` *(static)* — double: Servicing (repair) is only possible at or below this engine temperature.
- `COOLING_WEAR_SHARE` *(static)* — double: Base wear of the cooling and fuel systems relative to the engine block (per duty, see the class comment).
- `FUEL_SYSTEM_WEAR_SHARE` *(static)* — double
- `COOLING_HOT_WEAR_PER_SECOND` *(static)* — double: Cooling wear per second at the overheat limit (from 0 at `HOT_MARGIN_K` below it): 3 % a minute.
- `HOT_MARGIN_K` *(static)* — double
- `OVERHEAT_COOLING_DAMAGE` *(static)* — double: One overheat shutdown also costs the cooling system this much.
- `STARTER_WEAR_PER_SECOND` *(static)* — double: Starter wear per second of cranking (≈ 3 min of cranking in all).
- `DEPOSITS_PER_SECOND` *(static)* — double: Deposits build up from long low running (≈ 45 min of idling to the full amount) ...
- `DEPOSIT_BURN_OFF_PER_SECOND` *(static)* — double: ...
- `LOW_LOAD` *(static)* — double: Low running: combustion load below this and speed below `LOW_SPEED_FACTOR` × idle.
- `LOW_SPEED_FACTOR` *(static)* — double
- `BURN_OFF_LOAD` *(static)* — double: Burning off: load above this and speed above `BURN_OFF_SPEED_FRACTION` × peak torque speed.
- `BURN_OFF_SPEED_FRACTION` *(static)* — double
- `DEPOSIT_TORQUE_LOSS` *(static)* — double: Full deposits cost this much torque and add this much fuel use.
- `DEPOSIT_EXTRA_FUEL` *(static)* — double
- `updateParts(dtSeconds, rpm, loadFraction, temperatureC, def, wearFactor, combustion, firing, cranking)` — wear of the other parts and the deposits for one tick.
- `coolingFactor()` — Heat shedding: full down to 50 % cooling system, 40 % at 0.
- `fuelTorqueFactor()` — Torque from the fuel system (full down to 50 %, 55 % at 0) and the deposits.
- `fuelUseFactor()` — Extra fuel per work: a worn fuel system (up to +20 %) and deposits (up to +15 %).
- `starterFactor()` — Cranking torque: full down to 50 %, 25 % at 0 (a dead starter barely turns the engine).
- `part(part)`
- `repair(part, amount)` — Adds `amount` to one part (capped at 1).
- `deposits()`
- `restoreParts(cooling, fuelSystem, starter, deposits)` — Restores the saved parts (missing values: new).
- `update(dtSeconds, rpm, loadFraction, temperatureC, def)` — Advances wear for one tick of rotation.
- `update(dtSeconds, rpm, loadFraction, temperatureC, def, wearFactor)` — As above with a wear multiplier (upgrades, e.g.
- `onOverheat()` — One-time damage of an overheat shutdown.
- `oilWearFactor()`
- `torqueFactor()`
- `frictionFactor()`
- `isSeized()`
- `canStart()`
- `changeOil()`
- `repair(amount)` — Adds condition (capped at 1).
- `condition()`
- `oilLife()`
- `restore(condition, oilLife)`

</details>

## EngineNotice

*enum* · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/engine/EngineNotice.java)

Last reason/notice shown to the player (GUI). Ordinal is synced, so only append new values at the end.

<details><summary>Public members (1)</summary>

- `byOrdinal(ordinal)` *(static)*

</details>

## EnginePart

*enum* · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/engine/EnginePart.java)

Engine parts that wear individually, shown and repaired one by one in the universal maintenance
screen. Ordinals are synced to that screen and used as button ids; names are saved: never reorder or rename.

<details><summary>Public members (1)</summary>

- `id()`

</details>

## EngineRedstone

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/engine/EngineRedstone.java)

Redstone behaviour of Engine Ports (pure, unit-tested). Signal levels are vanilla 0..15.

### Control

  
- Start/stop: **edge-triggered** on the strongest signal of all start/stop ports. A rising edge (0 → >0)
      requests a start, a falling edge (>0 → 0) a stop. A steady signal does nothing, so a failed start (no fuel)
      or a stall is not retried every tick, and the GUI/computer can still start or stop the engine in between.
      The last level is saved, so reloading does not fire an edge; the first reading after formation or after the
      first start/stop port appears only sets the baseline.
  
- Throttle: **level-based**, throttle = strongest signal / 15 while at least one throttle port is formed.
      Redstone then owns the throttle: GUI and computer throttle commands are refused.

### Output

See `EnginePortMode` for each channel's mapping. Levels are recomputed at most every
`OUTPUT_INTERVAL_TICKS` and written only when they change.

<details><summary>Public members (6)</summary>

- `OUTPUT_INTERVAL_TICKS` *(static)* — int
- `StartStopEdge` *(static)* — class: Rising/falling edge detection with a saved baseline.
- `throttleFor(signal)` *(static)*
- `proportional(value, max)` *(static)* — 0 for value ≤ 0, else ceil(15 · value / max) clamped to 1..15.
- `fillLevel(amount, capacity)` *(static)* — Like a comparator reading a container: 0 empty, else 1 + floor(14 · fill), so full = 15.
- `outputLevel(mode, state, rpm, shaftTorqueNm, temperatureC, ambientC, fuelMb, fuelCapacityMb, def)` *(static)* — Output level of a redstone-output port mode (0 for other modes).

</details>

## EngineState

*enum* · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/engine/EngineState.java)

Engine operating states. Transitions (all decided server-side by `EngineController`):

```
STOPPED ──start──► CRANKING ──rpm ≥ running threshold──► RUNNING
 STALLED ──start──►    │                                    │  │
 FAULTED ──start (cooled)─►                                 │  └─ rpm < stall threshold ──► STALLED
                       └─ crank timeout ──► STALLED         └─ temperature ≥ overheat ──► FAULTED
 CRANKING/RUNNING ──stop──► STOPPING ──rpm = 0──► STOPPED
 any ──structure lost──► STOPPED (immediately, rpm = 0)
```

STALLED and FAULTED are "stopped with a reason": no combustion, the engine spins down and stays in that state
until the player starts it again (FAULTED only once cooled below the restart temperature).

<details><summary>Public members (2)</summary>

- `isCombustionAllowed()`
- `isActive()`

</details>

## EngineUnits

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/engine/EngineUnits.java)

Units and conversions used by the engine simulation. Everything inside the simulation is SI-based:

  
- **Speed**: RPM (revolutions per minute) for display and limits; angular velocity ω in rad/s for physics.
      ω = RPM · 2π / 60.
  
- **Torque**: N·m. **Power**: W (P = τ · ω), shown as kW.
  
- **Moment of inertia**: kg·m². Angular acceleration α = τ_net / J.
  
- **Fuel**: mB, treated as 1 mB = 1 mL. Fuel use follows brake-specific fuel consumption (BSFC, g/kWh)
      applied to combustion work, divided by fuel density (g/mL).
  
- **Temperature**: °C. Heat in J, heat flow in W, heat capacity in J/K, cooling in W/K.
  
- **Electric energy**: FE (NeoForge energy). FE is *not* converted to joules: the starter's FE cost per
      tick is a gameplay parameter of the engine definition, independent of its mechanical torque.
  
- **Time**: one game tick = `SECONDS_PER_TICK` s (20 ticks per second).

<details><summary>Public members (5)</summary>

- `SECONDS_PER_TICK` *(static)* — double
- `JOULES_PER_KWH` *(static)* — double
- `rpmToRadPerSec(rpm)` *(static)*
- `radPerSecToRpm(omega)` *(static)*
- `powerWatts(torqueNm, rpm)` *(static)* — P = τ · ω

</details>

## EngineUpgrade

*enum* · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/engine/EngineUpgrade.java)

Engine upgrade types. Each is an item placed into one of the engine controller's
`EngineUpgrades#SLOTS` upgrade slots; one slot per type, at most `maxCount()` of a type. The effects are
in `EngineUpgrades`. Serialized names are item ids (without "_upgrade") — never rename them.

<details><summary>Public members (2)</summary>

- `maxCount()`
- `id()`

</details>

## EngineUpgrades

*record* `(int insulation, boolean airCooling, boolean turbocharger, boolean alternator)` · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/engine/EngineUpgrades.java)

The upgrades installed in one engine and what they do (pure, unit-tested). The controller has
`SLOTS` upgrade slots, one upgrade type per slot, so at most three different types are installed at once
(e.g. 4 Insulation + Turbocharger + Air Cooling).

  
- **Insulation** (stacks to 4): engine sound × `INSULATION_SOUND_FACTOR` per upgrade (4 → 52 %).
      Balancing: insulation also traps heat, cooling × (1 − `INSULATION_COOLING_LOSS` per upgrade).
  
- **Air Cooling** (1): passive cooling × `AIR_COOLING_FACTOR`.
  
- **Turbocharger** (1): combustion torque × (1 + `TURBO_LOW_RPM_BOOST` × (1 − rpm/redline)), i.e.
      ≈ +22 % at idle fading to nothing at the redline. Fuel per unit of work × `TURBO_PART_LOAD_FUEL` at
      part load (≤ `TURBO_PART_LOAD` of peak torque) rising to × `TURBO_FULL_LOAD_FUEL` at full load
      (≥ `TURBO_FULL_LOAD`). Heat into the coolant × `TURBO_HEAT_FACTOR`, wear ×
      `TURBO_WEAR_FACTOR`. No own sound.
  
- **Built-in Alternator** (1): while running a constant `ALTERNATOR_SHAFT_W` W shaft load; ×
      `ALTERNATOR_EFFICIENCY` of it recharges the starter buffer on the same physical scale as the wired
      12 V port (0.6 J per FE): 8 FE/tick, one typical start back in ≈ 15–20 s of running.

<details><summary>Public members (23)</summary>

- `SLOTS` *(static)* — int
- `NONE` *(static)* — EngineUpgrades
- `INSULATION_SOUND_FACTOR` *(static)* — double
- `INSULATION_COOLING_LOSS` *(static)* — double
- `AIR_COOLING_FACTOR` *(static)* — double
- `TURBO_LOW_RPM_BOOST` *(static)* — double
- `TURBO_PART_LOAD` *(static)* — double
- `TURBO_FULL_LOAD` *(static)* — double
- `TURBO_PART_LOAD_FUEL` *(static)* — double
- `TURBO_FULL_LOAD_FUEL` *(static)* — double
- `TURBO_HEAT_FACTOR` *(static)* — double
- `TURBO_WEAR_FACTOR` *(static)* — double
- `ALTERNATOR_SHAFT_W` *(static)* — double
- `ALTERNATOR_EFFICIENCY` *(static)* — double
- `JOULES_PER_FE` *(static)* — double: Same scale as the wired 12 V starter circuit (`simulation/electric/StarterCircuit#JOULES_PER_FE`).
- `soundFactor()` — Multiplier on everything the engine sounds like (client volume).
- `coolingFactor()` — Multiplier on the engine's cooling (W/K).
- `torqueFactor(rpm, redlineRpm)` — Multiplier on combustion torque at a speed.
- `fuelFactor(loadFraction)` — Multiplier on fuel per unit of combustion work, by load (combustion torque / peak torque).
- `heatFactor()` — Multiplier on combustion heat into the coolant.
- `wearFactor()` — Multiplier on wear and oil use.
- `alternatorTorqueNm(rpm, idleRpm)` — Shaft torque the built-in alternator takes at a speed (constant power, capped at low speed), N·m.
- `alternatorFePerTick(rpm, idleRpm)` — FE per tick the built-in alternator delivers to the starter buffer for a tick at `rpm`.

</details>

## ExternalCooling

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/engine/ExternalCooling.java)

External cooling loop, pure and unit-tested. An engine with ports in the External
Cooling group takes **Coolant** in, heats it and gives it back as **Hot Coolant**; a Radiator multiblock turns
Hot Coolant back into Coolant. Pipes and pumps (Create) move the fluids between them.

  
- Each mB of coolant carries `JOULES_PER_MB` J from the engine to the radiator.
  
- Engine side: the loop takes `K·(T − T_coolant)` with K = `ENGINE_W_PER_K` W/K and the coolant at
      ambient + `COOLANT_ABOVE_AMBIENT_C` °C, on top of the engine's own cooling (I4: 140 W/K) — about
      32 kW at 110 °C, so even an I4 with Turbocharger and 4 Insulation (≈ 25 kW of heat at full load) stays near
      75 °C. Scales with the engine temperature. It only works while there is Coolant to take in **and** room for
      the Hot Coolant it gives back.
  
- Radiator: rejects `K_r·(T_hot − T_ambient)·airflow` with K_r = `RADIATOR_W_PER_K` W/K and the
      hot coolant at `HOT_COOLANT_C` °C — 21 kW at 20 °C in still air (≈ 2.6 mB per tick), more in cold
      air or on a moving ship.
  
- Airflow (Sable): on a moving sub-level the air speed multiplies air-side cooling (the engine's own cooling and
      the radiator) by `1 + min(v, ``AIRFLOW_MAX_MS``) / ``AIRFLOW_REF_MS` — × 2 at
      30 m/s, at most × 3.

<details><summary>Public members (14)</summary>

- `JOULES_PER_MB` *(static)* — double
- `ENGINE_W_PER_K` *(static)* — double
- `COOLANT_ABOVE_AMBIENT_C` *(static)* — double
- `HOT_COOLANT_C` *(static)* — double
- `RADIATOR_W_PER_K` *(static)* — double
- `AIRFLOW_REF_MS` *(static)* — double
- `AIRFLOW_MAX_MS` *(static)* — double
- `engineDemandW(engineC, ambientC)` *(static)* — Heat the loop would take from an engine at `engineC` (W, ≥ 0), with enough coolant available.
- `engineDemandW(engineC, ambientC, sizeScale)` *(static)* — As above for an engine whose water jacket is `sizeScale` times an I4's (`sizeScale`).
- `sizeScale(definition)` *(static)* — How much larger an engine's coolant transfer is than an I4's: its own cooling over the I4 diesel's 160 W/K, never below 1 (both I4s: 1).
- `coolantMbFor(joules)` *(static)* — Coolant (mB) needed to carry `joules`.
- `airflowFactor(speedMs)` *(static)* — Multiplier on air-side cooling for an air speed of `speedMs` (m/s, relative to the air); 1 at rest.
- `radiatorW(ambientC, airflowFactor)` *(static)* — Heat a radiator can reject (W, ≥ 0) at this ambient temperature and airflow factor.
- `radiatorMbPerTick(ambientC, airflowFactor)` *(static)* — Hot Coolant (mB) a radiator can cool back per tick.

</details>

## IEEngineTypes

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/engine/IEEngineTypes.java)

The mod's own engine types (Minecraft-side glue; the engine classes stay pure Java). Registered from the mod
constructor by `init()`; see `EngineTypes` for addons.

<details><summary>Public members (7)</summary>

- `GASOLINE_I4` *(static)* — EngineType
- `DIESEL_I4` *(static)* — EngineType
- `MARINE_IGNITION_DELAY_SCALE` *(static)* — double: Gigantic Marine Diesel: no starter, driven start with 3× the diesel ignition delay; run it through a gearbox in HEAVY_DUTY clutch mode.
- `GIGANTIC_MARINE_DIESEL` *(static)* — EngineType
- `ELECTRIC_ENGINE` *(static)* — EngineType: Electric Engine: runs on its energy buffer (100 FE per unit, ≈ 260 FE/tick at full power).
- `TURBOFAN` *(static)* — EngineType: Turbofan: no shaft; its fan makes up to ≈ 24 000 thrust on a Sable ship (about four large propellers).
- `init()` *(static)* — Loads this class (registers the types above); from the mod constructor, before the registries fire.

</details>

## SparkIgnitionEngineController

*class* `extends EngineController` · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/engine/SparkIgnitionEngineController.java)

Gasoline (spark-ignition) engine: fires whenever it turns fast enough and is fueled, regardless of temperature.
Used by the Simple 4 Stroke I4 gasoline Engine.

## ThrustModel

*record* `(double designRpm, double designThrustPn, double designTorqueNm, double designAirflowMs)` · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/engine/ThrustModel.java)

Fan of an engine without shaft output (the Turbofan): it loads the engine and makes thrust, both
growing with the square of the speed, like a propeller. Pure.

- **@param** designRpm       speed of the design point
- **@param** designThrustPn  thrust at the design point (Sable force units, like the propellers)
- **@param** designTorqueNm  torque the fan takes at the design point
- **@param** designAirflowMs jet speed at the design point (for Sable's airflow scaling: no thrust once the ship flies faster)

<details><summary>Public members (3)</summary>

- `loadTorqueNm(rpm)`
- `thrustPn(rpm)`
- `airflowMs(rpm)`

</details>

## Unit tests

- `DieselEngineTest` — Diesel engine and the engine-type options (no throttle plate, no starter, wrong fuel).
- `ElectricAndTurbofanTest` — Electric Engine and Turbofan runtimes.
- `EngineControllerTest`
- `EngineMaintenanceTest` — Wear, oil, service rules, seizure and their persistence.
- `EngineRedstoneTest`
- `EngineUpgradesTest` — Engine upgrades: the numbers, and their effect on a running engine.
- `ExternalCoolingTest` — External cooling loop (airflow-scaled): numbers and the effect on an engine.
- `MaintenancePartsTest` — Individually worn parts, exhaust deposits and intake air.
- `MarineDieselTest` — Gigantic Marine Diesel: no starter, slow, huge torque, resistance, fuel and heat.

