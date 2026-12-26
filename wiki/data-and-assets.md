# Data and assets

## Generated or hand-written?

`./gradlew runData` writes into `src/generated/resources` (committed). **Never edit those files by hand**: change
the provider in `datagen/` and run it again.

| Generated (`datagen/`) | Hand-written (`src/main/resources`) |
|---|---|
| blockstates, block and item models (`IEBlockStateProvider`, `IEItemModelProvider`, `SplitCellLoaderBuilder`, `EnginePortLoaderBuilder`) | `lang/en_us.json`: every player-visible text, including Ponder texts and advancement titles |
| loot tables (`IEBlockLootTableProvider`) | whole-structure models `models/block/formed/**` (OBJ + MTL + loader JSON) and `models/block/multiblock_part.json` |
| recipes (`IERecipeProvider`, with `immersive_engines:recipe_enabled` conditions) | rotor models `models/block/rotor/` |
| block, item and fluid tags (also `c:` and `sable:` tags) | textures, sounds (`sounds.json`, `sounds/**.ogg`) |
| advancements (`IEAdvancements`) | structure files `data/immersive_engines/structure/multiblock/*.nbt` |
| | hitboxes `data/immersive_engines/formed_shapes/**` |
| | Ponder schematics `assets/immersive_engines/ponder/**.nbt` |
| | a few recipes and loot tables in `data/immersive_engines/` that the providers do not cover (e.g. the Power Grid alternator recipe) |

## Resource map

```
assets/immersive_engines/
  lang/en_us.json                    all English text (hand-written; keep related keys together)
  models/block/formed/<dir>/         split models per structure (gasoline, diesel, marine, electric, turbofan, radiator)
  models/block/formed/port_full_pipe.json  formed full-block Engine Port look
  models/block/multiblock_part.json  the Multiblock Part model: split_models map multiblock -> whole model
  models/block/rotor/                propeller rotor parts
  textures/block, item, gui          gui/advancements/background.png is the advancement tab background
  sounds.json, sounds/engine, sounds/service
  ponder/engine/<path>/<scene>.nbt   Ponder schematics (building/, operation/, high_speed_components/)
data/immersive_engines/
  structure/multiblock/<id>.nbt      multiblock layouts (exact match)
  formed_shapes/<block>.json         formed hitboxes of blocks that keep their block
  formed_shapes/multiblock/<id>.json formed hitboxes of Multiblock Parts
```

## Textures and models (art workflow)

- Most textures and the generated split models come from a scratch generator (outside the repository) that writes
  16×16 PNGs and OBJ files straight into `src/main/resources`. The user then improves or replaces what they like.
- `art/drafts/` keeps generated drafts of textures the user chose to keep in their own version (oil, repair kit,
  upgrades, high-speed gearbox, wooden propeller side, creative energy source (block since removed)), for later work.
- User-authored and to be left alone: the Radiator model, its textures and its port models, and the textures that
  were reverted to the user's versions.
- Split model frame: one unit = one block, the controller's cell is x 0..1, y 0..1, z 0..1, and the model faces north
  (its front is −z). Model +x is the structure's left (x = −right), +y is up, +z is back. Long faces must be split at
  block borders, and only member cells are drawn. Check a new model on the formed structure in game, not only in a
  viewer.

## Lang keys

| Prefix | For |
|---|---|
| `block.` / `item.` / `fluid_type.` | names |
| `tooltip.immersive_engines.*` | item tooltips (`appendHoverText`) |
| `gui.immersive_engines.*` | screens and goggle lines (`gui.immersive_engines.goggles.*`) |
| `message.immersive_engines.*` | chat and action-bar messages |
| `advancement.immersive_engines.*` | advancement titles and descriptions |
| `container.immersive_engines.*` | menu titles |
| `creativetab.immersive_engines.*` | the creative tab |
| `subtitles.immersive_engines.*` | sound subtitles |
| `immersive_engines.ponder.<scene>.header` / `.text_N` | Ponder (N = order of the `text(...)` calls in the scene) |
| `immersive_engines.ponder.tag.*` | Ponder tags |

Players see "RPM", never "IE-RPM".

## Configs

| File | Class | Contents |
|---|---|---|
| `config/immersive_engines-common.toml` | `IEConfig` | Recipe switches (each recipe can be turned off), periodic network and structure validation intervals, Power Grid options |
| `config/immersive_engines-client.toml` | `IEClientConfig` | Client options, e.g. the engine audio mode (LIVE / SAMPLES) |

Recipe switches work through the recipe condition `immersive_engines:recipe_enabled` (`RecipeEnabledCondition`),
applied on `/reload` or world start. One switch per key in `IEConfig.RECIPE_KEYS` (snake_case key, camelCase config
name, e.g. `engine_casing` → `engineCasing`); every block and item has a recipe except the Alternator (hand-written,
Power Grid only) and Coolant (Create mixing). To add one: append the key to `RECIPE_KEYS`, then save the recipe with
`.save(enabled(recipeOutput, "<key>"))` in `IERecipeProvider`.

## Structure files: how to edit

1. Place the structure in a world (`/place template immersive_engines:multiblock/<id>` gives the current one).
2. Change it and save it with a Structure Block that contains exactly one controller (its facing = the front).
3. Copy the `.nbt` to `data/immersive_engines/structure/multiblock/<id>.nbt`. The Ponder scene uses its own
   schematic under `assets/.../ponder/`, so update that too if the scene shows the structure.
4. If new block types joined: add their hitboxes in `formed_shapes/multiblock/<id>.json`, and geometry for every new
   member cell in the split model (otherwise those cells are invisible once formed).
5. Run the GameTests: several of them build structures from the file and form them.
