# Create Aeronautics: Immersive Engines

Immersive engines and a dedicated high-speed drivetrain for Create Aeronautics.

- **Mod ID:** `immersive_engines`
- **Minecraft:** 1.21.1
- **Loader:** NeoForge 21.1.x
- **Java:** 21

Status: Release Candidate 1.

## Features

- Simulated multiblock engines: the Simple 4-Stroke I4 (gasoline and diesel), the Gigantic Marine Diesel,
  the Electric Engine and the Turbofan. Each one has fuel, heat, oil, wear, a starter, upgrades and a
  maintenance hatch.
- Engine Ports: they can output power, take in fuel, energy, coolant or air, give out exhaust, and take or give
  redstone signals.
- A high-speed drivetrain that runs separately from Create's rotation: shafts, gearboxes with clutches,
  a CVT, clutches and a converter to Create rotation.
- Radiators with an external coolant loop.
- High-speed large propellers and the Gigantic Propeller for Create Aeronautics ships.
- Ponder scenes, Create goggle overlays, advancements, and engine sounds generated live.

## Mod compatibility

| Mod | Needed | What it adds |
|---|---|---|
| [Create](https://modrinth.com/mod/create) 6.0.10+ | Required | Base mod: rotation, goggles, Ponder, casings, pipes. The High-Speed Converter links the drivetrain to Create rotation. |
| [Sable](https://github.com/ryanhcode/sable) 2.0.6+ (with [Create Aeronautics](https://modrinth.com/mod/create-aeronautics)) | Required | Ships: propeller and turbofan thrust, air speed, propeller wash. |
| Create: Power Grid 0.6.2+ | Optional | Energy ports can be wired. Adds the Alternator, an electric starter supply and power for the Electric Engine. Its ambient temperature is used for engine cooling. |
| Cold Sweat | Optional | Engines take the world temperature from it. Warm engines and radiators heat their surroundings. |
| CC: Tweaked 1.122.0+ | Optional | Peripherals for engines, gearboxes, clutches and propellers. |
| Fuel mods (e.g. Create: Diesel Generators, Create: The Factory Must Grow) | Optional | The mod has no fuels of its own. Engines burn anything in the common tags `#c:gasoline`, `#c:diesel` / `#c:biodiesel`, `#c:kerosene` (turbofan) and `#c:heavy_oil` (marine diesel). The last two fall back to diesel when no mod adds them. Air and exhaust ports use `#c:air` and `#c:exhaust` / `#c:carbon_dioxide`, and are only offered when such a fluid exists. Modpacks can extend all tags with data packs. |

## API for addons

Addons can register their own engines, add blocks to the high-speed drivetrain and read or control engines through
the `net.alexthecreator.immersive_engines.api` package (entry point: `ImmersiveEnginesApi`). Everything outside
`api` is internal. See [wiki/api.md](wiki/api.md).

## Building

```
./gradlew build        # compile and package
./gradlew runData      # regenerate data into src/generated/resources
./gradlew runClient    # launch a development client
```

## License

See `LICENSE.md` (code: MIT; assets under `src/main/resources/assets`: All Rights Reserved).

## Attribution

This project was started from Kaupenjoe's NeoForge 1.21.X tutorial repository (branch `11-datagen`,
https://github.com/Tutorials-By-Kaupenjoe/NeoForge-Tutorial-1.21.X), which itself is based on the
NeoForged MDK. Both are MIT-licensed; their notices are preserved in `TEMPLATE_LICENSE.txt`.

The idea of drawing a formed multiblock from one whole-structure OBJ model cut into per-block cells
("split models") comes from BluSunrize's Immersive Engineering (https://github.com/BluSunrize/ImmersiveEngineering).
Thanks for the inspiration! No Immersive Engineering code or assets are used: this mod's split-model loader
(`client/render/model/SplitCellGeometry`) is its own implementation on top of NeoForge's model API.

This project is not affiliated with or endorsed by Kaupenjoe, the NeoForged project, the Create / Create Aeronautics teams,
or BluSunrize / Immersive Engineering.
