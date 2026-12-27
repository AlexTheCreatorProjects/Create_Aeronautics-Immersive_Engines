# Engines

Reference pages: [api.engine](reference/api.engine.md), [simulation.engine](reference/simulation.engine.md),
[block.entity](reference/block.entity.md) (`EngineControllerBlockEntity`, `EnginePortBlockEntity`, `CoolantLoop`,
`AirExhaust`, `EngineUpgradeInventory`, `EngineEnergyStorage`), [block.custom](reference/block.custom.md)
(`EngineControllerBlock`, `EnginePortBlock`, `EnginePortMode`, `EnginePortKind`, `MaintenanceHatchBlock`).

## Layers

```
EngineType (api.engine)            what an engine is: structure, port slots, runtime, fuel, output, sound, extras
   │ creates
EngineController (simulation)      pure runtime: state machine, crank dynamics, fuel, heat, wear (EngineMaintenance)
   ▲ fed each tick by
EngineControllerBlockEntity        world glue: structure checks, ports, tanks, energy, upgrades, menus, sync, thrust
   ▲ talks to
EnginePortBlockEntity / Multiblock Parts / Fuel tanks / Maintenance hatch (members of the formed structure)
```

## Engine types

An `EngineType` is built with `EngineType.builder(id, controllerBlock)` and registered in `EngineTypes`
(`IEEngineTypes` holds the mod's own five; addons register theirs the same way before the block entity types are
built). Builder options:

| Option | Meaning |
|---|---|
| `structure(def, portSlots)` | The multiblock and where Engine Ports may replace casings |
| `engine(definition, runtime)` | Tuning (`EngineDefinition`, see `EngineDefinitions`) and the runtime (`EngineRuntimes`) |
| `fuel(tag)` / `fuel(preferred, fallback)` | Fuel tag; the preferred one is used once any mod fills it (`activeFuel`) |
| `output(SHAFT / NONE)` | Shaft power into the drivetrain, or none (the Turbofan steps itself) |
| `sound(voice)` | `EngineVoice` (api.engine) used by the client synth |
| `electric(fePerUnit)`, `energyBuffer(capacity, maxInput)` | Runs on FE instead of fluid fuel |
| `thrust(ThrustModel)` | A fan that makes thrust on a Sable ship |
| `airBoost(fraction)` | Torque gain with a full supply of intake air |

The mod's types:

| Type | Runtime | Fuel | Notes |
|---|---|---|---|
| Simple 4-Stroke I4 Gasoline | `SparkIgnitionEngineController` | `#gasoline` | Electric starter |
| Simple 4-Stroke I4 Diesel | `CompressionIgnitionEngineController` | `#diesel` | Ignition delay when cold |
| Gigantic Marine Diesel | `CompressionIgnitionEngineController` (3× ignition delay) | `#heavy_oil`, else `#diesel` | No starter: it has to be turned over through the drivetrain (gearbox in Heavy duty clutch mode) |
| Electric Engine | `ElectricMotorController` | FE (100 FE per fuel unit) | 30 000 FE buffer |
| Turbofan | `SparkIgnitionEngineController` | `#kerosene`, else `#diesel` | `Output.NONE`, `ThrustModel` |

## The runtime (`EngineController`)

- **States** (`EngineState`): STOPPED → CRANKING → RUNNING, STOPPING, STALLED, FAULTED (overheated, restartable once
  cooled). The diagram is in the class comment of `EngineState`.
- **Crank dynamics:** J·dω/dt = combustion + starter + external − friction − pumping − load, explicit Euler with
  sub-steps. Inside a drivetrain the engine is integrated by `DrivetrainSolver` together with everything coupled to it.
- **Fuel:** BSFC × combustion work / density, accumulated fractionally and drained in whole mB.
- **Heat:** combustion heat and wear friction against cooling that scales with crank speed (pump and fan), plus
  external cooling (`ExternalCooling`) and the Air Cooling upgrade. The ambient temperature comes from
  `compat.climate.AmbientTemperature` (Cold Sweat, else Power Grid, else a default).
- **Wear and oil** (`EngineMaintenance`): per-part condition (`EnginePart`: engine block, cooling, fuel system,
  starter), oil life and exhaust deposits. Wear costs torque and adds friction; a ruined engine block seizes.
- **Ignition rules** are the only real difference between the subclasses: spark ignition fires whenever fuelled and
  fast enough; compression ignition needs a delay that is longer when cold; the electric motor has full torque
  from 0 RPM.
- **Snapshot:** everything that must survive a save or reach the client is in `EngineController.Snapshot`.

## The controller block entity

`EngineControllerBlockEntity` (one block entity type for all engine types):

- forms and re-checks the structure (`MultiblockController`, `StructureCheckSchedule`);
- holds the fuel tanks' fluid while formed, the starter energy buffer (`EngineEnergyStorage`), the upgrade slots
  (`EngineUpgradeInventory`), the external coolant loop (`CoolantLoop`) and the air/exhaust buffers (`AirExhaust`);
- builds the `EngineEnvironment` each tick from its ports;
- opens the controller screen (`EngineControllerMenu`) and, through any Maintenance Hatch member, the maintenance
  screen (`MaintenanceMenu`; repair kit and oil are used there);
- is a Sable propeller actor (`BlockEntitySubLevelPropellerActor`): for `Output.NONE` engines with a `ThrustModel` it makes thrust on a ship, using the air speed from `compat.sable.AirSpeedSampler`;
- reports heat to Cold Sweat (`HeatEmitter`); CC: Tweaked reaches it through `compat.computercraft.EnginePeripheral`.

## Engine Ports

An Engine Port replaces a casing at one of the type's port slots. While formed it has a **kind**
(`EnginePortKind`, from the slot's piece number: side port, front/back port, full-block port, gearbox or radiator
port), which picks its look and hitbox, and a **mode** (`EnginePortMode`, blockstate `mode`):

| Group | Modes |
|---|---|
| Power | `POWER_OUTPUT`: connects the drivetrain |
| Fuel | `FUEL_INPUT` |
| Energy | `ENERGY_INPUT` (FE, or Power Grid wires) |
| Coolant | `COOLANT_HOT_OUT`, `COOLANT_COLD_IN`: the external cooling loop |
| Air | `AIR_INPUT`, `EXHAUST_OUTPUT`: offered only when some mod has such a fluid (`Group.isAvailable`) |
| Redstone control | `REDSTONE_START_STOP`, `REDSTONE_THROTTLE` |
| Redstone output | `REDSTONE_OUTPUT_RUNNING`, `_RPM`, `_LOAD`, `_TEMPERATURE`, `_FUEL` |

A right-click on an assembled engine's port opens `PortModeMenu` / `PortModeScreen` (one button per mode; the
button id is the mode ordinal, applied on the server by `EnginePortBlock.applyMode`). Sneak + right-click steps to
the next mode of the same group. Gearbox and radiator ports ignore clicks. Redstone rules are in `EngineRedstone`;
capabilities (fluid, energy) are registered in `IECapabilities`.

Never reorder `EnginePortMode`: its ordinal is the menu button id and its name is saved in the blockstate.

## Upgrades

`EngineUpgrade` (item = `<name>_upgrade`, saved by name): Insulation (quieter, stacks to 4, a bit more heat),
Air Cooling, Turbocharger, Alternator. `EngineType.allowsUpgrade` decides which fit which engine; Insulation fits
every engine on purpose (it trades a slot and some heat for a quieter engine). Effects are in `EngineUpgrades`.
