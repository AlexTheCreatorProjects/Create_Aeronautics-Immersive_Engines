# `net.alexthecreator.immersive_engines.compat.climate`

## AmbientTemperature

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/compat/climate/AmbientTemperature.java)

The air temperature around a multiblock, in °C. Sources, first available wins:

  
- Cold Sweat's world temperature (optional, `ColdSweatHooks#ambientC`);
  
- Create: Power Grid's biome temperature (optional, `PowerGridClimate`);
  
- `DEFAULT_C` °C.

Integrations are looked up only through their own classes, so nothing optional loads without its mod. If a source
throws (an API change in a newer version), it is logged once and skipped from then on.

<details><summary>Public members (4)</summary>

- `DEFAULT_C` *(static)* — double: Without any climate mod.
- `REFRESH_TICKS` *(static)* — int: How often a `Cache` asks again (lookups may be costly with Cold Sweat).
- `at(level, pos)` *(static)* — Looks the temperature up now (prefer a `Cache` per block entity).
- `Cache` *(static)* — class: One block entity's ambient temperature, refreshed every `REFRESH_TICKS` ticks.

</details>

