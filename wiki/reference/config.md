# `net.alexthecreator.immersive_engines.config`

## IEClientConfig

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/config/IEClientConfig.java)

Client-only settings (`config/immersive_engines-client.toml`). Read on the client only.

<details><summary>Public members (7)</summary>

- `SPEC` *(static)* — ModConfigSpec
- `ENGINE_AUDIO` *(static)* — ModConfigSpec.EnumValue<EngineAudio>
- `ENGINE_VOLUME` *(static)* — ModConfigSpec.DoubleValue
- `FLYWHEEL_MOVING_PARTS` *(static)* — ModConfigSpec.BooleanValue
- `engineAudio()` *(static)*
- `engineVolume()` *(static)*
- `flywheelMovingParts()` *(static)*

</details>

## IEConfig

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/config/IEConfig.java)

Common config (`config/immersive_engines-common.toml`). COMMON because recipe conditions are
evaluated when data packs load, before any per-world SERVER config exists. Applies to every world of the game
instance.

### Recipes

Each switch disables one recipe through a NeoForge recipe condition (`RecipeEnabledCondition`): a disabled
recipe is simply not loaded. Nothing else references these recipes, so no dangling references remain and other data
packs are untouched. Takes effect on the next data-pack load (`/reload` or world start).

### Periodic backstop checks

Event-driven invalidation (block placed/removed/changed, clutch toggles, structure formed/broken, chunk unload) is
**always** active and is what keeps networks and structures correct. The periodic checks only catch changes that
bypassed block callbacks (e.g. external world editors). Disabling them never disables the event-driven path, and
recovery checks of paused/frozen things keep running (see the option comments). Read live; no restart needed.

<details><summary>Public members (23)</summary>

- `SPEC` *(static)* — ModConfigSpec
- `RECIPE_DRIVETRAIN_ANALYZER` *(static)* — ModConfigSpec.BooleanValue
- `RECIPE_MECHANICAL_GEARBOX` *(static)* — ModConfigSpec.BooleanValue
- `RECIPE_ADVANCED_GEARBOX` *(static)* — ModConfigSpec.BooleanValue
- `RECIPE_ENGINE_OIL` *(static)* — ModConfigSpec.BooleanValue
- `RECIPE_ENGINE_REPAIR_KIT` *(static)* — ModConfigSpec.BooleanValue
- `RECIPE_INSULATION_UPGRADE` *(static)* — ModConfigSpec.BooleanValue
- `RECIPE_AIR_COOLING_UPGRADE` *(static)* — ModConfigSpec.BooleanValue
- `RECIPE_TURBOCHARGER_UPGRADE` *(static)* — ModConfigSpec.BooleanValue
- `RECIPE_ALTERNATOR_UPGRADE` *(static)* — ModConfigSpec.BooleanValue
- `RECIPE_RADIATOR_CONTROLLER` *(static)* — ModConfigSpec.BooleanValue
- `PERIODIC_NETWORK_VALIDATION` *(static)* — ModConfigSpec.BooleanValue
- `NETWORK_VALIDATION_INTERVAL_TICKS` *(static)* — ModConfigSpec.IntValue
- `PERIODIC_STRUCTURE_VALIDATION` *(static)* — ModConfigSpec.BooleanValue
- `STRUCTURE_VALIDATION_INTERVAL_TICKS` *(static)* — ModConfigSpec.IntValue
- `POWER_GRID_ALLOW_PLAIN_FE` *(static)* — ModConfigSpec.BooleanValue
- `DEFAULT_NETWORK_INTERVAL` *(static)* — int
- `DEFAULT_STRUCTURE_INTERVAL` *(static)* — int
- `recipeEnabled(key)` *(static)* — Whether the recipe switch `key` is on.
- `isKnownRecipeKey(key)` *(static)*
- `networkValidationInterval()` *(static)* — 0 = disabled.
- `structureValidationInterval()` *(static)* — 0 = disabled.
- `powerGridAllowsPlainFe()` *(static)* — Whether plain FE may feed engines while Power Grid is installed (see compat/powergrid).

</details>

## RecipeEnabledCondition

*record* `(String key) implements ICondition` · [source](../../src/main/java/net/alexthecreator/immersive_engines/config/RecipeEnabledCondition.java)

Recipe condition `immersive_engines:recipe_enabled` with a `key`: true when the
matching switch in `IEConfig` is on. Written into the generated recipe JSON as `neoforge:conditions`.

<details><summary>Public members (6)</summary>

- `CODEC` *(static)* — MapCodec<RecipeEnabledCondition>
- `CONDITION_CODECS` *(static)* — DeferredRegister<MapCodec<? extends ICondition>>
- `TYPE` *(static)* — Supplier<MapCodec<RecipeEnabledCondition>>
- `register(modEventBus)` *(static)*
- `test(context)`
- `codec()`

</details>

