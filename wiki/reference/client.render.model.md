# `net.alexthecreator.immersive_engines.client.render.model`

## EnginePortBakedModel

*class* `implements IDynamicBakedModel` · [source](../../src/main/java/net/alexthecreator/immersive_engines/client/render/model/EnginePortBakedModel.java)

CLIENT ONLY. Baked formed Engine Port (see `EnginePortGeometry`): draws the model of the kind its block entity
names (`EnginePortBlockEntity#KIND`); without data, or for a kind the file does not list, the engine look.

<details><summary>Public members (12)</summary>

- `getModelData(level, pos, state, data)`
- `getQuads(state, side, rand, data, renderType)`
- `getRenderTypes(state, rand, data)`
- `useAmbientOcclusion(state, data, renderType)`
- `getParticleIcon(data)`
- `useAmbientOcclusion()`
- `isGui3d()`
- `usesBlockLight()`
- `isCustomRenderer()`
- `getParticleIcon()`
- `getTransforms()`
- `getOverrides()`

</details>

## EnginePortGeometry

*record* `(Map<EnginePortKind, Kind> kinds) implements IUnbakedGeometry<EnginePortGeometry>` · [source](../../src/main/java/net/alexthecreator/immersive_engines/client/render/model/EnginePortGeometry.java)

CLIENT ONLY. Formed Engine Port model. Loader `immersive_engines:engine_port`:

```
{ "loader": "immersive_engines:engine_port",
  "kinds": { "engine": { "model": "<model>", "y": 90 }, "gearbox_input": { "model": "<model>" }, ... } }

```

One model per `EnginePortKind`, each baked with the blockstate's rotation plus its own extra `y`
(degrees, multiple of 90; e.g. the fuel pipe, authored along Z). The port's block entity names its kind (model
data), see `EnginePortBakedModel`. The blockstate still chooses the formed facing and the mode.

<details><summary>Public members (3)</summary>

- `LOADER_ID` *(static)* — ResourceLocation
- `resolveParents(modelGetter, context)`
- `bake(context, baker, spriteGetter, modelState, overrides)`

</details>

## MultiblockPartBakedModel

*class* `implements IDynamicBakedModel` · [source](../../src/main/java/net/alexthecreator/immersive_engines/client/render/model/MultiblockPartBakedModel.java)

CLIENT ONLY. Baked Multiblock Part model (see `MultiblockPartGeometry`): picks, per part, its cell of a split
whole-structure model, or delegates everything (quads, render types, AO, particle, model data such as Create's
connected textures) to the model of the part's original block.

<details><summary>Public members (11)</summary>

- `getModelData(level, pos, state, data)`
- `getQuads(state, side, rand, data, renderType)`
- `getRenderTypes(state, rand, data)`
- `useAmbientOcclusion(state, data, renderType)`
- `getParticleIcon(data)`
- `useAmbientOcclusion()`
- `isGui3d()`
- `usesBlockLight()`
- `isCustomRenderer()`
- `getParticleIcon()`
- `getOverrides()`

</details>

## MultiblockPartGeometry

*record* `(Map<ResourceLocation, ResourceLocation> splitModels) implements IUnbakedGeometry<MultiblockPartGeometry>` · [source](../../src/main/java/net/alexthecreator/immersive_engines/client/render/model/MultiblockPartGeometry.java)

CLIENT ONLY. Model of the Multiblock Part. Loader `immersive_engines:multiblock_part`:

```
{ "loader": "immersive_engines:multiblock_part",
  "textures": { "particle": "..." },
  "split_models": { "<multiblock id>": "<whole-structure model>", ... } }

```

Every whole-structure model is baked once and split into its cells (`SplitCellGeometry#split`), rotated by
the part's blockstate (structure facing). At render time the part's block entity names its multiblock and offset
(model data): a multiblock listed here draws that cell; any other multiblock draws the part's original block model
(e.g. Create's Andesite Casing in gearboxes). Ordinary chunk geometry: smooth light, AO, cracks, Sable.

<details><summary>Public members (3)</summary>

- `LOADER_ID` *(static)* — ResourceLocation
- `resolveParents(modelGetter, context)`
- `bake(context, baker, spriteGetter, modelState, overrides)`

</details>

## SplitCellBakedModel

*class* `extends BakedModelWrapper<BakedModel>` · [source](../../src/main/java/net/alexthecreator/immersive_engines/client/render/model/SplitCellBakedModel.java)

CLIENT ONLY. A block's cell of a split model (see `SplitCellGeometry`). Everything except the quads (render
types, particle texture, AO, transforms) comes from the whole model. All quads are unculled: formed blocks do not
occlude anyway, and the whole model's cull faces would refer to the controller block. One render type per whole
model is assumed (the cell's quads are returned for each render type the whole model reports).

<details><summary>Public members (2)</summary>

- `getQuads(state, side, rand)`
- `getQuads(state, side, rand, extraData, renderType)`

</details>

## SplitCellGeometry

*record* `(ResourceLocation model, Vec3i cell) implements IUnbakedGeometry<SplitCellGeometry>` · [source](../../src/main/java/net/alexthecreator/immersive_engines/client/render/model/SplitCellGeometry.java)

CLIENT ONLY. One block's cell of a whole-structure model ("split model"; own implementation of the idea Immersive
Engineering uses for its multiblocks). Loader `immersive_engines:split_cell`:

```
{ "loader": "immersive_engines:split_cell",
  "model": "immersive_engines:block/formed/i4/gasoline", // any model: OBJ, JSON, ...
  "cell": [right, up, back] }                                                // layout offset of this block

```

At bake time the whole model is baked once (unrotated; vanilla caches it), every face whose centre lies in this
cell (`SplitCells`) is moved into the block (0..1) and rotated by the blockstate's `y`, exactly like a
normal block model. The result is ordinary chunk geometry: smooth light, AO, breaking cracks and Sable sub-levels
work as for any block. Render type, particle texture, AO flag etc. come from the whole model. Faces are not clipped:
a face crossing a cell border is drawn whole by the block holding its centre, so split long faces at block borders.

<details><summary>Public members (4)</summary>

- `LOADER_ID` *(static)* — ResourceLocation
- `resolveParents(modelGetter, context)`
- `bake(context, baker, spriteGetter, modelState, overrides)`
- `split(whole, modelState)` *(static)* — Splits a whole-structure model into its cells: layout offset `(right, up, back)` → that cell's quads, moved into the block (0..1) and rotated by `modelState` (the blockstate rotation).

</details>

