# `net.alexthecreator.immersive_engines.util`

## FluidContainerSounds

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/util/FluidContainerSounds.java)

Bucket (or other container) ↔ tank interaction with a sound for every fluid. NeoForge's
`FluidUtil` plays only the sound the fluid type defines; other mods' fluids (e.g. Create: Diesel Generators\'
fuels) define none, so the vanilla bucket sounds are played for them instead.

<details><summary>Public members (1)</summary>

- `interact(player, hand, level, pos, handler)` *(static)* — Like InteractionHand, IFluidHandler), with a fallback sound.

</details>

## IETags

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/util/IETags.java)

Tag keys of the mod (blocks, items, fluids) in one place, so code and datagen use the same ids.

<details><summary>Public members (3)</summary>

- `Blocks` *(static)* — class
- `Items` *(static)* — class
- `Fluids` *(static)* — class

</details>

