# Immersive Engines: developer wiki

Internal documentation for working on the mod: how its systems work, where things live and how to change them.
Player-facing information is in the main [README](../README.md).

## Guides

| Page | Contents |
|---|---|
| [Architecture](architecture.md) | Entry points, packages, client/server separation, registration, the server tick |
| [API](api.md) | The official addon API: packages, what is stable, register an engine, add a drivetrain block, read an engine |
| [Engines](engines.md) | Engine types and their API, the engine simulation, fuel, heat, wear, upgrades, Engine Ports and modes |
| [Drivetrain](drivetrain.md) | The high-speed (RPM) network, solver, gearboxes, clutches, CVT, converter, propellers |
| [Multiblocks](multiblocks.md) | Structure files, forming, Multiblock Parts, port slots, hitboxes, structure checks |
| [Client](client.md) | Split models, formed port models, Flywheel visuals and animations, screens, goggles, sounds |
| [Compatibility](compat.md) | Create, Sable / Aeronautics, Power Grid, Cold Sweat, CC: Tweaked, fuel mods: how each is kept optional |
| [Data and assets](data-and-assets.md) | Resource layout, what is generated and what is hand-written, configs, recipes, lang |
| [Ponder](ponder.md) | Scenes, schematics, lang keys, the camera trick, forming in a scene |
| [Testing](testing.md) | Unit tests, GameTests (four setups), data generation, what each check proves |
| [How-to](howto.md) | Step lists: add an engine type, change a multiblock, add a port mode, add a Ponder scene, and more |

## Class reference

[reference/](reference/README.md) has one page per package with every class, its class comment and its public
members. It is generated from the Javadoc, so a better class comment directly improves the wiki. To regenerate it,
run the `WikiGen` tool (see [Testing → Regenerating the reference](testing.md#regenerating-the-class-reference)).

## Conventions

- Screens draw backgrounds, slots, bars and separators with `client/screen/GuiSkin` and use its text colours. The
  look comes from `assets/immersive_engines/gui_skin.json` (default: Minecraft's grey container textures); the
  built-in resource pack "Immersive Engines: Dark GUI" (`resourcepacks/dark_mode`, registered in `IEClientEvents`)
  replaces that file with dark textures and light text. See [Client](client.md#gui-skin).
- Players see **RPM**; "IE-RPM" is only used inside the code and these docs to tell the mod's own speed apart
  from Create's rotation speed.
- Hitboxes are hand-written boxes, never derived from models.
- Each formed structure has one split OBJ model in a blocky style, with no vibration.
- The English lang file `assets/immersive_engines/lang/en_us.json` is hand-written (no lang datagen). New keys go
  next to related keys.
- Common code must never load client classes: client code lives in `client/` (and `compat/*/client`) and is
  reached only through client-only events or lambdas that run on the client.
