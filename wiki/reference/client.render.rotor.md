# `net.alexthecreator.immersive_engines.client.render.rotor`

## RotorModels

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/client/render/rotor/RotorModels.java)

CLIENT ONLY. Rotor drawing table: which JSON models make up each rotor and how they are arranged. Every rotor is a
hub model plus one blade *segment* model (one block long) repeated `segments` times outwards along each of
the `blades` blades, so any radius works with ordinary JSON models (elements are limited to −16..32 px) and the
blade texture tiles instead of stretching.

Model space of the rotor models (edit the JSONs freely): the rotor axis is +Y through the model centre (8, 8, 8),
the air side is up (+Y), blade segments extend along +X over the whole block (x 0..16), centred at y = 8, z = 8.
The rotor centre is placed `axialOffset` blocks in front of the block entity's centre along its FACING.

<details><summary>Public members (2)</summary>

- `layout(kind)` *(static)*
- `registerAdditional(event)` *(static)* — The rotor models are not referenced by blockstates, so they must be registered to be baked.

</details>

## RotorRenderer

*class* `<T extends BlockEntity & PropellerRotorHost> implements BlockEntityRenderer<T>` · [source](../../src/main/java/net/alexthecreator/immersive_engines/client/render/rotor/RotorRenderer.java)

CLIENT ONLY. Fallback rotor drawing when Flywheel visualization is unavailable (backend "off"); with Flywheel on,
`RotorVisual` is used and this renderer is skipped. Same table and transform, so both draw the same rotor.

<details><summary>Public members (4)</summary>

- `render(blockEntity, partialTick, poseStack, buffers, packedLight, packedOverlay)`
- `getRenderBoundingBox(blockEntity)` — The whole rotor disk, so blade tips far from the block are not culled with it.
- `shouldRenderOffScreen(blockEntity)`
- `getViewDistance()`

</details>

## RotorTransform

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/client/render/rotor/RotorTransform.java)

CLIENT ONLY. Shared placement of rotor parts for the Flywheel visual and the fallback renderer (see `RotorModels`).

<details><summary>Public members (3)</summary>

- `partCount(layout)` *(static)* — Number of model instances a layout needs: the hub plus every blade segment.
- `apply(poseStack, facing, layout, angle, part)` *(static)* — Applies the transform of part `part` (0 = hub, then blade-major segments) to a pose stack positioned at the block entity's block origin.
- `lightPos(origin, facing, layout)` *(static)* — The block whose light the rotor uses: the one containing the rotor centre.

</details>

## RotorVisual

*class* `<T extends BlockEntity & PropellerRotorHost> extends AbstractBlockEntityVisual<T> implements SimpleDynamicVisual` · [source](../../src/main/java/net/alexthecreator/immersive_engines/client/render/rotor/RotorVisual.java)

CLIENT ONLY. Spinning propeller rotor as Flywheel 1.0.6 instances (one per hub and blade segment, see
`RotorModels`). Purely visual: it reads the synced rotor kind, facing and blade angle and never affects
thrust. The rotor is rebuilt when its kind changes (rotor mounted/removed, housing formed/broken).

Flywheel culls each instance against its model's bounding sphere transformed by the instance pose (checked in
`flywheel:instance/cull/transformed.glsl`), so blade segments far from the block are culled correctly.
Light: one flat light value from the block at the rotor centre for the whole rotor.

<details><summary>Public members (4)</summary>

- `beginFrame(ctx)`
- `updateLight(partialTick)`
- `setSectionCollector(sectionCollector)` — Light updates must also come from the section holding the rotor centre.
- `collectCrumblingInstances(consumer)`

</details>

