# `net.alexthecreator.immersive_engines.client.render`

## CasingConnectedTextures

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/client/render/CasingConnectedTextures.java)

CLIENT ONLY. Create's connected textures for the Andesite Casing look of gearboxes, registered like Create registers
its own casings (verified in Create 6.0.10): an entry in `CreateClient.CASING_CONNECTIVITY` so the blocks connect
with each other and with real Andesite Casings, plus a `CTModel` wrapper on the models drawing the casing.

  
- Multiblock Part: connects on every face (only parts that draw an Andesite Casing show it).
  
- Engine Port: only while formed as a gearbox input or output (`EnginePortBlock#GEARBOX`; Create's test sees
      only the blockstate). Its CT wrapper sits on the gearbox looks inside its model
      (`EnginePortGeometry`), not on the whole block: a wrapper around the whole model would drop the
      block entity's model data, and with it the port's kind (radiator ports looked like engine ports).

<details><summary>Public members (1)</summary>

- `registerConnectivity()` *(static)* — From client setup (needs the registered block instances).

</details>

## EngineAnimationRenderer

*class* `implements BlockEntityRenderer<EngineControllerBlockEntity>` · [source](../../src/main/java/net/alexthecreator/immersive_engines/client/render/EngineAnimationRenderer.java)

CLIENT ONLY. Draws the moving parts of a formed engine (see `EngineFlywheelApi`). Static formed geometry is
chunk-rendered via blockstates; only parts that move are drawn here each frame. Purely presentational: it reads the
synced formed blockstate and the client-side crank angle, and never affects the simulation.

This is the **fallback**: when Flywheel visualization is active (default with Create),
`EngineMovingPartsVisual` draws the parts instanced and this renderer is skipped. It still runs when the
Flywheel backend is "off" or unsupported. Both use `MovingPartTransform`, so they draw the same thing.
Parts use per-part flat light, not vanilla smooth lighting/AO.

<details><summary>Public members (2)</summary>

- `render(controller, partialTick, poseStack, buffers, packedLight, packedOverlay)`
- `getRenderBoundingBox(controller)` — Cover every slot that has a moving part (+1 block for overhang) so parts are not culled with the controller.

</details>

## EngineMovingPartsVisual

*class* `extends AbstractBlockEntityVisual<EngineControllerBlockEntity> implements SimpleDynamicVisual` · [source](../../src/main/java/net/alexthecreator/immersive_engines/client/render/EngineMovingPartsVisual.java)

CLIENT ONLY. The engine's moving parts (`EngineFlywheelApi`) as Flywheel 1.0.6 instances
instead of per-frame block-entity rendering. Same table, same models, same transform (`MovingPartTransform`)
as the fallback `EngineAnimationRenderer`; only the drawing path differs.

Lifecycle (verified in Flywheel 1.0.6 sources): created when the controller's chunk section is compiled with a
visualization backend on; `beginFrame` runs every frame (possibly off the main thread, never at the same time
as a level tick) and only touches this visual's own instances; deleted on unload/removal and recreated on resource
or renderer reload. The block state is read live each frame, so forming/unforming hides/shows the parts without
recreating the visual. Registered by `EngineVisuals` only when the client config enables it.

<details><summary>Public members (4)</summary>

- `beginFrame(ctx)`
- `updateLight(partialTick)`
- `setSectionCollector(sectionCollector)` — Light updates must come from every section a part sits in, not only the controller's.
- `collectCrumblingInstances(consumer)`

</details>

## EngineVisuals

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/client/render/EngineVisuals.java)

CLIENT ONLY. Registers the Flywheel visuals: the engine controller's moving parts and the propeller rotors
(`RotorVisual`), the same
way `compat/create/client/CreateClientCompat` registers the converter visual. Flywheel ships with Create, a
required dependency, so its classes are always present on the client; this class is never loaded on a server.

When visualization is unavailable (Flywheel backend "off", or a level Flywheel does not support) Flywheel does not
take the block entity and `EngineAnimationRenderer` draws the parts as before. With
`render.flywheelMovingParts = false` the visualizer is not registered at all (restart needed).

<details><summary>Public members (1)</summary>

- `register()` *(static)* — Call on the main thread during client setup (`FMLClientSetupEvent#enqueueWork`).

</details>

## MovingPartTransform

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/client/render/MovingPartTransform.java)

CLIENT ONLY. The one transform of a `EngineFlywheelApi.MovingPart`, shared by the block-entity renderer
(`EngineAnimationRenderer`) and the Flywheel visual (`EngineMovingPartsVisual`) so both draw a part in
exactly the same place. The pose stack must already be at the controller block's origin (BER: as given; visual:
translated to the controller's visual position).

<details><summary>Public members (2)</summary>

- `slotOffset(facing, part)` *(static)* — Controller-relative block offset of the part's slot.
- `apply(poseStack, facing, part, ctx)` *(static)* — Applies slot offset and facing (parts are authored facing north), then the part's animation steps in order.

</details>

## Unit tests

- `MovingPartTransformTest` — The shared moving-part transform used by both the block-entity renderer and the Flywheel visual, driven by `EngineFlywheelApi` part declarations.

