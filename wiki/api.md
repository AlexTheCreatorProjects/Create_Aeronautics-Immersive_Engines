# API

The official API for addons is everything in `net.alexthecreator.immersive_engines.api` and its sub-packages. All
other packages are internal and may change in any release. `ImmersiveEnginesApi.VERSION` is raised on
incompatible API changes.

Reference pages: [api](reference/api.md), [api.engine](reference/api.engine.md),
[api.drivetrain](reference/api.drivetrain.md), [api.multiblock](reference/api.multiblock.md).

## Packages

| Package | Contents |
|---|---|
| `api` | `ImmersiveEnginesApi`: `engineAt`, `speedAt`, `drivetrainChanged`, `touchMember`; `MOD_ID`, `VERSION` |
| `api.engine` | `EngineType` (+ builder), `EngineTypes` (registry), `EngineDefinition` (tuning), `EngineRuntimes` (built-in runtimes), `EngineVoice` (sound), `ThrustModel`, `EngineUpgrade`, `EngineState`, `EngineNotice`, `EngineUnits`, `EngineInfo` |
| `api.drivetrain` | `DrivetrainBlock`, `DrivetrainComponent`, `DrivetrainPort`, `DrivetrainNode`, `PortLayouts`, `RotatingMember`, `DrivetrainMemberHost`, `NetworkStatus`, `AnalyzerInfoProvider` |
| `api.multiblock` | `PortSlot`, `RelativeFacing` |

Not in the API but used by it, and kept stable: `multiblock.MultiblockDefinition` (its `builder`), the fuel tags in
`util.IETags.Fluids`, `simulation.engine.EngineController` (only as the type the runtimes return) and the
`EngineControllerBlock` class an engine controller must be.

## Register an engine

From the mod constructor, before the registries fire (the engine controller block entity type is built from the
registered controllers):

```java
MultiblockDefinition structure = MultiblockDefinition.builder(id, MY_CONTROLLER).build(); // data/<ns>/structure/multiblock/<id>.nbt
EngineTypes.register(EngineType.builder(id, MY_CONTROLLER)
        .structure(structure, List.of(new PortSlot(new Vec3i(1, 0, 1), RelativeFacing.RIGHT)))
        .engine(myDefinition, EngineRuntimes.SPARK_IGNITION)
        .fuel(IETags.Fluids.GASOLINE)
        .sound(EngineVoice.GASOLINE)
        .build());
```

The mod registers its own five engines the same way (`IEEngineTypes`).

## Add a drivetrain block

- Passive part (shaft-like): the block implements `DrivetrainBlock` and returns
  `new DrivetrainComponent(PortLayouts.axial(axis, 0, 0), DrivetrainComponent.NO_LIMIT, null)`. It calls
  `ImmersiveEnginesApi.drivetrainChanged(level, pos)` from `onPlace`/`onRemove` when the state changed.
- Member (consumer or producer): additionally the block entity implements `DrivetrainMemberHost` and owns a
  `RotatingMember`, the component's `memberPos` is the block entity position, and its server tick calls
  `ImmersiveEnginesApi.touchMember(level, pos, new DrivetrainNode(pos, 0))` every tick.
- `AnalyzerInfoProvider` on the block entity adds lines to the Drivetrain Analyzer.

## Read or control an engine

`ImmersiveEnginesApi.engineAt(level, pos)` returns the `EngineInfo` of the engine whose controller or formed part
is at `pos`: type, formed, state, notice, RPM, throttle, temperature, shaft torque and power, fuel, energy, and
`start()`, `requestStop()`, `setThrottleCommand(t)` (server side).
