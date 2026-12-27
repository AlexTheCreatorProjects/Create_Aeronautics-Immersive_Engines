# Architecture

## Entry points

| Class | Side | What it does |
|---|---|---|
| `ImmersiveEngines` | both | `@Mod` constructor. Registers the deferred registers (tabs, items, blocks, block entities, data components, fluids, menus, sounds, criteria triggers, recipe condition), calls `IEEngineTypes.init()` before the registries fire, registers the network payloads (`IENetwork`), initialises Cold Sweat compat and the common config. |
| `client.ImmersiveEnginesClient` | client | Client-only `@Mod` entry: client config and other client-only setup. |
| `client.IEClientEvents` | client | Mod-bus client events: menu screens, block entity renderers, client setup, model (geometry) loaders, additional models, client extensions (fluid looks), item colours (bucket tints). |
| `datagen.IEDataGenerators` | data | `GatherDataEvent`: every datagen provider. |
| `compat.ponder.IEPonderPlugin` | client | Ponder plugin (scenes and tags). |
| `gametest.*` | server (tests) | GameTests, registered with `@GameTestHolder`. |

## Package map

```
immersive_engines
├─ api                 the official addon API (see api.md): ImmersiveEnginesApi facade
│  ├─ engine           engine types and registry, EngineDefinition, runtimes, voices, upgrades, states, EngineInfo
│  ├─ drivetrain       drivetrain block contract: DrivetrainBlock, RotatingMember, DrivetrainComponent/Port/Node
│  └─ multiblock       PortSlot, RelativeFacing
├─ simulation          pure Java (no Minecraft types where possible), unit-tested
│  ├─ engine           engine runtime: state machine, crank dynamics, fuel, heat, wear, upgrades, redstone
│  ├─ drivetrain       high-speed network: topology discovery, rigid-group solver, per-level manager
│  ├─ gearbox          gear ratios, clutch model, CVT and compound gear selection
│  ├─ propeller        propeller and gigantic rotor maths
│  ├─ electric         starter circuit, alternator model
│  └─ audio            engine sound synthesis (InlineFourSynth)
├─ multiblock          structure files, forming, validation, orientation, hitboxes
├─ block               block registrations; custom/ = block classes; entity/ = block entities, capabilities
├─ item                item registrations, creative tab; custom/ = item classes
├─ fluid               coolant fluids
├─ menu                container menus (server side of every screen)
├─ network             custom packets
├─ component           data components (item stacks)
├─ config              common and client config, recipe switches
├─ advancement         criteria triggers
├─ sound               sound event registrations
├─ util                tags, fluid container sounds
├─ datagen             blockstates/models, loot, tags, recipes, advancements
├─ client              everything client-only: renderers, models, screens, sounds, highlights
├─ compat              one sub-package per other mod (create, sable, powergrid, coldsweat, computercraft, climate, ponder)
└─ gametest            in-game tests
```

## Principles

- **Simulation is pure.** `simulation/*` holds the physics and rules in plain Java with SI units, so JUnit can test
  them without a Minecraft bootstrap. Block entities own a simulation object, give it an environment each tick
  (`EngineEnvironment`) and save/sync its snapshot.
- **The high-speed network is separate from Create's.** The mod's shafts, gearboxes, clutches, engines and
  propellers form their own network (speed in IE-RPM, torque in N·m). It meets Create's rotation network only at the
  High-Speed Converter (`compat.create`).
- **Optional mods stay optional.** Every class that touches an optional mod's API lives in `compat/<mod>` and is
  only reached after an `isLoaded` check (see [Compatibility](compat.md)).
- **Client code never loads on the server.** Common code refers to client classes only inside lambdas or events
  that run on the client alone (e.g. the `IENetwork` payload handlers).
- **Multiblocks are IE-style.** Members turn into Multiblock Parts when formed and are drawn by one split model
  per structure (see [Multiblocks](multiblocks.md)).

## The server tick

1. Every engine controller block entity ticks (`EngineControllerBlockEntity`):
   - re-checks its structure when due (`StructureCheckSchedule`);
   - reads ports, fuel, energy, coolant, air, redstone and climate into an `EngineEnvironment`;
   - if the engine has shaft output, it calls `HighSpeedNetworkManager.touch(...)`. Otherwise (the Turbofan) it
     steps the engine itself and applies thrust.
2. Consumers (propellers, gearboxes, the converter, the alternator) touch the manager too.
3. `NetworkEvents.onLevelTick` (`LevelTickEvent.Post`): `HighSpeedNetworkManager.tick` builds or reuses each touched
   member's network and steps every network once with `DrivetrainSolver`. Engines are integrated inside that step,
   together with their loads.
4. Block entities sync what screens, goggles and renderers need (`sendData`, menus' data slots).

## Registration pattern

Every registry has one holder class with `DeferredRegister`s and a `register(IEventBus)` method: `IEBlocks`,
`IEItems`, `IEBlockEntities`, `IEFluids` / `IEFluidTypes`, `IEMenuTypes`, `IESounds`, `IEDataComponents`,
`IECriteriaTriggers`, `IECreativeModeTabs`. Engine types are not a vanilla registry: `EngineTypes` is a plain map
filled by `IEEngineTypes` (and addons), before the block entity types are built.
