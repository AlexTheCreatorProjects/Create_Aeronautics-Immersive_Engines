# `net.alexthecreator.immersive_engines.item`

## IECreativeModeTabs

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/item/IECreativeModeTabs.java)

The mod's creative tab: every registered item of the mod.

<details><summary>Public members (4)</summary>

- `CREATIVE_MODE_TAB` *(static)* — DeferredRegister<CreativeModeTab>
- `TAB_TITLE_KEY` *(static)* — String
- `IMMERSIVE_ENGINES_TAB` *(static)* — Supplier<CreativeModeTab>
- `register(eventBus)` *(static)*

</details>

## IEItems

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/item/IEItems.java)

Item registrations. Block items are registered alongside their blocks in IEBlocks.

<details><summary>Public members (13)</summary>

- `ITEMS` *(static)* — DeferredRegister.Items
- `DRIVETRAIN_ANALYZER` *(static)* — DeferredItem<DrivetrainAnalyzerItem>
- `COOLANT_BUCKET` *(static)* — DeferredItem<BucketItem>
- `HOT_COOLANT_BUCKET` *(static)* — DeferredItem<BucketItem>
- `ENGINE_OIL` *(static)* — DeferredItem<EngineServiceItem>: Oil change at the Maintenance Hatch; leaves the glass bottle.
- `ENGINE_REPAIR_KIT` *(static)* — DeferredItem<EngineServiceItem>: Restores engine condition at the Maintenance Hatch.
- `GIGANTIC_ROTOR_8` *(static)* — DeferredItem<GiganticRotorItem>: Rotors for the Gigantic Propeller; durability = blade fatigue.
- `GIGANTIC_ROTOR_16` *(static)* — DeferredItem<GiganticRotorItem>
- `INSULATION_UPGRADE` *(static)* — DeferredItem<EngineUpgradeItem>: Engine upgrades, see simulation/engine/EngineUpgrades.
- `AIR_COOLING_UPGRADE` *(static)* — DeferredItem<EngineUpgradeItem>
- `TURBOCHARGER_UPGRADE` *(static)* — DeferredItem<EngineUpgradeItem>
- `ALTERNATOR_UPGRADE` *(static)* — DeferredItem<EngineUpgradeItem>
- `register(eventBus)` *(static)*

</details>

