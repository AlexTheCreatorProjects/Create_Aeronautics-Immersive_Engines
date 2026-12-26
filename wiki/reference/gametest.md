# `net.alexthecreator.immersive_engines.gametest`

## AlternatorGameTests

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/gametest/AlternatorGameTests.java)

Alternator (Create: Power Grid only): an engine drives it through the high-speed drivetrain into a real Power Grid
Creative Voltage Source at 12.6 V acting as a battery. Power Grid types are only touched through `PowerGridTestSupport`; without Power Grid every
test logs "skipped" and passes (the alternator is not even registered then).

Layout as in NetworkGameTests: right port (1,1,2) → gearbox (0,1,2) → shaft along Z (0,1,3) → alternator
(0,1,4) facing SOUTH (shaft in at its north/back face, terminals on its south face).

<details><summary>Public members (4)</summary>

- `engineDrivenAlternatorChargesABatteryAndTheLoadBrakesTheEngine(helper)` *(static)*
- `standingAlternatorBlocksReverseCurrentFromABattery(helper)` *(static)*
- `shortCircuitedAlternatorDragsAnIdlingEngineDown(helper)` *(static)* — A dead short pulls the idling engine below its idle speed (the load reaches the crank).
- `alternatorLightsALightBulb(helper)` *(static)* — User report: a light bulb on the alternator read 0 A.

</details>

## ClimateGameTests

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/gametest/ClimateGameTests.java)

The engine's ambient temperature comes from the optional climate mods, else 15 °C.

<details><summary>Public members (2)</summary>

- `engineUsesTheClimateModsTemperature(helper)` *(static)*
- `hotEngineWarmsNearbyEntities(helper)` *(static)* — With Cold Sweat: a cold engine gives no heat; a hot one warms a nearby mob through exactly one engine block (the nearest, so the whole engine radiates without counting many times), and not from far away.

</details>

## CreateConverterGameTests

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/gametest/CreateConverterGameTests.java)

Real Create interop: engine port (1,1,2) → gearbox (0,1,2) → High-Speed Converter (0,1,3, Create side south) →
Create shaft (0,1,4) → Create encased fan (0,1,5, stress impact 2 su/RPM).

<details><summary>Public members (2)</summary>

- `converterDrivesCreateWithinItsLimitsAndCreateLoadsTheEngine(helper)` *(static)*
- `stoppedHighSpeedSideLeavesCreateStill(helper)` *(static)*

</details>

## DieselEngineGameTests

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/gametest/DieselEngineGameTests.java)

The diesel I4 and per-engine fuels, in the world (real capabilities, server ticker).

<details><summary>Public members (4)</summary>

- `dieselEngineFormsAndRunsOnDiesel(helper)` *(static)*
- `gasolineEngineRefusesDiesel(helper)` *(static)*
- `wrongFuelFromATankIsKeptAndReported(helper)` *(static)* — A tank filled with gasoline before forming keeps it (nothing is lost); the diesel then reports the wrong fuel.
- `otherModsFuelsAreAccepted(helper)` *(static)* — Other mods' fuels through the common c: tags (Create: Diesel Generators when installed).

</details>

## DrivetrainControlGameTests

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/gametest/DrivetrainControlGameTests.java)

in-world tests: gearboxes in a drivetrain, redstone control/output ports, recipe conditions, fuel tag and
the optional ComputerCraft peripheral. Engine as in `EngineGameTests` (controller (2,1,1) facing north; its
left port slot (3,1,2) faces east, its right port slot (1,1,2) faces west).

<details><summary>Public members (17)</summary>

- `mechanicalGearboxReducesToTheTargetAndConservesTheRelation(helper)` *(static)*
- `advancedGearboxTracksTheTargetClosely(helper)` *(static)*
- `advancedGearboxDoesNotOvershootWhenTheEngineRevsUp(helper)` *(static)*
- `advancedGearboxHoldsATargetBelowItsRatioRange(helper)` *(static)*
- `breakingAGearboxCasingUnformsTheGearboxAndRestoresAndesiteCasings(helper)` *(static)*
- `portModeOnlySwitchesOnAnAssembledEngine(helper)` *(static)*
- `clutchStaysOpenAtIdleAndFreewheelsWhenTheEngineStops(helper)` *(static)*
- `redstoneStartStopIsEdgeTriggered(helper)` *(static)*
- `redstoneControlPortTakesSignalsFromAnySide(helper)` *(static)* — A control port takes redstone from any side, here from below.
- `redstoneThrottleOwnsTheThrottle(helper)` *(static)*
- `redstoneOutputReportsRunning(helper)` *(static)*
- `configuredRecipesAreLoaded(helper)` *(static)*
- `anyGasolineTaggedFluidIsAccepted(helper)` *(static)*
- `computerCraftPeripheralsWhenPresent(helper)` *(static)*
- `chainedGearboxesRunSmoothlyIntoALargePropeller(helper)` *(static)*
- `chainedGearboxesRunSmoothlyIntoAGiganticPropellerHub(helper)` *(static)*
- `gearboxOutputWithoutLoadFollowsTheInput(helper)` *(static)* — A gearbox with nothing on its output: the output shaft follows ratio × input, and once the engine stops it coasts to rest by itself (it used to keep its last speed forever: no drag on a free output).

</details>

## ElectricTurbofanGameTests

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/gametest/ElectricTurbofanGameTests.java)

The Electric Engine and the Turbofan in the world.

<details><summary>Public members (3)</summary>

- `electricEngineRunsOnItsEnergyBuffer(helper)` *(static)*
- `electricEngineStopsPullingWithoutEnergy(helper)` *(static)*
- `turbofanSpoolsUpAndMakesThrust(helper)` *(static)*

</details>

## EngineGameTests

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/gametest/EngineGameTests.java)

In-world engine tests: fuel/energy go in through the real NeoForge capabilities, the engine runs on the server
ticker. Run with ./gradlew runGameTestServer.

<details><summary>Public members (8)</summary>

- `startsRunsAndStopsWhenAPartBreaks(helper)` *(static)*
- `crankingWithoutFuelStalls(helper)` *(static)*
- `startIsRefusedWithoutEnergy(helper)` *(static)*
- `controllerRefusesEnergyButAnEnergyPortTakesIt(helper)` *(static)* — The controller itself takes no energy; an energy port does (plain FE only without Power Grid, see compat/powergrid).
- `fuelTankRejectsNonGasoline(helper)` *(static)*
- `energyCannotBeExtractedByCables(helper)` *(static)*
- `engineStateSurvivesSaveAndLoad(helper)` *(static)*
- `formingTheEngineGrantsEngineAssembledAdvancement(helper)` *(static)* — The multiblock_formed trigger for the I4 grants "engine_assembled" (trigger registered, JSON valid).

</details>

## EngineUpgradeGameTests

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/gametest/EngineUpgradeGameTests.java)

Engine upgrade slots, persistence and the built-in alternator in a real world.

<details><summary>Public members (4)</summary>

- `upgradeSlotsAllowThreeTypesAndPerTypeLimits(helper)` *(static)*
- `upgradesSurviveSaveAndLoad(helper)` *(static)*
- `builtInAlternatorRechargesTheStarterBufferWhileRunning(helper)` *(static)*
- `guiUpgradeSlotsEnforcePerTypeLimits(helper)` *(static)* — (user report: 4 of every upgrade fit through the GUI): the menu's upgrade slots enforce the limits.

</details>

## FluidResistanceGameTests

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/gametest/FluidResistanceGameTests.java)

Flowing fluids must not wash away this mod's blocks (formed parts, shafts, converter, ...).

<details><summary>Public members (2)</summary>

- `everyStateOfEveryBlockHoldsBackFluids(helper)` *(static)* — Every state of every block we register (except our fluids) blocks fluids, i.e.
- `waterDoesNotWashAwayAShaft(helper)` *(static)* — In the world: a High-Speed Shaft (thin hitbox) next to a water source survives the flow.

</details>

## GiganticPropellerGameTests

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/gametest/GiganticPropellerGameTests.java)

Gigantic Propeller. Template 11×5×9: the I4 at the default position (controller (2,1,1) facing NORTH),
a power port on its left side (3,1,2) facing east, and the gigantic propeller to the east of it.

<details><summary>Public members (5)</summary>

- `housingFormsFacingUpAndUnformsWhenACasingBreaks(helper)` *(static)*
- `housingDoesNotFormWithAMissingCasing(helper)` *(static)*
- `engineDrivesTheGiganticRotorWithTheLargePropellersLoad(helper)` *(static)* — One I4 at full throttle drives a 16-block rotor directly.
- `overspeedShattersTheRotorButKeepsTheHousing(helper)` *(static)*
- `giganticRotorLiftsAnAssembledShip(helper)` *(static)* — Real Sable assembly: engine → shafts → gearbox → gigantic propeller facing UP with a 16-block rotor, started on the ground, assembled, lifted into free air; the rotor's thrust must lift the whole ship, the rotor item ...

</details>

## MaintenanceGameTests

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/gametest/MaintenanceGameTests.java)

In-world tests: servicing through the Maintenance Hatch, its rules, and persistence of condition/oil.

<details><summary>Public members (4)</summary>

- `repairKitAndOilServiceTheEngineThroughTheHatch(helper)` *(static)*
- `noServiceWhileTheEngineRuns(helper)` *(static)*
- `hatchOfAnUnformedEngineDoesNothing(helper)` *(static)*
- `conditionAndOilSurviveSaveAndLoad(helper)` *(static)*

</details>

## MarineDieselGameTests

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/gametest/MarineDieselGameTests.java)

The Gigantic Marine Diesel structure in the world.

<details><summary>Public members (5)</summary>

- `marineDieselFormsWithPortsOnTheBottomLayer(helper)` *(static)*
- `marineDieselRejectsPortsAboveTheBottomLayer(helper)` *(static)*
- `marineDieselTakesDieselOnly(helper)` *(static)*
- `anI4StartsTheMarineDieselThroughAGearbox(helper)` *(static)*
- `togglingAClutchOnTheMarineDieselCreatesNoSpeed(helper)` *(static)* — Toggling a clutch between a gearbox and the marine diesel's flywheel must not create speed.

</details>

## MultiblockGameTests

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/gametest/MultiblockGameTests.java)

In-world tests of I4 formation/disassembly (members become Multiblock Parts while formed). Registered
only when GameTests are enabled (dev runs; see the gameTestServer run in build.gradle) — never in production.
Template: data/.../structure/empty_5x5x9.nbt (all air). Run with: ./gradlew runGameTestServer

<details><summary>Public members (15)</summary>

- `formsWhenComplete(helper)` *(static)*
- `doesNotFormWhenAPartIsMissing(helper)` *(static)*
- `doesNotFormWithAWrongPart(helper)` *(static)*
- `doesNotFormWithWrongHatchFacing(helper)` *(static)* — Exact matching: the hatch from the structure file faces rearwards; facing the front is the "wrong way".
- `formedPartsUseDataDrivenHitboxes(helper)` *(static)* — Part hitboxes come from the hand-written formed_shapes/multiblock file (cylinder: 3..13 x 1..15 px).
- `formingTurnsMembersIntoParts(helper)` *(static)* — Forming turns every member except Engine Ports into a Multiblock Part that knows its multiblock, offset and original block; parts do not block light or occlude; disassembly restores the original blocks.
- `brokenPartDropsItsOriginalBlock(helper)` *(static)* — A broken part drops its original block (here with the right tool), the rest is restored exactly.
- `breakingAPartDisassemblesImmediately(helper)` *(static)*
- `replacingAPartDisassemblesImmediately(helper)` *(static)*
- `removingTheControllerReleasesAllParts(helper)` *(static)*
- `rotatingTheControllerReleasesAllParts(helper)` *(static)*
- `canReformAfterRepair(helper)` *(static)*
- `fuelMovesIntoTheEngineAndBack(helper)` *(static)* — Fuel moves from the tank into the engine when forming and back into the restored tank on disassembly.
- `orphanedPartsHealAndAreClaimable(helper)` *(static)* — A part whose controller no longer owns it heals into its original block and does not block re-forming.
- `periodicCheckKeepsAValidStructureFormed(helper)` *(static)*

</details>

## NetworkGameTests

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/gametest/NetworkGameTests.java)

In-world high-speed network tests. The I4 is built like in `EngineGameTests`: controller at (2,1,1) facing
north, engine extends south (+z), the engine's right side is west (x=1), its left side east (x=3).
Port slot local (right=1, back=1) is world (1,1,2); its outer face points west to (0,1,2). The template is 5 wide,
so drivetrains leave the port through a gearbox at (0,1,2) and run south along x=0.

<details><summary>Public members (12)</summary>

- `outputPortDrivesThroughGearboxAndShaftAndBreakingTheShaftDisconnects(helper)` *(static)*
- `shaftDoesNotConnectThroughItsSide(helper)` *(static)*
- `casingAndNonOutputPortDoNotTransmit(helper)` *(static)*
- `createPipesConnectToAFuelPortAndFillTheTank(helper)` *(static)*
- `portIsNotAcceptedUnderTheCylinders(helper)` *(static)*
- `twoOutputPortsAreTheSameCrankshaft(helper)` *(static)*
- `fuelAndEnergyInputPortsFeedTheEngine(helper)` *(static)*
- `manualClutchDisconnectsAndReconnects(helper)` *(static)*
- `redstoneClutchFollowsSignal(helper)` *(static)* — Redstone mode: any signal disengages, no signal engages; manual mode ignores the signal.
- `loadBehindAStoppedEngineLoadsTheDrivingEngine(helper)` *(static)* — Two engines side by side (template 11 wide): A (controller (2,1,1)) left port (3,1,2) → shafts x=4..6 → B's right port (7,1,2); B (controller (8,1,1), off) left port (9,1,2) → load (10,1,2).
- `engagingAManualClutchNextToATrippedAutomaticClutchDoesNotReconnectIt(helper)` *(static)*
- `automaticClutchTripsAboveThresholdAndReengagesBelowIt(helper)` *(static)*

</details>

## PowerGridGameTests

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/gametest/PowerGridGameTests.java)

Create: Power Grid on the Engine Port, with real Power Grid blocks: Device Connector looked
up by id; Creative Voltage Source and copper wires through compat/powergrid/PowerGridTestSupport (this class must not
reference Power Grid types). Without Power Grid (-Pie_powergrid_runtime=false) each test logs "skipped" and passes;
the plain-FE path is covered by the existing engine/network tests.

<details><summary>Public members (8)</summary>

- `plainFeAndTheDeviceConnectorAreRefusedByDefault(helper)` *(static)*
- `directlyWiredPortAt12VoltsChargesAtTheBalancedRate(helper)` *(static)*
- `directlyWiredPortChargesJustAbovePullIn(helper)` *(static)*
- `directlyWiredPortIgnoresTooLowVoltage(helper)` *(static)*
- `chargingAt24VoltsOverheatsAndDestroysThePort(helper)` *(static)*
- `farTooHighVoltageDestroysAnIdlePortWithAFullBuffer(helper)` *(static)*
- `kilovoltsDestroyThePortAtOnce(helper)` *(static)*
- `wiresAreDroppedWhenThePortLeavesEnergyMode(helper)` *(static)*

</details>

## PropellerGameTests

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/gametest/PropellerGameTests.java)

Large propeller: engine port (1,1,2) → gearbox (0,1,2) → propeller (0,2,2), facing UP (port on its bottom face).
The Sable tests use the real Sable 2.0.6 runtime: `SubLevelAssemblyHelper#assembleBlocks` is the same call
Simulated/Aeronautics' Physics Assembler makes, and `SubLevelAssemblyHelper#moveBlocks` with a rotation is
what their disassembly does.

<details><summary>Public members (6)</summary>

- `engineDrivesThePropellerWhichLoadsItAndPointsItsThrust(helper)` *(static)*
- `overspeedFatigueReplacesThePropellerWithTheMountOnce(helper)` *(static)*
- `runningEngineSurvivesShipAssemblyAndThePropellersLiftTheShip(helper)` *(static)*
- `propellersPushingTowardsTheirBackDriveTheShipDown(helper)` *(static)*
- `formedEngineSurvivesARotatedDisassembly(helper)` *(static)*
- `largePropellerKeepsFatigueOnItsItemAndRepairKitsRepairIt(helper)` *(static)* — A broken-out propeller keeps its blade fatigue on the item; a repair kit takes off 25 %, only when stopped.

</details>

## RadiatorGameTests

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/gametest/RadiatorGameTests.java)

The Radiator multiblock and the external cooling loop with an engine.

<details><summary>Public members (5)</summary>

- `radiatorFormsWithOneWayPortsAndCoolsHotCoolant(helper)` *(static)*
- `engineAndRadiatorFormACoolingLoop(helper)` *(static)* — Full loop: an engine (cold-in and hot-out ports) and a radiator, with the test moving the fluids each tick like pumps and pipes would.
- `formingConnectsAdjacentCreatePipes(helper)` *(static)* — fix: a Create pipe running past a radiator port connects to it when the radiator forms (members are formed before the controller, so the port's own neighbour updates came too early; forming now refreshes them).
- `breakingTheRadiatorResetsPortModes(helper)` *(static)* — Breaking a formed radiator resets its ports' look modes, so a reused port starts in Power Output.
- `workingRadiatorWarmsNearbyEntities(helper)` *(static)* — With Cold Sweat: an idle radiator gives no heat, one cooling Hot Coolant warms a mob next to it.

</details>

## TestFuels

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/gametest/TestFuels.java)

Fuels for GameTests (the mod has none of its own). The first source fluid in the engine fuel tags,
which come from other mods through the common c: tags — in the dev runtime Create: Diesel Generators. The GameTests
that burn fuel therefore need such a mod installed (all four `gameTest*` setups include it).

## TestLoad

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/gametest/TestLoad.java)

A drivetrain load for GameTests: a High-Speed Large Propeller off a ship (no thrust is applied, but it absorbs
`PropellerMath.loadTorqueNm`: bearing friction plus a load that grows with the square of the speed, ≈ 8 N·m at
1000 RPM, ≈ 29 N·m at 2500 RPM, ≈ 68 N·m at 4000 RPM). Its port is the back face, so it is placed with its front
pointing away from the drivetrain.

