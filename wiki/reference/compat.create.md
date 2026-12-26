# `net.alexthecreator.immersive_engines.compat.create`

## ConverterMath

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/compat/create/ConverterMath.java)

Conversion between the high-speed (IE-RPM) network and Create's kinetic network at the High-Speed Converter.
Pure Java (no Create classes), unit-tested. One fixed formula, no player-selectable ratio.

### Speed

Create RPM = min(floor(IE-RPM / `REDUCTION`), Create's configured `maxRotationSpeed`) — 6400 IE-RPM
maps to 256 Create RPM (Create's default limit), an I4 at full speed gives ≈ 252. Never above Create's limit (it is
read, not changed). Integer steps, because every Create speed change re-propagates the Create network.

### Stress ↔ power

Create sums stress as su = (stress per RPM) × |RPM|. This addon maps it to power: **1 su = `WATTS_PER_SU` W**.

  
- Capacity offered to Create: su_cap = η · τ_rated · ω_IE / W_per_su (rated torque `RATED_TORQUE_NM` N·m).
  
- Load returned to the high-speed side: τ = su_used · W_per_su / (η · ω_IE) ≤ τ_rated; η = `EFFICIENCY`.

### Overstress

The converter never disconnects: an overstressed Create network keeps loading the engine (up to the rated torque),
so Create load can stall an engine. The state is reported by the Drivetrain Analyzer only.

### Update rate

See `shouldPushSpeed`: start/stop immediately, real changes (`BIG_CHANGE_RPM`+ RPM) at most every
`MIN_UPDATE_INTERVAL_TICKS` ticks, small drifts only every `SMALL_CHANGE_INTERVAL_TICKS` ticks — each
Create speed change re-propagates the whole Create network (sounds, particles, cost).

<details><summary>Public members (13)</summary>

- `REDUCTION` *(static)* — int
- `WATTS_PER_SU` *(static)* — double
- `EFFICIENCY` *(static)* — double
- `RATED_TORQUE_NM` *(static)* — double
- `MIN_UPDATE_INTERVAL_TICKS` *(static)* — int
- `SMALL_CHANGE_INTERVAL_TICKS` *(static)* — int
- `BIG_CHANGE_RPM` *(static)* — int
- `createRpm(ieRpm, maxCreateRpm)` *(static)* — Create speed (unsigned) for an IE speed, integer RPM in [0, maxCreateRpm].
- `capacitySu(ieRpm)` *(static)* — Total stress capacity offered to Create at this IE speed, su.
- `capacityPerCreateRpm(ieRpm, createRpm)` *(static)* — Create's per-RPM capacity value for a source turning at `createRpm` (Create multiplies it by |RPM|).
- `loadTorqueNm(stressSu, ieRpm)` *(static)* — Load torque on the IE side for the stress (su) Create draws from this converter, N·m.
- `stressShareSu(networkStressSu, networkCapacitySu, ownCapacitySu)` *(static)* — This converter's share of its Create network's stress, split by capacity and limited to its own capacity.
- `shouldPushSpeed(currentRpm, targetRpm, ticksSinceLastPush)` *(static)* — Whether a new Create speed should be pushed now (see class doc).

</details>

## HighSpeedConverterBlock

*class* `extends DirectionalKineticBlock implements IBE<HighSpeedConverterBlockEntity>, DrivetrainBlock` · [source](../../src/main/java/net/alexthecreator/immersive_engines/compat/create/HighSpeedConverterBlock.java)

High-Speed Converter block. FACING is the Create side (a Create shaft connects there, like on Create's motor); the
opposite face is the high-speed port. It is never a Create shaft on the high-speed side and never a high-speed part
on the Create side. Status (connected / tripped) is read with the Drivetrain Analyzer; the Create rotation direction
is set with Create's value box on the converter's sides.

<details><summary>Public members (7)</summary>

- `getRotationAxis(state)`
- `hasShaftTowards(world, pos, state, face)`
- `getBlockEntityClass()`
- `getBlockEntityType()`
- `drivetrainComponent(state, pos)`
- `onPlace(state, level, pos, oldState, isMoving)`
- `onRemove(state, level, pos, newState, isMoving)`

</details>

## HighSpeedConverterBlockEntity

*class* `extends GeneratingKineticBlockEntity implements DrivetrainMemberHost, AnalyzerInfoProvider` · [source](../../src/main/java/net/alexthecreator/immersive_engines/compat/create/HighSpeedConverterBlockEntity.java)

High-Speed Converter: the only bridge between the addon's high-speed network and Create's kinetic network.
One direction only: high-speed network → Create. Create rotation never drives the high-speed side.

  
- High-speed side (back face): a massless `RotatingMember` whose resisting torque is the Create load. Being
      massless, it stops instantly when nothing drives it (and so does its Create side).
  
- Create side (FACING): a `GeneratingKineticBlockEntity` turning at the converted speed (see
      `ConverterMath`), direction chosen with Create's rotation-direction selector on the converter's sides.
  
- Overstress: the converter never disconnects. If Create is overstressed, Create stops its machines as usual
      and the converter keeps loading the engine with up to its rated torque, so a too-large Create load can stall
      the engine. The analyzer shows connected / idle / overstressed.

Create speed updates re-propagate the Create network, so they are pushed only on integer change and at most every
`MIN_UPDATE_INTERVAL_TICKS` ticks (going to 0 is immediate).

<details><summary>Public members (13)</summary>

- `MIN_UPDATE_INTERVAL_TICKS` *(static)* — int
- `ieRpm()`
- `createRpm()`
- `loadTorqueNm()`
- `createOverstressed()`
- `addBehaviours(behaviours)`
- `initialize()`
- `tick()`
- `getGeneratedSpeed()`
- `calculateAddedStressCapacity()`
- `addAnalyzerLines(lines)`
- `drivetrainMember()`
- `afterDrivetrainStep()`

</details>

## Unit tests

- `ConverterMathTest`

