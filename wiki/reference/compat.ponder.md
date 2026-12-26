# `net.alexthecreator.immersive_engines.compat.ponder`

## IEPonderInstructions

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/compat/ponder/IEPonderInstructions.java)

CLIENT ONLY. Ponder instructions for the high-speed drivetrain, the counterpart of Create's
`CreateSceneBuilder.WorldInstructions#setKineticSpeed`.

Ponder levels are client-side and run no drivetrain simulation, so these instructions set the **shown** speed
directly (`DisplayedSpeed`): no torque, inertia or load is involved — the "network" effectively has unlimited
torque and reaches the speed at once. Like Create, the speed is not propagated through the blocks: select every
block that should turn at this speed (the engine, propellers on this shaft, converters). Blocks without an animation
(shafts, gearboxes, clutches) are static models and ignore it.

```
IEPonderInstructions.setDrivetrainSpeed(scene, util.select().fromTo(4, 1, 1, 4, 1, 8), 3000);
scene.idle(40);
IEPonderInstructions.setDrivetrainSpeed(scene, util.select().fromTo(4, 1, 1, 4, 1, 8), 0); // stop

```

<details><summary>Public members (2)</summary>

- `setDrivetrainSpeed(scene, selection, rpm)` *(static)* — Shows every drivetrain block in `selection` turning at `rpm` (high-speed RPM of its input shaft).
- `setEngineState(scene, controller, state)` *(static)* — Shows the engine controller at `controller` in `state` (speed unchanged).

</details>

## IEPonderPlugin

*class* `implements PonderPlugin` · [source](../../src/main/java/net/alexthecreator/immersive_engines/compat/ponder/IEPonderPlugin.java)

Ponder plugin of the mod: registers its scenes (`IEPonderScenes`) and tags (`IEPonderTags`) with Create's Ponder.

<details><summary>Public members (6)</summary>

- `getModId()`
- `registerScenes(helper)`
- `registerTags(helper)`
- `registerSharedText(helper)`
- `onPonderLevelRestore(ponderLevel)`
- `indexExclusions(helper)`

</details>

## IEPonderScenes

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/compat/ponder/IEPonderScenes.java)

Registers every Ponder storyboard: which item shows which scene (schematic under `assets/immersive_engines/ponder/`)
and its tag. Scene texts need English lang keys (`immersive_engines.ponder.<scene>.header` / `text_N`).

<details><summary>Public members (1)</summary>

- `register(helper)` *(static)*

</details>

## IEPonderTags

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/compat/ponder/IEPonderTags.java)

The mod's Ponder tags (building engines, using engines, the high-speed drivetrain) and the items listed under each.

<details><summary>Public members (4)</summary>

- `BUILDING_IMMERSIVE_ENGINES_TAG` *(static)* — ResourceLocation
- `USING_IMMERSIVE_ENGINES_TAG` *(static)* — ResourceLocation
- `HIGH_SPEED_IMMERSIVE_ENGINES_TAG` *(static)* — ResourceLocation
- `register(helper)` *(static)*

</details>

