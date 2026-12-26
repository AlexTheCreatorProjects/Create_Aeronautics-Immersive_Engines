# Compatibility

Every other mod's API is used only inside `compat/<mod>`. Reference pages: [compat.create](reference/compat.create.md),
[compat.sable](reference/compat.sable.md), [compat.powergrid](reference/compat.powergrid.md),
[compat.coldsweat](reference/compat.coldsweat.md), [compat.computercraft](reference/compat.computercraft.md),
[compat.climate](reference/compat.climate.md), [compat.ponder](reference/compat.ponder.md).

## Required mods

| Mod | Where | What |
|---|---|---|
| Create 6.0.10 | `compat.create`, plus Create base classes in many blocks (`SmartBlockEntity`, goggles, casing CT, Ponder) | High-Speed Converter (`ConverterMath`: IE-RPM ↔ Create speed and stress), Create-side rendering |
| Sable 2.0.6 (Create Aeronautics) | `compat.sable`, engine controller | Propeller actors (large and gigantic propellers, turbofan thrust), `AirSpeedSampler` (air speed on a ship, for cooling), `PropellerWash` particles |

## Optional mods: the pattern

```
SomeCompat.isLoaded()          checked first, cheap (ModList)
   └─ SomeHooks / SomeBlockEntity   the only classes that import the other mod; never loaded otherwise
```

- In `build.gradle` the optional mod is `compileOnly`, plus `localRuntime` for the dev run, which can be turned off
  with a project property (`-Pie_powergrid_runtime=false`, `-Pie_coldsweat_runtime=false`, `-Pie_cc_runtime=false`,
  `-Pie_cdg_runtime=false`).
- `gameTestAll` runs the GameTests with all mods, without Power Grid, without Cold Sweat and without both, which
  proves the mod loads and works without them (see [Testing](testing.md)).
- GameTest helpers that need the mod's classes are in `*TestSupport` classes. They are called only after the
  `isLoaded` check.

| Mod | Classes | What it does |
|---|---|---|
| Create: Power Grid 0.6.2 | `PowerGridCompat`, `ElectricEnginePortBlockEntity`, `AlternatorBlockEntity`, `PowerGridBlockEntityFactory`, `PowerGridClimate` | Wireable Engine Ports in energy mode (plain FE from Power Grid blocks such as the Device Connector: see `PowerGridCompat` and the `allowPlainFe` config), the Alternator block, the electric engine's supply, Power Grid's biome temperature |
| Cold Sweat 2.4.5 | `ColdSweatCompat`, `ColdSweatHooks`, `MultiblockHeatBlockTemp` | World temperature for engines; warm multiblocks heat the player (`HeatEmitter`) |
| CC: Tweaked 1.122.0 | `ComputerCraftCompat` + one `*Peripheral` per block | Peripheral types `ie_engine`, `ie_gearbox`, `ie_clutch`, `ie_automatic_clutch`, `ie_propeller`, `ie_gigantic_propeller` |
| Ponder (with Create) | `compat.ponder` | Scenes and tags (see [Ponder](ponder.md)) |

`compat.climate.AmbientTemperature` picks the air temperature: Cold Sweat if installed, else Power Grid, else a
default, with a small cache.

## Fuel and fluid mods

No direct code. Fluid tags in `IEFluidTagProvider` take optional entries from common tags:

| Tag | Filled from | Used by |
|---|---|---|
| `#immersive_engines:gasoline` | `#c:gasoline` | I4 gasoline |
| `#immersive_engines:diesel` | `#c:diesel`, `#c:biodiesel` | I4 diesel, fallback for the others |
| `#immersive_engines:kerosene` | `#c:kerosene` | Turbofan (when not empty) |
| `#immersive_engines:heavy_oil` | `#c:heavy_oil` | Gigantic Marine Diesel (when not empty) |
| `#immersive_engines:intake_air` | `#c:air`, `tfmg:air` | Air In ports |
| `#immersive_engines:exhaust` | `#c:exhaust`, `#c:carbon_dioxide`, `tfmg:carbon_dioxide` | Exhaust Out ports |
| `#immersive_engines:engine_fuel` | all fuel tags above | what an Engine Fuel Tank holds |

Create: Diesel Generators is in the dev runtime only, to have real fuels to test with. The TFMG ids are not checked
against its jar; a wrong id only matches nothing.

## Adding an integration

1. Add the dependency as `compileOnly` (+ optional `localRuntime` behind a property) and an `optional` entry in
   `neoforge.mods.toml` when a version range matters.
2. Put every class that imports the mod into `compat/<mod>`, with a small `XCompat` facade that checks `isLoaded`.
3. Call the facade from common code; never import the mod's classes outside `compat/<mod>`.
4. Add a setup to `gameTestSetups` in `build.gradle` if the mod changes behaviour, and test both ways.
