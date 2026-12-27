# `net.alexthecreator.immersive_engines.api.engine`

Engine API: engine types and their registry, tuning (`EngineDefinition`), the built-in
runtimes, sound voices, upgrades, states and notices, and `EngineInfo` to read or control a
placed engine. See the `api` package overview for an example.

## EngineDefinition

*record* `( double idleRpm, double redlineRpm, double limiterBandRpm, double minFiringRpm, double runningRpm, double stallRpm, double peakTorqueNm, double peakTorqueRp...` · [source](../../src/main/java/net/alexthecreator/immersive_engines/api/engine/EngineDefinition.java)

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

## EngineInfo

*interface* · [source](../../src/main/java/net/alexthecreator/immersive_engines/api/engine/EngineInfo.java)

Read and control access to one engine, implemented by the engine controller's block entity (get it with
`ImmersiveEnginesApi.engineAt`). Server side: values are live. On the client only `engineType()` and
`isFormed()` are reliable (the rest is synchronized for displays, not for logic).

## EngineNotice

*enum* · [source](../../src/main/java/net/alexthecreator/immersive_engines/api/engine/EngineNotice.java)

Last reason/notice shown to the player (GUI). Ordinal is synced, so only append new values at the end.

<details><summary>Public members (1)</summary>

- `byOrdinal(ordinal)` *(static)*

</details>

## EngineRuntimes

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/api/engine/EngineRuntimes.java)

The built-in engine runtimes, for `EngineType.Builder#engine`. A runtime simulates one engine from its
`EngineDefinition`; pick the one that matches how the engine burns its fuel and tune it through the definition.

<details><summary>Public members (4)</summary>

- `SPARK_IGNITION` *(static)* — Function<EngineDefinition, EngineController>: Petrol-like: spark ignition, throttle plate, fires as soon as the starter turns it over.
- `COMPRESSION_IGNITION` *(static)* — Function<EngineDefinition, EngineController>: Diesel-like: compression ignition, governed speed, fires after an ignition delay that depends on its temperature.
- `ELECTRIC` *(static)* — Function<EngineDefinition, EngineController>: Electric motor: runs on its energy buffer (use `EngineType.Builder#electric`).
- `compressionIgnition(ignitionDelayScale)` *(static)* — Compression ignition with a longer (or shorter) ignition delay, e.g.

</details>

## EngineState

*enum* · [source](../../src/main/java/net/alexthecreator/immersive_engines/api/engine/EngineState.java)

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

## EngineType

*record* `(ResourceLocation id, Supplier<? extends Block> controller, MultiblockDefinition structure, List<PortSlot> portSlots, EngineDefinition definition, Function<E...` · [source](../../src/main/java/net/alexthecreator/immersive_engines/api/engine/EngineType.java)

One engine type (engine registration API): everything the mod needs to run an engine multiblock. Register
it with `EngineTypes#register` from the mod constructor (before registries fire: the engine controller block
entity type is built from the registered controllers). Everything here is common code; models, sounds and animations
are client-side and keyed by the structure id.

- **@param** id         the type id (also used in logs)
- **@param** controller the controller block; an `EngineControllerBlock`, using the shared controller block entity
- **@param** structure  its multiblock (layout from `data/<ns>/structure/multiblock/<id>.nbt`); registered with
                  `IEMultiblocks#register` by `EngineTypes#register` if it is not built in
- **@param** portSlots  positions where an Engine Port may replace the structure's block, with their outward face
- **@param** definition the engine's limits and tuning (pure Java, see `EngineDefinition`); e.g.
                  `starterStallTorqueNm = 0` for an engine without a starter, `throttleFlowRpm = 0` for one
                  without a throttle plate
- **@param** runtime    creates the engine runtime for a controller, e.g. `EngineRuntimes#SPARK_IGNITION`
- **@param** fuel       the fluids it burns (an Engine Fuel Tank holds anything in `immersive_engines:engine_fuel`, so
                  add the tag there too), or `null` for an engine that burns no fluid
- **@param** output     what the engine produces, see `Output`
- **@param** sound      the character of its live synthesized sound (pure numbers, used on the client)

<details><summary>Public members (8)</summary>

- `allowsUpgrade(upgrade)` — Upgrades that make sense on this engine.
- `isElectric()` — Electric: it runs on the energy buffer (`fePerFuelUnit` FE per fuel unit) instead of fluid fuel.
- `builder(id, controller)` *(static)*
- `hasShaftOutput()`
- `burns(stack)` — Whether this engine burns `stack` (false for an engine without fuel).
- `activeFuel()` — The fuel tag this engine burns now: its preferred fuel (kerosene, heavy oil) when any loaded mod puts a fluid into that tag, otherwise `fuel`.
- `createRuntime()` — A new engine runtime for one controller.
- `Builder` *(static)* — class

</details>

## EngineTypes

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/api/engine/EngineTypes.java)

Registry of `EngineType`s. The mod's own types are registered by
`IEEngineTypes.init()` from its constructor; addons register theirs from their own mod constructor. Lookups by
controller block resolve the block lazily (blocks are registered after construction).

<details><summary>Public members (5)</summary>

- `register(type)` *(static)* — Registers a type and its structure.
- `all()` *(static)*
- `byId(id)` *(static)*
- `byController(block)` *(static)*
- `controllerBlocks()` *(static)* — The controller blocks of every registered type (for the controller block entity type).

</details>

## EngineUnits

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/api/engine/EngineUnits.java)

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

*enum* · [source](../../src/main/java/net/alexthecreator/immersive_engines/api/engine/EngineUpgrade.java)

Engine upgrade types. Each is an item placed into one of the engine controller's
`EngineUpgrades#SLOTS` upgrade slots; one slot per type, at most `maxCount()` of a type. The effects are
in `EngineUpgrades`. Serialized names are item ids (without "_upgrade") — never rename them.

<details><summary>Public members (2)</summary>

- `maxCount()`
- `id()`

</details>

## EngineVoice

*record* `(double pulseDegrees, double headerMs, double tailPipeMs, double mufflerHz, double chamberHz, double chamberGain, double idlePulse, double knock, double inta...` · [source](../../src/main/java/net/alexthecreator/immersive_engines/api/engine/EngineVoice.java)

The character of an engine's live synthesized sound (used on the client by the engine synth). Pure numbers, so an
`EngineType` can carry one; use a preset (`GASOLINE`, `DIESEL`, ...) or tune your own.

- **@param** pulseDegrees     crank degrees an exhaust pulse lasts
- **@param** headerMs         header pipe length as a delay (its resonance)
- **@param** tailPipeMs       tail pipe delay
- **@param** mufflerHz        muffler low-pass corner (lower = deeper, duller)
- **@param** chamberHz        muffler chamber resonance (the boom)
- **@param** chamberGain      how much boom
- **@param** idlePulse        combustion pulse strength at no load (0..1; throttled petrol engines are weak at idle,
                        unthrottled diesels are not)
- **@param** knock            combustion clatter at every firing (a diesel's hard, sudden pressure rise), loudest at light load
- **@param** intakeBase       intake hiss without load
- **@param** intakeLoad       extra intake hiss at full load
- **@param** crankUnevenness  speed dip at every compression while cranking (higher compression = deeper)
- **@param** runUnevenness    the same while running (idle lumpiness)
- **@param** compressionPuff  the puff of a compression stroke without combustion
- **@param** starterRatio     ring gear : pinion (starter motor speed per crank speed)
- **@param** kind             what makes the sound: pistons (everything above), or an electric motor or
                        turbine voice (then only the starter values are used)

<details><summary>Public members (5)</summary>

- `GASOLINE` *(static)* — EngineVoice: Petrol inline-four.
- `DIESEL` *(static)* — EngineVoice: Diesel inline-four: clatter, deeper and lumpier, constant intake roar, heavy slow cranking.
- `MARINE_DIESEL` *(static)* — EngineVoice: Gigantic Marine Diesel: the diesel voice made heavier: longer pulses, bigger pipes, a deeper muffler and chamber with more boom, stronger clatter and compression puffs, lumpier.
- `ELECTRIC` *(static)* — EngineVoice: Electric Engine.
- `TURBINE` *(static)* — EngineVoice: Turbofan.

</details>

## ThrustModel

*record* `(double designRpm, double designThrustPn, double designTorqueNm, double designAirflowMs)` · [source](../../src/main/java/net/alexthecreator/immersive_engines/api/engine/ThrustModel.java)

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

