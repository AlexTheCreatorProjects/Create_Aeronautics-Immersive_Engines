# `net.alexthecreator.immersive_engines.component`

## IEDataComponents

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/component/IEDataComponents.java)

Item data components of this mod.

<details><summary>Public members (4)</summary>

- `DATA_COMPONENTS` *(static)* — DeferredRegister<DataComponentType<?>>
- `ENGINE_STATE` *(static)* — Supplier<DataComponentType<CustomData>>: An engine controller's saved engine (condition, oil, telemetry, starter charge) carried by the dropped controller item, so breaking and replacing the controller does not give a fresh engine.
- `BLADE_FATIGUE` *(static)* — Supplier<DataComponentType<Double>>: Blade fatigue of a dropped High-Speed Large Propeller (0 = new, `PropellerMath.FATIGUE_LIMIT` = broken), so breaking and replacing the propeller does not give new blades.
- `register(eventBus)` *(static)*

</details>

