# Ponder

Reference pages: [compat.ponder](reference/compat.ponder.md), [compat.ponder.scenes](reference/compat.ponder.scenes.md).

## Pieces

| Class / file | Role |
|---|---|
| `IEPonderPlugin` | Ponder plugin: registers scenes and tags |
| `IEPonderScenes` | Which item shows which storyboard: `helper.forComponents(item).addStoryBoard(path, scene, tag)` |
| `IEPonderTags` | Tags: building engines, using engines, the high-speed drivetrain |
| `IEPonderInstructions` | Sets the shown high-speed RPM of blocks in a scene (Ponder runs no drivetrain simulation), like Create's `setKineticSpeed` |
| `scenes/EngineScenes` | Building the I4 and the Gigantic Marine Diesel (incl. the forming step) |
| `scenes/OperationScenes` | Using Engine Ports |
| `scenes/HighSpeedScenes` | Drivetrain components (empty so far; schematic `manual_clutch.nbt` exists) |
| `assets/immersive_engines/ponder/engine/<path>.nbt` | Schematics: `building/`, `operation/`, `high_speed_components/` |

## Lang keys (required)

Ponder shows lang keys, not the strings in the code. Every scene needs these keys in `en_us.json`:

```
immersive_engines.ponder.<scene id>.header     = the title, from scene.title("<scene id>", "...")
immersive_engines.ponder.<scene id>.text_1     = the first .text("...") call in the scene, text_2 the second, ...
immersive_engines.ponder.tag.<tag path>        = tag title, plus .description
```

Numbering follows the order of the `text(...)` calls in the code. When a text is inserted or removed, renumber the
keys after it.

## Forming a structure in a scene

`EngineScenes.transformEngine(scene, util, controller, facing, definition, extraPorts, extraKind, particles)` does
what `MultiblockFormation.tryForm` does, inside the scene:

- members become Multiblock Parts (block entity: multiblock id + offset, so the part draws its cell of the split
  model);
- Engine Ports at port slots get `FORMED` and the kind of their slot (`EnginePortKind`, e.g. full-block ports on the
  marine diesel);
- `extraPorts` are ports that are shown elsewhere than their slot (moved in by the scene); they get `extraKind`.

The Engine Port kind is set through block entity NBT (`Kind`) before the state change, so the redraw picks the right
model.

## Camera moves

Ponder has no camera position API. To "move the camera up", move everything that is shown down instead, as Create's
`ElevatorScenes.elevator()` does:

```java
ElementLink<WorldSectionElement> camera = scene.world().makeSectionIndependent(shownSoFar);
scene.world().moveSection(camera, util.vector().of(0, -4, 0), 20);   // "camera" up by 4
scene.world().showSectionAndMerge(nextLayer, Direction.DOWN, camera); // new blocks join the moved section
scene.world().moveSection(camera, util.vector().of(0, 4, 0), 20);    // back down
```

Rules: the selection must not include blocks hidden earlier (they would show again). Independent sections that were
made earlier (moved ports) must be moved too. `presentEngine(..., link)` builds layers merged into such a section.
`rotateCameraY` exists for turning the view.
