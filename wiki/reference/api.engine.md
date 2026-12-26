# `net.alexthecreator.immersive_engines.api.engine`

## EngineType

*record* `(ResourceLocation id, Supplier<? extends Block> controller, MultiblockDefinition structure, List<IEMultiblocks.PortSlot> portSlots, EngineDefinition definiti...` · [source](../../src/main/java/net/alexthecreator/immersive_engines/api/engine/EngineType.java)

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
- **@param** runtime    creates the engine runtime for a controller, e.g. `SparkIgnitionEngineController::new`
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

