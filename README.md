# Create Aeronautics: Immersive Engines

Immersive engines and a dedicated high-speed drivetrain for Create Aeronautics.

- **Mod ID:** `create_aeronautics_immersive_engines`
- **Minecraft:** 1.21.1
- **Loader:** NeoForge 21.1.x
- **Java:** 21

Status: early development. See `PROGRESS.md` for what is actually implemented and `SPEC.md` for the planned design.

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
