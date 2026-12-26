# `net.alexthecreator.immersive_engines.multiblock`

## FormFeedback

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/multiblock/FormFeedback.java)

Player feedback for form attempts, shared by all multiblock controllers (server side).

<details><summary>Public members (2)</summary>

- `shown(level, pos)` *(static)* — The position to show the player: on an Aeronautics ship, block positions are inside the ship's far-away plot (millions of blocks out), so they are mapped to where that block currently is in the world.
- `highlight(player, level, controller, def, formed)` *(static)* — After a form attempt: highlights every wrong (red) or missing (green) block for the player, or clears the highlight when the structure formed (`formed`).

</details>

## FormedShapeData

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/multiblock/FormedShapeData.java)

Pure data side of the formed hitboxes (see `FormedShapes`). One optional file per block type:
`data/<modid>/formed_shapes/<block>.json`, read from the mod jar (classpath), so the dedicated server and
every client use identical collision shapes. It is not a datapack resource and cannot be overridden by packs.

```
{
  "default": { "boxes": [[3, 0, 1, 13, 16, 15]] },
  "pieces":  { "1": { "boxes": [[1, 0, 0, 15, 14, 16]] } }
}

```

  
- `default` applies to every formed state; `pieces` overrides it per value of the block's
      `piece` blockstate property. A state without a shape stays a full cube.
  
- A shape is `"boxes"`: `[x1, y1, z1, x2, y2, z2]` in pixels, written by hand. Hitboxes are
      deliberately not derived from the models (user decision 2026-12-05): a few hand-picked boxes stay cheap and
      predictable for collision, and changing the art never changes gameplay.
  
- Coordinates are authored like the formed models: for an engine facing NORTH; they are rotated to the actual
      engine facing. Everything is clamped to the block (0–16): Minecraft's collision only reliably handles shapes
      inside their own block.

<details><summary>Public members (4)</summary>

- `DEFAULT` *(static)* — int: Key of `default` in `load`'s result.
- `classpath()` *(static)*
- `load(source, namespace, blockPath)` *(static)* — - **@return** piece value (`DEFAULT` for "default") → clamped boxes; empty map when the block has no file - **@throws** IllegalArgumentException on a malformed file (message names the file)
- `loadMultiblock(source, namespace, multiblockPath)` *(static)* — - **@throws** IllegalArgumentException on a malformed file (message names the file)

</details>

## FormedShapes

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/multiblock/FormedShapes.java)

Hitboxes (outline + collision) of formed multiblock blocks, from optional per-block data files
(format: `FormedShapeData`). A block without a file, or a state without a matching shape, keeps its normal
full-cube shape; unformed blocks are never affected. Results are cached per block state (thread-safe: the server,
the client and chunk meshing threads may ask).

Vanilla caches a state's collision shape when block states are built, so the file is read lazily from the mod
jar at that moment; a malformed file is logged and that block falls back to full cubes instead of crashing.

<details><summary>Public members (2)</summary>

- `shapeOrNull(state)` *(static)* — - **@return** the formed shape, or null to use the block's default shape
- `shapeOrNull(state, piece)` *(static)* — Same, for one piece of the block's file (Engine Ports: their `EnginePortKind`), falling back to the default.

</details>

## FormedState

*enum* `implements StringRepresentable` · [source](../../src/main/java/net/alexthecreator/immersive_engines/multiblock/FormedState.java)

Value of the `formed` blockstate property: either not formed, or formed as part of a multiblock whose
controller faces the given direction. Carrying the engine facing lets each block pick its rotated piece of the
formed model straight from its blockstate, so the formed engine is part of normal chunk rendering
(smooth lighting, ambient occlusion, block-breaking cracks) with no block entity renderer.

<details><summary>Public members (4)</summary>

- `isFormed()`
- `facing()` — Controller facing of the structure this block is formed into, or null when not formed.
- `of(controllerFacing)` *(static)*
- `getSerializedName()`

</details>

## HeatEmitter

*interface* · [source](../../src/main/java/net/alexthecreator/immersive_engines/multiblock/HeatEmitter.java)

A multiblock controller whose structure gives off heat, e.g. to Cold Sweat's player temperature
(`compat/coldsweat/MultiblockHeatBlockTemp`). Common code; no integration types.

## IEMultiblocks

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/multiblock/IEMultiblocks.java)

All multiblocks of the mod. Their shapes live in structure files
(`data/immersive_engines/structure/multiblock/<id>.nbt`, see `MultiblockTemplate`); this class only
adds what a structure file cannot say: which positions also accept an Engine Port, formed pieces and roles.

<details><summary>Public members (23)</summary>

- `I4_PORT_SLOTS` *(static)* — List<PortSlot>: Simple 4 Stroke I4 gasoline Engine — 3 wide, 3 high, 6 deep (23 blocks incl.
- `SIMPLE_4_STROKE_I4_GASOLINE_ENGINE` *(static)* — MultiblockDefinition
- `SIMPLE_4_STROKE_I4_DIESEL_ENGINE` *(static)* — MultiblockDefinition: Simple 4 Stroke I4 Diesel Engine: for now the same layout and port slots as the gasoline I4 with its own controller (structure file `simple_4_stroke_i4_diesel_engine.nbt`; re-export it to change the layout).
- `MARINE_PORT_SLOTS` *(static)* — List<PortSlot>: Gigantic Marine Diesel, structure file `gigantic_marine_diesel.nbt`: 4 wide × 7 high × 11 long plus the four fuel tanks, the scaffolding walkway on the front side and a staircase up to it (copycat steps on industrial ...
- `GIGANTIC_MARINE_DIESEL` *(static)* — MultiblockDefinition
- `ELECTRIC_PORT_SLOTS` *(static)* — List<PortSlot>: Electric Engine, structure file `electric_engine.nbt`: a 3×3×3 motor, controller in the middle of the front face (local (0,0,0)), body right −1..1, up −1..1, back 0..2.
- `ELECTRIC_ENGINE` *(static)* — MultiblockDefinition
- `TURBOFAN_PORT_SLOTS` *(static)* — List<PortSlot>: Turbofan, structure file `turbofan.nbt`: 3 long × 2 × 2, controller at the bottom of the middle segment's front face (local (0,0,0)), body right −1..1, up 0..1, back 0..1.
- `TURBOFAN` *(static)* — MultiblockDefinition
- `MECHANICAL_GEARBOX` *(static)* — MultiblockDefinition: Mechanical Gearbox, 5 long × 3 high × 3 deep (45 blocks).
- `ADVANCED_GEARBOX` *(static)* — MultiblockDefinition
- `GIGANTIC_PROPELLER` *(static)* — MultiblockDefinition: Gigantic Propeller — a solid 3×3×3 cube: the controller in the centre of the BACK face (its back face is the high-speed input), a Large Propeller Mount facing out in the centre of the FRONT face (2 blocks in front of ...
- `RADIATOR_INPUT` *(static)* — Vec3i: Radiator (external cooling) — a solid 3×3×3 cube: the Radiator Controller in the centre of the front face (local (0,0,0)), the cube behind it (right −1..1, up −1..1, back 0..2), two Engine Ports on the back face with ...
- `RADIATOR_OUTPUT` *(static)* — Vec3i
- `RADIATOR` *(static)* — MultiblockDefinition
- `gearboxInput(kind)` *(static)* — Controller-local offset of a gearbox's input connection (centre of the left end face).
- `gearboxOutput(kind)` *(static)* — Controller-local offset of a gearbox's output connection (centre of the right end face).
- `register(definition, portSlots)` *(static)* — Adds a multiblock (engines through `EngineTypes.register`).
- `all()` *(static)*
- `portSlots(definition)` *(static)*
- `portSlotAt(definition, offset)` *(static)* — The port slot at a controller-local offset, if any.
- `byId(id)` *(static)*
- `forController(block)` *(static)*

</details>

## MultiblockController

*interface* · [source](../../src/main/java/net/alexthecreator/immersive_engines/multiblock/MultiblockController.java)

Implemented by the block entity of a multiblock controller. Server-side calls unless noted.

Most members are Multiblock Parts while formed; the controller is their single owner (IE style) and the hooks below let it take over
what the original blocks did: their contents (`absorbMember` / `restoreMember`), their clicks and
their fluid capability. `original` is always the structure-file blockstate of that position, in world
orientation.

## MultiblockDefinition

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/multiblock/MultiblockDefinition.java)

A multiblock: its controller, and its members read from its structure file (`MultiblockTemplate`)
plus the few roles only code knows (alternatives, formed pieces, formed replacements), declared with
`builder`. The structure file is read on first use of `members()` (after registration), from the mod
jar. Validation/formation mechanics live in `StructureValidator` and `MultiblockFormation`.

<details><summary>Public members (10)</summary>

- `id()`
- `controller()`
- `allowsVertical()` — The controller may also face UP/DOWN (its block uses the 6-way `facing` property); only the gigantic propeller sets this.
- `members()` — Every member except the controller, in structure-file order.
- `offsets()`
- `memberAt(offset)` — The member at a controller-local offset, or null.
- `memberIndicesFor(block)` — Indices of members that accept `block`.
- `toString()`
- `builder(id, controller)` *(static)* — A definition whose structure file is `data/<id namespace>/structure/multiblock/<id path>.nbt`.
- `Builder` *(static)* — class

</details>

## MultiblockFormation

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/multiblock/MultiblockFormation.java)

World-side formation, validation and disassembly of multiblocks. Server-side only.

**Immersive Engineering style:** forming turns every member into a
`MultiblockPartBlock` (block entity: multiblock + offset; blockstate: structure facing), except members that
keep their own function (`FormedMemberBlock`, i.e. the Engine Port), which only get `FORMED`. The
controller keeps its block and gets `FORMED`. Disassembly turns every part back into the exact block of the
structure file (`MultiblockMember#stateFor`); the controller takes over and gives back what the original
blocks held (`MultiblockController#absorbMember` / `MultiblockController#restoreMember`).

Chunk safety: positions in unloaded chunks are never read (that would force-load them) and never written.
An unloaded member makes a check `UNKNOWN`, which never unforms a structure; a part left behind in an
unloaded chunk turns itself back later (`healOrphanedPart`).

<details><summary>Public members (17)</summary>

- `FORMED` *(static)* — EnumProperty<FormedState>: `none`, or the controller facing of the structure this block is formed into.
- `MAX_PIECE` *(static)* — int: Highest structure piece number (`MultiblockMember#piece`: an Engine Port's `EnginePortKind`).
- `controllerFacing(state)` *(static)* — The controller's front: its HORIZONTAL_FACING, or its 6-way FACING (vertical-capable controllers), or null.
- `isFormed(state)` *(static)*
- `rotateFormed(state, rotation)` *(static)* — Rotates the engine facing stored in `FORMED` together with the block (structure templates, and Sable ship disassembly, which re-places every block with `state.rotate(rotation)`).
- `mirrorFormed(state, mirror)` *(static)* — Mirrors the engine facing stored in `FORMED`.
- `becomesPart(state)` *(static)* — Whether a member block is replaced by a Multiblock Part when formed (everything but `FormedMemberBlock`s).
- `FormResult` — sealed interface
- `validate(level, origin, facing, def)` *(static)* — Checks a **formed** structure: every converted position must still be this structure's part (same multiblock, offset and facing), every `FormedMemberBlock` must still match and be formed.
- `validateForForming(level, origin, facing, def)` *(static)* — Checks the loose blocks of an unformed structure against the structure file.
- `isPartOf(level, pos, state, def, member, facing)` *(static)* — Whether the block at `pos` is the part of `def` at `member`'s offset, facing `facing`.
- `problems(level, origin, def)` *(static)* — Every loaded member position of the structure the controller at `origin` would form that does not match (for the in-world highlight; `tryForm` reports only the first).
- `tryForm(level, origin, def)` *(static)*
- `release(level, origin, facing, def)` *(static)* — Disassembles: clears FORMED on the controller (if still present), turns every loaded part of this structure back into its structure-file block and un-forms the formed members.
- `healOrphanedPart(level, pos)` *(static)* — Random tick of a part: if no formed controller owns it any more (its controller is loaded), it turns back into its structure-file block.
- `OwnerLookup` — sealed interface
- `findOwner(level, partPos, partState, ignoreController)` *(static)* — Finds the formed controller whose structure contains `partPos` as a member accepting `partState`'s block.

</details>

## MultiblockMember

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/multiblock/MultiblockMember.java)

One required position of a multiblock (read from the structure file, see `MultiblockTemplate`).

The block must match **exactly**: same block and the same blockstate as in the structure file, rotated with
the structure (e.g. a hatch or a hopper must face the right way). Only runtime properties that say nothing about
how the block was placed are ignored (`IGNORED`: the formed/piece state this mod sets itself, the Engine
Port's mode, waterlogging and redstone power/enabled/lit flags). Blocks in `alternatives` are accepted by
type alone (e.g. an Engine Port in a port slot of the I4, whose structure file holds an Engine Casing there).

Offsets are controller-local `(right, up, back)` (see `StructureOrientation`).

<details><summary>Public members (12)</summary>

- `offset()`
- `block()` — The block of the structure file at this position.
- `state()` — The structure file's blockstate, for a controller facing NORTH.
- `alternatives()`
- `piece()`
- `stateFor(facing)` — The exact blockstate required here when the controller faces `facing`: the structure file's state rotated with the structure (vanilla `BlockState#rotate` for horizontal facings; for UP/DOWN every direction and axis pr...
- `isIgnored(property)` *(static)*
- `accepts(candidate)`
- `matchesBlock(found)`
- `matches(found, facing)` — Whether `found` is acceptable here for a controller facing `facing` (see the class comment).
- `facingMismatch(found, facing)` — For the right block in the wrong orientation: the first direction-valued property that differs, or null if the difference is something else (or there is none).
- `toString()`

</details>

## MultiblockParts

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/multiblock/MultiblockParts.java)

Shared behavior for multiblock member blocks. Member blocks stay ordinary, individually identifiable blocks;
they only carry a `MultiblockFormation#FORMED` blockstate property and no block entity.

<details><summary>Public members (7)</summary>

- `onRemove(oldState, level, pos, newState)` *(static)* — Call from `Block#onRemove`.
- `isFormed(state)` *(static)*
- `occlusionShapeOrNull(state)` *(static)* — - **@return** null to fall back to the default occlusion shape
- `lightBlockOrDefault(state)` *(static)* — - **@return** -1 to fall back to the default light block value
- `shadeBrightnessOrNaN(state)` *(static)* — Ambient-occlusion contribution; 1.0 = does not darken neighbours (like air/glass).
- `isRandomlyTicking(state)` *(static)* — Formed parts random-tick so that a part whose controller vanished (e.g.
- `randomTick(state, level, pos)` *(static)*

</details>

## MultiblockTemplate

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/multiblock/MultiblockTemplate.java)

A multiblock's structure file (Immersive Engineering style): a vanilla structure template
(`.nbt`, as saved by a Structure Block) at `data/<namespace>/structure/multiblock/<name>.nbt`, read from
the mod jar (classpath) so the server and every client agree. It also works with `/place template
<namespace>:multiblock/<name>` for testing.

  
- It must contain the controller block exactly once, facing any horizontal direction; that facing defines the
      structure's front. Every other non-air block is a member and must be matched **exactly** (block and
      blockstate, e.g. a hatch's facing; see `MultiblockMember#matches` for the few runtime properties that
      are ignored).
  
- Air and structure voids are "don't care" positions.
  
- Block entity data and entities in the file are ignored.

Members are returned in the file's block order, with offsets in controller-local `(right, up, back)`
coordinates and states rotated as if the controller faced NORTH (the "template frame").

<details><summary>Public members (2)</summary>

- `path(template)` *(static)* — Classpath location of a template, e.g.
- `load(template, controller)` *(static)* — Reads and normalises a template; throws `IllegalStateException` with the reason if it is unusable.

</details>

## PartShapes

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/multiblock/PartShapes.java)

Hitboxes (outline + collision) of Multiblock Parts: per multiblock file
(`FormedShapeData#loadMultiblock`), authored for a structure facing NORTH like the split models and rotated
to the structure facing. Full cube without a file or entry. Vertical structures (UP/DOWN) are not rotated: give
vertical-capable multiblocks symmetric or no shapes. Cached; thread-safe (server, client, meshing threads).

<details><summary>Public members (1)</summary>

- `shape(def, offset, facing)` *(static)*

</details>

## SplitCells

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/multiblock/SplitCells.java)

Pure math of split structure models, used by the client model loader (`client/render/model/SplitCellGeometry`); kept here (common, no client classes) so it is unit-testable.

**Model space** of a whole-structure model (OBJ or JSON), in blocks: the controller block occupies
0..1 on every axis and the structure is authored with the controller facing NORTH, so a member at layout offset
`(right, up, back)` occupies the cell whose min corner is `(-right, up, back)` — "back" runs towards
+Z, the engine's right-hand side (seen from the front) is −X, up is +Y.

<details><summary>Public members (5)</summary>

- `modelCell(layoutOffset)` *(static)* — Min corner, in model space, of the cell of layout offset `(right, up, back)`.
- `cellOf(x, y, z, nx, ny, nz)` *(static)* — Cell a face belongs to: the cell containing its centre, moved a tiny bit against its outward normal.
- `cellOf(x, y, z, nx, ny, nz, minCell, maxCell)` *(static)* — `cellOf` for a model whose geometry spans the cells `minCell..maxCell` (see `minCell` / `maxCell`).
- `minCell(x, y, z)` *(static)* — Lowest cell touched by geometry whose smallest coordinates are `(x, y, z)` (blocks).
- `maxCell(x, y, z)` *(static)* — Highest cell touched by geometry whose largest coordinates are `(x, y, z)` (blocks).

</details>

## StructureCheckSchedule

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/multiblock/StructureCheckSchedule.java)

When a formed controller re-validates its structure from its own tick. Event-driven re-checks (a member changed,
start request) are separate and always happen.

  
- Once on the first tick after load/formation (`requestNow`) — establishes availability.
  
- While the structure is *unavailable* (a member chunk unloaded): every `RETRY_TICKS`, always.
      Chunk loads fire no block change, so this is the recovery path and cannot be switched off.
  
- While available: every `IEConfig#structureValidationInterval()` ticks, or never if the periodic backstop
      is disabled.

<details><summary>Public members (3)</summary>

- `RETRY_TICKS` *(static)* — int
- `requestNow()` — Re-check on the next tick.
- `tick(available)` — Call once per server tick while formed; true = validate now.

</details>

## StructureOrientation

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/multiblock/StructureOrientation.java)

Pure coordinate math for multiblock layouts (no world access, unit-testable).

Layouts use **controller-local coordinates** `(right, up, back)`:

  
- `back`  (local Z) points away from the controller's front face, i.e. into the engine;
  
- `up`    (local Y) is world up;
  
- `right` (local X) is the right-hand side of a player standing in front of the controller, looking at it.

The controller itself is at `(0, 0, 0)`. `facing` is the controller's FACING (its front).

Vertical facings (only for definitions with `MultiblockDefinition#allowsVertical()`): `back` is the
opposite of the facing, local `up` is world NORTH, and `right` completes the same right-handed frame
as for horizontal facings (`right = back × up`).

<details><summary>Public members (9)</summary>

- `toWorld(origin, facing, local)` *(static)* — Converts a controller-local offset to a world position.
- `up(facing)` *(static)* — World direction of local `up`: UP for horizontal facings, NORTH for vertical ones.
- `right(facing)` *(static)* — World direction of local `right` (= back × up).
- `toLocal(worldDelta, facing)` *(static)* — Inverse of `toWorld` for a vector: the controller-local `(right, up, back)` of a world offset.
- `transform(direction, from, to)` *(static)* — The world direction that `direction` becomes when a structure authored with its controller facing `from` is placed with the controller facing `to` (same controller-local direction).
- `rotation(from, to)` *(static)* — The rotation turning a horizontal `from` into a horizontal `to`.
- `originFor(worldPos, facing, local)` *(static)* — Inverse of `toWorld`: the controller position that would place `local` at `worldPos`.
- `candidateOrigins(worldPos, offsets, memberIndices)` *(static)* — All controller placements under which `worldPos` would be the member at one of `memberIndices`.
- `candidateOrigins(worldPos, offsets, memberIndices, vertical)` *(static)* — As above; `vertical` also tries UP and DOWN facings.

</details>

## StructureValidator

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/multiblock/StructureValidator.java)

Pure validation loop over a layout (no world access, unit-testable). The caller supplies how a single
position is checked, which keeps world/chunk handling out of this class.

Work is bounded by the number of members; it never scans beyond the layout.

<details><summary>Public members (1)</summary>

- `validate(offsets, origin, facing, check)` *(static)* — Validates every member.

</details>

## Unit tests

- `FormedShapeDataTest`
- `SplitCellsTest`
- `StructureOrientationTest`
- `StructureValidatorTest` — Exercises the validation loop with a fake "world": a map from position to a block name, plus a set of unloaded positions.

