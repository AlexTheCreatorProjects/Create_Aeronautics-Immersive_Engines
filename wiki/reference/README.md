# Class reference

Generated from the Javadoc of every class (`WikiGen`). Each page lists the classes of one package with their
class comment and public members. For how the parts work together, start with the guides in the wiki root.

| Package | Classes |
|---|---|
| [(root)](root.md) | ImmersiveEngines |
| [advancement](advancement.md) | EngineServicedTrigger, IECriteriaTriggers, MultiblockFormedTrigger |
| [api](api.md) | ImmersiveEnginesApi |
| [api.drivetrain](api.drivetrain.md) | AnalyzerInfoProvider, DrivetrainBlock, DrivetrainComponent, DrivetrainMemberHost, DrivetrainNode, DrivetrainPort, NetworkStatus, PortLayouts, RotatingMember |
| [api.engine](api.engine.md) | EngineDefinition, EngineInfo, EngineNotice, EngineRuntimes, EngineState, EngineType, EngineTypes, EngineUnits, EngineUpgrade, EngineVoice, ThrustModel |
| [api.multiblock](api.multiblock.md) | PortSlot, RelativeFacing |
| [block](block.md) | IEBlocks |
| [block.custom](block.custom.md) | AlternatorBlock, ClutchControlMode, EngineControllerBlock, EnginePortBlock, EnginePortKind, EnginePortMode, FacingBlock, FormedMemberBlock, FuelTankBlock, GearboxControllerBlock, HighSpeedAutomaticClutchBlock, HighSpeedAxisBlock, HighSpeedClutchBlock, HighSpeedGearboxBlock, HighSpeedShaftBlock, HorizontalFacingBlock, LargePropellerMountBlock, MaintenanceHatchBlock, MultiblockPartBlock, RadiatorControllerBlock |
| [block.entity](block.entity.md) | AirExhaust, AutomaticClutchBlockEntity, CoolantLoop, EngineControllerBlockEntity, EngineEnergyStorage, EnginePortBlockEntity, EngineUpgradeInventory, FuelTankBlockEntity, GearboxControllerBlockEntity, GoggleLines, IEBlockEntities, IECapabilities, MultiblockPartBlockEntity, RadiatorControllerBlockEntity |
| [client](client.md) | IEClientEvents, ImmersiveEnginesClient, MultiblockProblemHighlights |
| [client.render](client.render.md) | CasingConnectedTextures, EngineAnimationRenderer, EngineMovingPartsVisual, EngineVisuals, MovingPartTransform |
| [client.render.animation](client.render.animation.md) | EngineAnimationContext, EngineFlywheelApi, IEEngineAnimations, PartAnimation |
| [client.render.model](client.render.model.md) | EnginePortBakedModel, EnginePortGeometry, MultiblockPartBakedModel, MultiblockPartGeometry, SplitCellBakedModel, SplitCellGeometry |
| [client.render.rotor](client.render.rotor.md) | RotorModels, RotorRenderer, RotorTransform, RotorVisual |
| [client.screen](client.screen.md) | AutomaticClutchScreen, EngineControllerScreen, GearboxScreen, GiganticPropellerScreen, MaintenanceScreen, PortModeScreen, VanillaGui |
| [client.sound](client.sound.md) | EngineLoopSound, EngineSounds, EngineSynthSound, EngineSynthStream |
| [compat.climate](compat.climate.md) | AmbientTemperature |
| [compat.coldsweat](compat.coldsweat.md) | ColdSweatCompat, ColdSweatHooks, ColdSweatTestSupport, MultiblockHeatBlockTemp |
| [compat.computercraft](compat.computercraft.md) | AutomaticClutchPeripheral, ClutchPeripheral, ComputerCraftCompat, EnginePeripheral, GearboxPeripheral, PropellerPeripheral |
| [compat.create](compat.create.md) | ConverterMath, HighSpeedConverterBlock, HighSpeedConverterBlockEntity |
| [compat.create.client](compat.create.client.md) | CreateClientCompat, HighSpeedConverterRenderer |
| [compat.ponder](compat.ponder.md) | IEPonderInstructions, IEPonderPlugin, IEPonderScenes, IEPonderTags |
| [compat.ponder.scenes](compat.ponder.scenes.md) | EngineScenes, HighSpeedScenes, OperationScenes |
| [compat.powergrid](compat.powergrid.md) | AlternatorBlockEntity, ElectricEnginePortBlockEntity, PowerGridBlockEntityFactory, PowerGridClimate, PowerGridCompat, PowerGridTestSupport |
| [compat.sable](compat.sable.md) | AirSpeedSampler, GiganticPropellerBlockEntity, GiganticPropellerControllerBlock, HighSpeedLargePropellerBlock, HighSpeedLargePropellerBlockEntity, PropellerRotorHost, PropellerWash |
| [component](component.md) | IEDataComponents |
| [config](config.md) | IEClientConfig, IEConfig, RecipeEnabledCondition |
| [datagen](datagen.md) | EnginePortLoaderBuilder, IEAdvancements, IEBlockLootTableProvider, IEBlockStateProvider, IEBlockTagProvider, IEDataGenerators, IEFluidTagProvider, IEItemModelProvider, IEItemTagProvider, IERecipeProvider, SplitCellLoaderBuilder |
| [fluid](fluid.md) | IEFluidTypes, IEFluids |
| [gametest](gametest.md) | AlternatorGameTests, ClimateGameTests, CreateConverterGameTests, DieselEngineGameTests, DrivetrainControlGameTests, ElectricTurbofanGameTests, EngineGameTests, EngineUpgradeGameTests, FluidResistanceGameTests, GiganticPropellerGameTests, MaintenanceGameTests, MarineDieselGameTests, MultiblockGameTests, NetworkGameTests, PowerGridGameTests, PropellerGameTests, RadiatorGameTests, TestFuels, TestLoad |
| [item](item.md) | IECreativeModeTabs, IEItems |
| [item.custom](item.custom.md) | DrivetrainAnalyzerItem, EngineServiceItem, EngineUpgradeItem, GiganticRotorItem, LargePropellerItem |
| [menu](menu.md) | AutomaticClutchMenu, EngineControllerMenu, GearboxMenu, GiganticPropellerMenu, IEMenuTypes, MaintenanceMenu, PortModeMenu |
| [multiblock](multiblock.md) | FormFeedback, FormedShapeData, FormedShapes, FormedState, HeatEmitter, IEMultiblocks, MultiblockController, MultiblockDefinition, MultiblockFormation, MultiblockMember, MultiblockParts, MultiblockTemplate, PartShapes, SplitCells, StructureCheckSchedule, StructureOrientation, StructureValidator |
| [network](network.md) | IENetwork, MultiblockProblemsPayload |
| [simulation.audio](simulation.audio.md) | InlineFourSynth |
| [simulation.drivetrain](simulation.drivetrain.md) | AutomaticClutchLogic, DisplayedSpeed, DrivetrainSolver, HighSpeedNetwork, HighSpeedNetworkManager, LevelTopologyView, NetworkDiagnostics, NetworkEvents, NetworkTopology |
| [simulation.electric](simulation.electric.md) | AlternatorModel, StarterCircuit |
| [simulation.engine](simulation.engine.md) | CompressionIgnitionEngineController, ElectricMotorController, EngineController, EngineDefinitions, EngineEnvironment, EngineMaintenance, EnginePart, EngineRedstone, EngineUpgrades, ExternalCooling, IEEngineTypes, SparkIgnitionEngineController |
| [simulation.gearbox](simulation.gearbox.md) | ClutchCoupling, ClutchMode, CompoundGearSelector, CvtRatioControl, GearboxKind, GearboxMath, RatioControl |
| [simulation.propeller](simulation.propeller.md) | GiganticRotor, PropellerMath, PropellerRotor, PropellerSpec |
| [sound](sound.md) | IESounds |
| [util](util.md) | FluidContainerSounds, IETags |
