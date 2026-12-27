# `net.alexthecreator.immersive_engines.api`

The Immersive Engines API: the only packages addons should use (everything outside `api` is internal and may
change in any release). `ImmersiveEnginesApi#VERSION` is raised on incompatible changes.

### Packages

  
- `ImmersiveEnginesApi`: world queries (engine at a position, drivetrain speed) and the
      calls a drivetrain block must make.
  
- `api.engine`: register your own engine (`EngineTypes`,
      `EngineType`), its tuning (`EngineDefinition`), runtime
      (`EngineRuntimes`) and sound (`EngineVoice`); read or control
      an engine through `EngineInfo`.
  
- `api.drivetrain`: take part in the high-speed (RPM) drivetrain, which is separate from Create's kinetic
      network: shafts and other passive parts implement `DrivetrainBlock`; parts
      with inertia or torque (consumers, generators) also own a `RotatingMember`
      through `DrivetrainMemberHost`.
  
- `api.multiblock`: port slots of an engine structure.

### Registering an engine

From your mod constructor (before the registries fire):

```
MultiblockDefinition structure = MultiblockDefinition.builder(id, MY_CONTROLLER).build(); // data/<ns>/structure/multiblock/<id>.nbt
EngineTypes.register(EngineType.builder(id, MY_CONTROLLER)
        .structure(structure, List.of(new PortSlot(new Vec3i(1, 0, 1), RelativeFacing.RIGHT)))
        .engine(myDefinition, EngineRuntimes.SPARK_IGNITION)
        .fuel(IETags.Fluids.GASOLINE)
        .sound(EngineVoice.GASOLINE)
        .build());

```

The controller block must be an `EngineControllerBlock`. `MultiblockDefinition` (package
`multiblock`) and the fuel tags in `IETags` are the two non-API types this needs; their builder and
tag names are kept stable.

### Units

Speeds in RPM, torque in N·m, power in W, inertia in kg·m², temperatures in °C, fluids in mB, energy in FE
(`EngineUnits` converts).

## ImmersiveEnginesApi

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/api/ImmersiveEnginesApi.java)

Entry point of the Immersive Engines API: world queries and the calls drivetrain blocks need. Everything an addon
may use lives in `api` and its sub-packages; other packages are internal and may change without notice.
See `api/package-info` for an overview.

<details><summary>Public members (7)</summary>

- `MOD_ID` *(static)* — String
- `VERSION` *(static)* — int: Raised when the API changes incompatibly.
- `engineAt(level, pos)` *(static)* — The engine at `pos`: its controller, or any formed part of its structure.
- `speedAt(level, node)` *(static)* — Current speed of a high-speed drivetrain node, RPM (0 if it is not part of a drivetrain or not turning).
- `speedAt(level, pos)` *(static)* — DrivetrainNode) for group 0 (blocks with one rigid part).
- `drivetrainChanged(level, pos)` *(static)* — A drivetrain block at `pos` was placed, removed or changed its connections.
- `touchMember(level, memberPos, portNode)` *(static)* — A `DrivetrainMemberHost` may be simulated this tick: call it from its server tick, every tick.

</details>

