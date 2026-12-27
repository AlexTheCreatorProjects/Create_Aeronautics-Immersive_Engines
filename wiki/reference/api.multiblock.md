# `net.alexthecreator.immersive_engines.api.multiblock`

Multiblock API: where Engine Ports may sit in an engine structure (`PortSlot`).

## PortSlot

*record* `(Vec3i offset, RelativeFacing outward)` · [source](../../src/main/java/net/alexthecreator/immersive_engines/api/multiblock/PortSlot.java)

A position in an engine structure where an Engine Port may replace the structure's block.

- **@param** offset  controller-local offset `(right, up, back)` of the slot
- **@param** outward the port's connection face (away from the engine), relative to the engine

## RelativeFacing

*enum* · [source](../../src/main/java/net/alexthecreator/immersive_engines/api/multiblock/RelativeFacing.java)

A direction expressed relative to a multiblock structure (the controller's front is FRONT).

<details><summary>Public members (2)</summary>

- `resolve(controllerFacing)` — World direction for a controller facing `controllerFacing`.
- `of(world, controllerFacing)` *(static)* — Inverse of `resolve`.

</details>

