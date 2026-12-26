# How-to

Short step lists for common changes. Each one ends with the checks in [Testing](testing.md).

## Add an engine type

1. **Blocks:** register a controller block (`EngineControllerBlock`) in `IEBlocks`, plus any new member blocks.
2. **Structure:** build it in game, save it with a Structure Block and copy it to
   `data/immersive_engines/structure/multiblock/<id>.nbt` (one controller; its facing = the front).
3. **Multiblock:** declare it in `IEMultiblocks` with its port slots (`withPortSlots` for ports in solid walls, or
   your own builder calls with `alternative` + `piece`). If the structure has a Maintenance Hatch, the hatch
   screen works without more code.
4. **Tuning:** add an `EngineDefinition` in `EngineDefinitions` (torque curve, idle, redline, inertia, heat, fuel use).
5. **Engine type:** register it in `IEEngineTypes` with `EngineType.builder(id, controller)` (structure, engine
   runtime, fuel, output, sound, extras). The shared `ENGINE_CONTROLLER` block entity type picks it up.
6. **Looks:** make the split model (`models/block/formed/<dir>/<name>.obj/.mtl/.json`), add it to
   `models/block/multiblock_part.json` → `split_models`, and add a `SplitModel` constant + `splitFor` branch in
   `IEBlockStateProvider`. Add hitboxes in `formed_shapes/multiblock/<id>.json` where full cubes are wrong.
7. **Upgrades:** check `EngineType.allowsUpgrade` (Insulation must fit every engine).
8. **Text:** block names, controller tooltip, advancement if wanted (`IEAdvancements` + lang), Ponder scene if
   wanted.
9. Add a GameTest that forms it and runs it (see `MarineDieselGameTests`, `ElectricTurbofanGameTests`).

## Change a multiblock layout

See [Data and assets → Structure files](data-and-assets.md#structure-files-how-to-edit). Offsets in code (port
slots, positions in hitbox files) are relative to the controller, so adding or moving other blocks keeps them valid.
Moving the controller inside the structure shifts every offset.

## Add an Engine Port mode

1. Append the mode to the **end** of `EnginePortMode` with its group (ordinal = menu button id; names are saved).
2. Handle it: capabilities in `IECapabilities` / `EnginePortBlockEntity`, behaviour in
   `EngineControllerBlockEntity` (environment, outputs), redstone in `EngineRedstone`.
3. Lang: `gui.immersive_engines.port_mode.<mode in lower case>` and `.description`, and the goggle and action-bar texts.
4. Formed look, if it needs its own: the port models in `IEBlockStateProvider` (mode looks) and `EnginePortGeometry`.
5. `PortModeScreen` lays out the buttons from the enum (redstone groups in the second row, the rest in the first). A
   new group also needs a stripe colour in `PortModeScreen` and a caption key `gui.immersive_engines.port_mode.group.<group>`.

## Add an upgrade

Append to `EngineUpgrade` (saved by name: never rename), add the item `<name>_upgrade` in `IEItems`
(`EngineUpgradeItem`), its effect in `EngineUpgrades`, a recipe in `IERecipeProvider` with its key in
`IEConfig.RECIPE_KEYS`, texture, lang and tooltip.

## Add a Ponder scene

1. Save a schematic to `assets/immersive_engines/ponder/engine/<folder>/<name>.nbt`.
2. Write the scene method in `compat/ponder/scenes/*Scenes` (`scene.title(id, ...)`, `text(...)`, ...).
3. Register it in `IEPonderScenes` for every item that should show it.
4. Add `immersive_engines.ponder.<id>.header` and `text_1..N` to `en_us.json` (see [Ponder](ponder.md)).

## Add a lang key

Edit `assets/immersive_engines/lang/en_us.json` by hand; put the key next to related keys. Never say "IE-RPM" to
players.

## Regenerate the generated split models and textures

The generator used for the art pass is a scratch tool outside the repository. Its output is committed. When
changing generated models by hand, keep faces split at block borders and remember that only member cells are drawn.

## Optional mod integration

See [Compatibility → Adding an integration](compat.md#adding-an-integration).
