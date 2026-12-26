# `net.alexthecreator.immersive_engines.block.entity`

## AirExhaust

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/entity/AirExhaust.java)

Optional air intake and exhaust of an engine, for mods that have such fluids (e.g. Create: The
Factory Must Grow). Air In ports fill a small air buffer the engine draws from while burning fuel; the exhaust it
makes goes into a small buffer Exhaust Out ports drain (overflow is vented, so nothing ever chokes the engine).

<details><summary>Public members (10)</summary>

- `AIR_CAPACITY_MB` *(static)* — int
- `EXHAUST_CAPACITY_MB` *(static)* — int
- `takeAir(demandMb)` — Takes `demandMb` of air (fractions carried over) and returns the share that was there, 0..1.
- `emitExhaust(mb)` — Adds exhaust (first fluid of #immersive_engines:exhaust; nothing if no mod has one).
- `airInputHandler()`
- `exhaustOutputHandler()`
- `airMb()`
- `exhaustMb()`
- `save(registries)`
- `load(tag, registries)`

</details>

## AutomaticClutchBlockEntity

*class* `extends BlockEntity implements MenuProvider` · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/entity/AutomaticClutchBlockEntity.java)

Settings and switching of the automatic clutch. The engaged/disengaged state itself is the blockstate
(ENGAGED, source of truth for topology); this block entity stores the two speeds and the time in the current state.
It reads the speeds the drivetrain simulated in the previous tick, so a trip takes effect one tick later.

<details><summary>Public members (8)</summary>

- `GUI_TITLE` *(static)* — String
- `thresholdRpm()`
- `reconnectRpm()`
- `setThresholdRpm(rpm)` — Sets the disengage speed (clamped); the re-engage speed is pulled down if needed to keep the gap.
- `setReconnectRpm(rpm)`
- `serverTick()`
- `getDisplayName()`
- `createMenu(containerId, playerInventory, player)`

</details>

## CoolantLoop

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/entity/CoolantLoop.java)

One side of the external cooling loop: an **input** tank that only takes `inFluid` (filled by
pipes through a port) and an **output** tank that only gives `outFluid` (drained through a port), with
`transfer` turning input into output 1 : 1. The engine uses Coolant → Hot Coolant, the Radiator Hot Coolant →
Coolant. The handlers are one-way on purpose: nothing can be pushed into an output or pulled out of an input.

<details><summary>Public members (8)</summary>

- `transfer(amountMb)` — Turns up to `amountMb` of input into output; limited by the input and the output room.
- `inputMb()`
- `outputMb()`
- `capacityMb()`
- `inputHandler()` — For the input port: fill only.
- `outputHandler()` — For the output port: drain only.
- `save(registries)`
- `load(tag, registries)`

</details>

## CreativeDynamometerBlockEntity

*class* `extends BlockEntity implements DrivetrainMemberHost` · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/entity/CreativeDynamometerBlockEntity.java)

TESTING consumer: a constant-torque brake. While turning it resists with the set torque (N·m, at its own port);
at rest it holds until the drive exceeds it. Absorbed power = brake torque × ω. Small own inertia.

<details><summary>Public members (13)</summary>

- `MSG_READING` *(static)* — String
- `STEP_NM` *(static)* — double
- `MAX_NM` *(static)* — double
- `INERTIA_KG_M2` *(static)* — double
- `serverTick()`
- `brakeNm()`
- `rpm()`
- `setBrakeNm(brakeNm)`
- `adjustBrake(down)`
- `absorbedTorqueNm()` — Torque currently absorbed, N·m (the brake only acts while turning).
- `sendReading(player)`
- `drivetrainMember()`
- `afterDrivetrainStep()`

</details>

## EngineControllerBlockEntity

*class* `extends BlockEntity implements HeatEmitter, MultiblockController, MenuProvider, DrivetrainMemberHost, DisplayedSpeed, BlockEntityPropeller, BlockEntitySubLev...` · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/entity/EngineControllerBlockEntity.java)

Block entity of an engine controller. Hosts, as separate concerns:

  
- the multiblock structure lifecycle (`MultiblockController`);
  
- the engine runtime (`EngineController`, pure simulation) and its `EngineEnvironment`
      (fuel from the structure's fuel tanks, FE from this block's energy buffer);
  
- persistence, client sync for animations, and the GUI menu data.

All simulation runs server-side. Clients receive only the state and RPM (for animations); the open GUI receives its
values through menu data slots.

<details><summary>Public members (78)</summary>

- `MSG_FORMED` *(static)* — String
- `MSG_ALREADY_FORMED` *(static)* — String
- `MSG_STATUS_UNAVAILABLE` *(static)* — String
- `MSG_MISMATCH` *(static)* — String
- `MSG_UNLOADED` *(static)* — String
- `MSG_IN_USE` *(static)* — String
- `MSG_BROKEN` *(static)* — String
- `MSG_WRONG_ORIENTATION` *(static)* — String
- `MSG_DIRECTION` *(static)* — String: Prefix for "north", "east", ...
- `MSG_RELATIVE` *(static)* — String: Prefix for MultiblockMember.RelativeFacing names in lower case ("front", "back", "left", "right").
- `GUI_TITLE` *(static)* — String
- `ENERGY_CAPACITY_FE` *(static)* — int: Starter energy buffer.
- `COOLANT_CAPACITY_MB` *(static)* — int
- `ENERGY_MAX_INPUT_FE_PER_TICK` *(static)* — int
- `definition()`
- `engineType()`
- `engine()`
- `energyStorage()`
- `isFormed()`
- `isStructureAvailable()` — Whether the formed structure is currently complete and fully loaded.
- `getBlockDirection()` — Exhaust side: the structure's right end.
- `getAirflow()`
- `getThrust()`
- `isActive()` — Only formed engines with a fan make thrust.
- `getPropeller()`
- `facing()`
- `ambientC()` — The air temperature around the engine, °C (cached, see `AmbientTemperature`).
- `surfaceExcessK()`
- `heatShape()`
- `engineTemperatureC()` — Engine temperature for displays: the ambient temperature until the engine has been stepped once.
- `serverTick()`
- `isThrottleRedstoneControlled()` — Whether a formed throttle port currently owns the throttle (GUI/computer throttle commands are refused).
- `setThrottleCommand(throttle)` — Sets the throttle (0..1) from the GUI or a computer; refused while redstone controls it.
- `runningTicks()`
- `successfulStarts()`
- `fuelUsedMb()`
- `fuelMb()`
- `fuelCapacity()`
- `drivetrainMember()`
- `afterDrivetrainStep()`
- `onMemberChanged(memberPos)`
- `onUnformed()` — Structure no longer formed: the engine stops immediately and cannot output power.
- `coolantInputHandler()` — Coolant input for Engine Ports in COOLANT_COLD_IN mode (fill only).
- `coolantOutputHandler()` — Hot Coolant output for Engine Ports in COOLANT_HOT_OUT mode (drain only).
- `airExhaust()`
- `coolantLoop()`
- `fuelInputHandler()` — Fluid input for Engine Ports in FUEL_INPUT mode (and the formed fuel tank): the engine's fuel, or null when not formed.
- `absorbMember(offset, original, blockEntity)`
- `restoreMember(offset, original, blockEntity)`
- `afterRelease()`
- `useItemOnPart(offset, original, stack, player, hand, hit)` — Maintenance hatch: Engine Oil / Repair Kit.
- `useWithoutItemOnPart(offset, original, player, hit)` — Maintenance hatch, empty hand: the maintenance screen (was the service report).
- `partFluidHandler(offset, original, side)`
- `BUTTON_START` *(static)* — int
- `BUTTON_STOP` *(static)* — int
- `BUTTON_THROTTLE_DOWN` *(static)* — int
- `BUTTON_THROTTLE_UP` *(static)* — int
- `handleButton(buttonId)` — Handles a GUI button.
- `start()` — Server-side start request; only possible on a formed, fully loaded structure.
- `service(player, hand, stack)` — Uses a service item from the Maintenance Hatch.
- `serviceFromScreen(player, part)` — From the maintenance screen: repairs `part` with one Engine Repair Kit, or changes the oil (`part` null) with one Engine Oil, taken from anywhere in the player's inventory (free in creative).
- `maintenanceData()` — Live values for the maintenance screen, see `MaintenanceMenu`.
- `onUse(player)`
- `getDisplayName()`
- `createMenu(containerId, playerInventory, player)`
- `getUpdateTag(registries)` — Sent on chunk load and with every block update: only what clients need for animations.
- `getUpdatePacket()`
- `setRemoved()`
- `setDisplayedRpm(rpm)` — Ponder: show this crank speed without a simulation behind it (see `DisplayedSpeed`).
- `setDisplayedState(state)` — Ponder: show this engine state (drives state-dependent animations such as cranking-only parts).
- `clientTick()` — Client tick: advances the crank angle from the last synced RPM (no simulation on the client).
- `getCrankAngle(partialTick)` — Client: crankshaft angle in radians, interpolated for smooth rendering.
- `getClientState()` — Client: last synced engine state (for state-dependent animations/effects).
- `getClientStateSeconds(partialTick)` — Client: time since the synced state last changed, in seconds (interpolated).
- `getClientSoundFactor()` — Client: engine sound multiplier from installed insulation upgrades.
- `upgradeInventory()`
- `getClientLoad()`
- `getClientRpm()` — Client: last synced crankshaft speed in RPM.

</details>

## EngineEnergyStorage

*class* `extends EnergyStorage` · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/entity/EngineEnergyStorage.java)

FE buffer for the electric starter. Externally it only accepts energy (cables/batteries cannot pull it back out);
the engine consumes it internally through `consume`.

<details><summary>Public members (2)</summary>

- `receiveEnergy(toReceive, simulate)`
- `consume(amount, simulate)`

</details>

## EnginePortBlockEntity

*class* `extends SmartBlockEntity implements IHaveGoggleInformation` · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/entity/EnginePortBlockEntity.java)

Engine Port block entity: holds the port's `EnginePortKind` (what it is formed into). It also exists because Create's fluid pipes only connect to (and
pumps only push into) positions that have a block entity (`FluidPropagator.hasFluidCapability` in Create
6.0.10); the port's fluid/energy handlers are still the block capabilities in `IECapabilities`.

A Create `SmartBlockEntity` (Create is required) with no behaviours, so that with Create: Power Grid
installed the block entity type creates `compat/powergrid/ElectricEnginePortBlockEntity` instead, which adds
Power Grid's electric and thermal behaviours (wire terminals for the 12 V starter circuit). It only ticks then.

Create goggles show the port's mode and sub-mode (from the blockstate), or for a Radiator port its
role and the radiator's tank behind it.

<details><summary>Public members (6)</summary>

- `KIND` *(static)* — ModelProperty<EnginePortKind>: Client model data: the port's kind, which picks its formed look (see `EnginePortBakedModel`).
- `addBehaviours(behaviours)`
- `kind()` — What the port is formed into (meaningful only while formed; `EnginePortKind#ENGINE` otherwise).
- `setKind(kind)` — Sets the kind on formation (server); saved, and synced so the client picks the matching formed look.
- `getModelData()`
- `addToGoggleTooltip(tooltip, isPlayerSneaking)`

</details>

## EngineUpgradeInventory

*class* `extends ItemStackHandler` · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/entity/EngineUpgradeInventory.java)

The engine controller's `EngineUpgrades#SLOTS` upgrade slots, with the rules shared by the server
and the client menu: only engine upgrades, one type per slot (so at most three types — no turbo in every slot), and
at most `EngineUpgrade#maxCount()` of a type (Insulation 4, the others 1). Not exposed as a capability:
upgrades go in by hand through the GUI.

<details><summary>Public members (5)</summary>

- `isItemValid(slot, stack)`
- `maxCount(stack)` *(static)* — How many of this stack one upgrade slot may hold (0 for non-upgrades).
- `getSlotLimit(slot)`
- `upgrades()` — What is installed, as the simulation sees it.
- `summarize(stacks)` *(static)* — Upgrades described by these stacks (also used by the client screen on the menu's slots).

</details>

## FuelTankBlockEntity

*class* `extends BlockEntity` · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/entity/FuelTankBlockEntity.java)

Engine Fuel Tank storage. Exposed as a NeoForge fluid handler capability (pipes, buckets) and drained by the engine
controller while its multiblock is formed. Accepts every engine fuel (`IETags.Fluids#ENGINE_FUEL`); the engine it belongs to burns only its own.
The fuel belongs to this block: it survives forming/unforming, but is lost if the tank block is broken.

<details><summary>Public members (5)</summary>

- `CAPACITY_MB` *(static)* — int
- `isFuel(stack)` *(static)*
- `fluidHandler()`
- `fuelAmountMb()`
- `drainFuel(amountMb, simulate)` — Drains fuel for combustion.

</details>

## GearboxControllerBlockEntity

*class* `extends BlockEntity implements MultiblockController, MenuProvider, DrivetrainMemberHost, AnalyzerInfoProvider` · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/entity/GearboxControllerBlockEntity.java)

Block entity of both gearbox controllers. Separate concerns:

  
- structure lifecycle (`MultiblockController`, same framework as engines; Andesite Casings become
      Multiblock Parts while formed);
  
- ratio choice (`RatioControl`: compound selector or CVT, chosen by `GearboxKind`);
  
- drivetrain: input and output are **two separate networks**. The controller is the input-side member (gear
      inertia, spin loss and the clutch reaction r·τ); the output port is the output-side member (it receives τ).
      τ comes from the built-in centrifugal clutch with freewheel (`GearboxMath#couplingTorqueOutNm`), computed
      once per tick before the networks are stepped. A ratio change therefore never rebuilds a network.

Server-authoritative: the target RPM is set through the menu (validated, clamped) or a computer.

<details><summary>Public members (47)</summary>

- `MSG_FORMED` *(static)* — String
- `MSG_ALREADY_FORMED` *(static)* — String
- `MSG_STATUS_UNAVAILABLE` *(static)* — String
- `MSG_MISMATCH` *(static)* — String
- `MSG_UNLOADED` *(static)* — String
- `MSG_IN_USE` *(static)* — String
- `MSG_BROKEN` *(static)* — String
- `ANALYZER` *(static)* — String
- `GUI_TITLE_PREFIX` *(static)* — String
- `DEFAULT_TARGET_RPM` *(static)* — int
- `INERTIA_KG_M2` *(static)* — double: Gear train inertia seen at the input shaft.
- `OUTPUT_INERTIA_KG_M2` *(static)* — double: Output shaft and clutch drum inertia.
- `OUTPUT_DRAG_NM` *(static)* — double: Output shaft bearing drag, N·m (+ `OUTPUT_DRAG_NM_PER_KRPM` per 1000 RPM).
- `OUTPUT_DRAG_NM_PER_KRPM` *(static)* — double
- `kind()`
- `definition()`
- `isFormed()`
- `isStructureAvailable()`
- `facing()`
- `inputPos()`
- `outputPos()`
- `inputSide()`
- `outputSide()`
- `ratio()` — Output speed / input speed.
- `ratioControl()`
- `targetRpm()`
- `inputRpm()`
- `outputRpm()`
- `clutchTorqueOutNm()`
- `clutchState()` — OPEN = nothing transmitted (below engagement speed, or the output overruns: freewheel).
- `lossW()` — Gear spin loss plus clutch slip loss, W.
- `setTargetRpm(rpm)` — Server-side: sets the target output speed (clamped to 0..`GearboxMath#MAX_TARGET_RPM`).
- `clutchMode()` — The clutch mode: STANDARD for fast engines, HEAVY_DUTY for slow high-torque ones.
- `cycleClutchMode()` — Server-side: switches to the next clutch mode (GUI button).
- `isTargetOutOfRange()` — True when the target cannot be reached with the available ratios (the range end is used).
- `serverTick()`
- `outputHost()` — Host of the output-side member; resolved by the topology view at the output port position.
- `drivetrainMember()`
- `afterDrivetrainStep()`
- `onMemberChanged(memberPos)`
- `onUnformed()`
- `onUse(player)`
- `addAnalyzerLines(lines)`
- `fmtRatio(ratio)` *(static)*
- `stagesText()` — "24:36 + direct" for the mechanical gearbox, "variable" for the CVT.
- `getDisplayName()`
- `createMenu(containerId, playerInventory, player)`

</details>

## GoggleLines

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/entity/GoggleLines.java)

Lines for Create's goggle overlay (`IHaveGoggleInformation#addToGoggleTooltip`), indented like Create's own
(catnip `LangBuilder#forGoggles`). Client-only use: the overlay only asks on the client.

<details><summary>Public members (3)</summary>

- `KEY` *(static)* — String
- `title(tooltip, text)` *(static)* — Header line (white), e.g.
- `line(tooltip, indent, text, color)` *(static)* — Indented value line.

</details>

## IEBlockEntities

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/entity/IEBlockEntities.java)

Block entity type registrations (deferred register): every block entity type of the mod, including the optional-mod ones.

<details><summary>Public members (14)</summary>

- `BLOCK_ENTITY_TYPES` *(static)* — DeferredRegister<BlockEntityType<?>>
- `ENGINE_CONTROLLER` *(static)* — Supplier<BlockEntityType<EngineControllerBlockEntity>>: Shared by all engine controller blocks: those of every registered engine type (`EngineTypes`; addons register theirs in their constructor).
- `GEARBOX_CONTROLLER` *(static)* — Supplier<BlockEntityType<GearboxControllerBlockEntity>>: Shared by both gearbox controllers (the block decides the kind).
- `AUTOMATIC_CLUTCH` *(static)* — Supplier<BlockEntityType<AutomaticClutchBlockEntity>>
- `CREATIVE_DYNAMOMETER` *(static)* — Supplier<BlockEntityType<CreativeDynamometerBlockEntity>>
- `RADIATOR_CONTROLLER` *(static)* — Supplier<BlockEntityType<RadiatorControllerBlockEntity>>
- `ALTERNATOR` *(static)* — Supplier<BlockEntityType<com.simibubi.create.foundation.blockEntity.SmartBlockEntity>>: Create: Power Grid only (null without it).
- `HIGH_SPEED_CONVERTER` *(static)* — Supplier<BlockEntityType<HighSpeedConverterBlockEntity>>: Create kinetic block entity (Create is a required dependency; the class lives in compat/create).
- `HIGH_SPEED_LARGE_PROPELLER` *(static)* — Supplier<BlockEntityType<HighSpeedLargePropellerBlockEntity>>: Sable propeller actor + drivetrain member (Sable is a required dependency; the class lives in compat/sable).
- `GIGANTIC_PROPELLER` *(static)* — Supplier<BlockEntityType<GiganticPropellerBlockEntity>>
- `ENGINE_PORT` *(static)* — Supplier<BlockEntityType<EnginePortBlockEntity>>: Data-less; lets Create pipes connect to Engine Ports (see `EnginePortBlockEntity`).
- `FUEL_TANK` *(static)* — Supplier<BlockEntityType<FuelTankBlockEntity>>
- `MULTIBLOCK_PART` *(static)* — Supplier<BlockEntityType<MultiblockPartBlockEntity>>: Multiblock Part: multiblock id + offset from the controller.
- `register(eventBus)` *(static)*

</details>

## IECapabilities

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/entity/IECapabilities.java)

NeoForge capabilities exposed by this mod (common side):

  
- The engine controller accepts no energy: FE reaches the starter buffer only through an Engine
      Port in ENERGY_INPUT mode (or Power Grid wiring / the built-in alternator upgrade).
  
- Fluid handler (`Capabilities.FluidHandler.BLOCK`) on the Engine Fuel Tank, all sides — gasoline only.
  
- Engine Port, all sides, only while its engine is formed: FUEL_INPUT mode → the engine's fuel tank handler;
      ENERGY_INPUT mode → the controller's starter buffer. The port invalidates its capability cache whenever its
      mode or formed state changes.

The port's FE input goes through `PowerGridCompat.mayOfferEnergy`: without Create: Power Grid (or with its
`powerGrid.allowPlainFe` config) they answer every side as before; with it they answer only towards this mod's
Creative Energy Source: electricity comes by wiring the energy port directly (compat/powergrid).

<details><summary>Public members (1)</summary>

- `register(event)` *(static)*

</details>

## MultiblockPartBlockEntity

*class* `extends BlockEntity` · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/entity/MultiblockPartBlockEntity.java)

The small block entity of a `MultiblockPartBlock`: which multiblock it belongs to and its
controller-local offset `(right, up, back)`. The structure facing is the part's blockstate `facing`, so
rotations (structure templates, Sable ship disassembly) stay correct although block-entity data is never rotated.
From these three the part knows its controller and its original block (the structure file's state).

Synced to clients (chunk data + update packet) for rendering: `getModelData()` tells the part model which
cell of the split model (or which original block model) to draw.

<details><summary>Public members (13)</summary>

- `PART` *(static)* — ModelProperty<PartInfo>: Client model data: what this part draws.
- `setup(multiblock, offset)` — Set once, right after the part replaced its original block.
- `multiblockId()`
- `offset()`
- `definition()`
- `facing()`
- `member()`
- `originalState()` — The structure file's block at this position, in world orientation; null if unknown (no data yet).
- `controllerPos()`
- `controller()` — The formed controller owning this part (it must face the same way and own this definition), or null.
- `getUpdateTag(registries)`
- `getUpdatePacket()`
- `getModelData()`

</details>

## RadiatorControllerBlockEntity

*class* `extends BlockEntity implements MultiblockController, HeatEmitter, AnalyzerInfoProvider, IHaveGoggleInformation` · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/entity/RadiatorControllerBlockEntity.java)

Radiator Controller block entity: owns the Radiator's two tanks (`CoolantLoop`: Hot Coolant in →
Coolant out) and cools hot coolant back every tick while the structure is formed and complete, at
`ExternalCooling#radiatorW` (scaled by the ambient temperature and, on a moving Sable ship, the airflow).
The input port (back face, top centre) takes Hot Coolant, the output port (back face, bottom centre) gives Coolant.

Tank levels and cooling power are synced to the client for Create's goggle overlay (here and on the
two ports); a formed right-click does nothing.

<details><summary>Public members (23)</summary>

- `CAPACITY_MB` *(static)* — int
- `INPUT_PORT_MODE` *(static)* — EnginePortMode
- `OUTPUT_PORT_MODE` *(static)* — EnginePortMode
- `isFormed()`
- `isStructureAvailable()`
- `facing()`
- `loop()`
- `lastCooledMb()` — Hot Coolant cooled back in the last tick, mB.
- `coolingW()` — Heat rejected, W (averaged); on the client the last synced value.
- `surfaceExcessK()` — Its core is about as hot as the Hot Coolant (`ExternalCooling#HOT_COOLANT_C` °C) while it works at full capacity; less as it rejects less (heat felt with Cold Sweat).
- `heatShape()`
- `capacityW()` — What this radiator could reject right now, W.
- `serverTick()`
- `portHandler(portPos)` — Fluid handler for a formed radiator port at `portPos`: input (Hot Coolant in) or output (Coolant out).
- `portRole(portPos)` — Which of this radiator's ports is at `portPos` (works on the client too).
- `onMemberChanged(memberPos)`
- `onUnformed()`
- `resetPortLooks(level, controllerPos, facing)` *(static)* — After `MultiblockFormation#release`: ports still showing a radiator look go back to POWER_OUTPUT, so a port reused in an engine does not start in a coolant mode.
- `onUse(player)`
- `addToGoggleTooltip(tooltip, isPlayerSneaking)`
- `addAnalyzerLines(lines)`
- `getUpdateTag(registries)`
- `getUpdatePacket()`

</details>

