# Multiblocks

Reference page: [multiblock](reference/multiblock.md). Model side: [Client → Split models](client.md#split-models).

## The multiblocks

| Id (structure file) | Controller | Notes |
|---|---|---|
| `simple_4_stroke_i4_gasoline_engine`, `simple_4_stroke_i4_diesel_engine` | I4 controllers | Side ports in the skirts (`I4_PORT_SLOTS`) |
| `gigantic_marine_diesel` | marine controller | Ports around the bottom layer, fuel tanks, scaffolding walkway, staircase (copycat steps on industrial iron) |
| `electric_engine` | electric controller | 3×3×3; ports in the centres of the end faces; hatch on the back |
| `turbofan` | turbofan controller | 3 long × 2 × 2; ports on the back face; hatch above the controller |
| `radiator` | Radiator Controller | 3×3×3 external cooling; fixed in/out ports |
| `mechanical_gearbox`, `advanced_gearbox` | Gearbox Controller | Andesite Casing boxes with gearbox ports at the ends |
| `gigantic_propeller` | Gigantic Propeller Controller | 3×3×3 housing (any of six facings) |

All of them are declared in `IEMultiblocks`.

## Definition = structure file + code roles

A `MultiblockDefinition` has:

- **members** read from its structure file `data/immersive_engines/structure/multiblock/<id>.nbt`
  (`MultiblockTemplate`). The file is an ordinary vanilla structure (save it with a Structure Block). Its blocks
  are matched **exactly**, block and state. The controller in the file defines the origin and facing: offsets are
  controller-local *(right, up, back)*. Air and structure voids are "don't care" positions; block entity data in the file is ignored. `/place template immersive_engines:multiblock/<id>` places one for testing.
- **roles only code knows**, added with the builder:
  - `alternative(offset, block)`: another block allowed there (Engine Ports at port slots);
  - `piece(offset, n)`: a number the formed block gets (Engine Ports: their `EnginePortKind` ordinal);
  - formed replacements.

`MultiblockMember` matches one position. It has special rules for blocks whose state depends on their surroundings,
e.g. scaffolding distance.

`StructureOrientation` converts between local offsets and world positions for the four horizontal facings (and
vertical ones where allowed). `StructureValidator` is the pure check loop.

## Forming and disassembly (`MultiblockFormation`)

1. The player right-clicks the controller. `tryForm` checks every member, rotated to the controller's facing (the structure's front; only the Gigantic Propeller may also face up or down).
2. On a mismatch the player gets a message and the wrong (red) or missing (green) blocks are highlighted
   (`FormFeedback` → `MultiblockProblemsPayload` → `client.MultiblockProblemHighlights`).
3. On success every member except the controller and `FormedMemberBlock`s (Engine Ports) becomes a
   **Multiblock Part** (`MultiblockPartBlock` + `MultiblockPartBlockEntity`: multiblock id + offset; blockstate:
   facing). Engine Ports get `FORMED` and their kind; the controller gets `FORMED`.
4. The controller absorbs what members held (fuel in tanks, …) through `MultiblockController.absorbMember`.
5. Breaking any part disassembles: every part turns back into the exact block from the structure file, and the
   controller gives the contents back (`restoreMember`).

Chunk safety: unloaded positions are never read or written. An unloaded member makes a check `UNKNOWN`, which
never unforms the structure; parts left over in unloaded chunks fix themselves later (`healOrphanedPart`).

**Structure checks** (`StructureCheckSchedule`): event-driven (a member changed) plus a periodic backstop
(`structureValidationIntervalTicks` in the config).

**Known limitation:** a block entity's extra data that is not absorbed (e.g. a copycat step's material) is not
restored on disassembly.

## Port slots

`PortSlot(offset, outward)` (api.multiblock) lists where an Engine Port may replace a casing and which way it faces.
`withPortSlots` (full-block ports in solid walls) and `i4` (skirt ports) add the alternatives and pieces. The engine
type gets the same list (`EngineType.Builder.structure`), so the controller knows its ports.

## Hitboxes

Hand-written boxes, never derived from models (pixels 0–16, authored for a structure facing **north**, rotated to
the real facing):

| File | For |
|---|---|
| `data/immersive_engines/formed_shapes/<block>.json` | A formed block that keeps its block (controllers, Engine Ports: `default` + `pieces` by kind) |
| `data/immersive_engines/formed_shapes/multiblock/<multiblock>.json` | Multiblock Parts: `blocks` (by the structure file's block id) and `positions` (`"right,up,back"`, wins over `blocks`) |

A part or block without an entry is a full cube. The files are read from the mod jar (not a data pack), so server
and client always agree (`FormedShapeData`, `FormedShapes`, `PartShapes`).

## Heat

Controllers that implement `HeatEmitter` give off heat to Cold Sweat (`compat.coldsweat.MultiblockHeatBlockTemp`)
over their structure's shape.
