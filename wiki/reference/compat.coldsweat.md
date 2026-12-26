# `net.alexthecreator.immersive_engines.compat.coldsweat`

## ColdSweatCompat

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/compat/coldsweat/ColdSweatCompat.java)

Optional Cold Sweat integration (verified against Cold Sweat 2.4.5 for NeoForge 1.21.1, Modrinth
version `LTu4f6QB`). **This class references no Cold Sweat class**; `ColdSweatHooks` does and is only
loaded when Cold Sweat is installed:

  
- the world temperature for engines and radiators (`compat/climate/AmbientTemperature`);
  
- running engines and working radiators warm nearby players (`MultiblockHeatBlockTemp`, a Cold Sweat `BlockTemp`).

<details><summary>Public members (3)</summary>

- `MOD_ID` *(static)* — String
- `isLoaded()` *(static)*
- `init()` *(static)* — From the mod constructor: registers the engine heat source if Cold Sweat is installed.

</details>

## ColdSweatHooks

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/compat/coldsweat/ColdSweatHooks.java)

Everything that touches Cold Sweat classes (loaded only when Cold Sweat is installed, see `ColdSweatCompat`).

<details><summary>Public members (1)</summary>

- `ambientC(level, pos)` *(static)* — Cold Sweat's world temperature here in °C: `WorldHelper.getRoughTemperatureAt` (biome, altitude, season, nearby heat sources; cached by Cold Sweat itself) in its internal units, converted with `Temperature.convert`.

</details>

## ColdSweatTestSupport

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/compat/coldsweat/ColdSweatTestSupport.java)

GameTest helpers that touch Cold Sweat classes; call only when `ColdSweatCompat#isLoaded()`.

<details><summary>Public members (2)</summary>

- `ambientC(engine)` *(static)*
- `heatPerBlock(engine, entity)` *(static)* — Heat each structure block gives `entity` (as Cold Sweat would ask: distance block centre → entity).

</details>

## MultiblockHeatBlockTemp

*class* `extends BlockTemp` · [source](../../src/main/java/net/alexthecreator/immersive_engines/compat/coldsweat/MultiblockHeatBlockTemp.java)

Warm multiblocks as a Cold Sweat heat source (the whole engine, any
`HeatEmitter`: engines and radiators). Cold Sweat units: 1 = 25 °C of felt temperature.

  
- Every block of a formed emitter (controller, Multiblock Parts, ports) radiates, but for one entity only the
      structure block nearest to it does, so a big structure does not count many times over: the heat follows the
      distance to its surface.
  
- Strength: `MC_PER_KELVIN` per K the surface is above the air (`HeatEmitter#surfaceExcessK`), at
      most `MAX_EFFECT` per structure (≈ 25 °C felt right at it), `MAX_TOTAL` for all together.
  
- Reach: full within ½ block, fading linearly to nothing at 3–7 blocks (hotter reaches further).
  
- Cold Sweat's own world-temperature probes (its dummy entities) are ignored, so a structure does not warm its own
      ambient temperature and heat itself up further.

Cold Sweat sums one BlockTemp's blocks and clamps the total to [min effect, max effect] (verified in 2.4.5,
`BlockTempModifier`); its own distance fade is off (`fade = false`) because this class fades itself.

<details><summary>Public members (6)</summary>

- `MC_PER_KELVIN` *(static)* — double
- `MAX_EFFECT` *(static)* — double
- `MAX_TOTAL` *(static)* — double
- `MAX_RANGE` *(static)* — double
- `hasBlock(block)`
- `getTemperature(level, entity, state, pos, distance)`

</details>

