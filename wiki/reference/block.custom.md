# `net.alexthecreator.immersive_engines.block.custom`

## AlternatorBlock

*class* `extends HorizontalFacingBlock implements EntityBlock, DrivetrainBlock` · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/custom/AlternatorBlock.java)

Alternator (Create: Power Grid only — registered only when Power Grid is installed, see `IEBlocks.ALTERNATOR`).
A high-speed drivetrain member: the shaft connects to the **back** face (opposite `FACING`); the + / −
terminals sit on the front face. This class references no Power Grid type; the block entity
(`compat/powergrid/AlternatorBlockEntity`) does the electrical and mechanical work.

<details><summary>Public members (5)</summary>

- `CODEC` *(static)* — MapCodec<AlternatorBlock>
- `appendHoverText(stack, context, tooltip, flag)`
- `drivetrainComponent(state, pos)`
- `newBlockEntity(pos, state)`
- `getTicker(level, state, type)`

</details>

## ClutchControlMode

*enum* `implements StringRepresentable` · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/custom/ClutchControlMode.java)

How a High-Speed Clutch is switched: by hand (right-click) or by redstone (no signal = engaged, any signal = open).

<details><summary>Public members (2)</summary>

- `next()`
- `getSerializedName()`

</details>

## CreativeDynamometerBlock

*class* `extends Block implements EntityBlock, DrivetrainBlock` · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/custom/CreativeDynamometerBlock.java)

CREATIVE / TESTING block: an adjustable brake (dynamometer) for the high-speed network, so engine output and load
handling can be tested before real consumers exist. Connects on all six
faces, 1:1. Right-click: brake +20 N·m, sneak + right-click: −20 N·m; each click shows the reading.

<details><summary>Public members (4)</summary>

- `CODEC` *(static)* — MapCodec<CreativeDynamometerBlock>
- `drivetrainComponent(state, pos)`
- `newBlockEntity(pos, state)`
- `getTicker(level, state, type)`

</details>

## CreativeEnergySourceBlock

*class* `extends Block` · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/custom/CreativeEnergySourceBlock.java)

CREATIVE / TESTING block: an infinite FE source. Every tick it pushes up to `FE_PER_TICK` into each adjacent
block that exposes the NeoForge energy capability (e.g. the engine controller). Uses scheduled block ticks, so it
needs no block entity; the tick is re-scheduled each time and saved with the chunk.

<details><summary>Public members (2)</summary>

- `CODEC` *(static)* — MapCodec<CreativeEnergySourceBlock>
- `FE_PER_TICK` *(static)* — int

</details>

## EngineControllerBlock

*class* `extends HorizontalFacingBlock implements EntityBlock` · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/custom/EngineControllerBlock.java)

Engine controller: anchor and interaction point of an engine multiblock. Right-click attempts to form the structure
(or reports its status). Removing or rotating a formed controller releases the structure.

<details><summary>Public members (4)</summary>

- `CODEC` *(static)* — MapCodec<EngineControllerBlock>
- `appendHoverText(stack, context, tooltip, flag)` — Saved engine of a broken controller (`IEDataComponents#ENGINE_STATE`).
- `newBlockEntity(pos, state)`
- `getTicker(level, state, type)`

</details>

## EnginePortBlock

*class* `extends FormedMemberBlock implements EntityBlock` · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/custom/EnginePortBlock.java)

Engine Port: an optional replacement for an Engine Casing in a port slot of an engine, and the input/output of a
gearbox (see
`IEMultiblocks#portSlots`).
Right-click opens the mode screen (one button per `EnginePortMode`), sneak + right-click (empty hand) steps to the
next sub-mode of its group — only
while it is assembled into an engine (on a gearbox the mode is irrelevant: it always connects). Its
function only works while the engine is formed; the drivetrain and redstone-control connection is the port's outer
face (away from the engine).

Redstone: the controller polls control ports each tick (no neighbour-update handling here, so no update loops) and
writes the output level of output ports into `POWER` only when it changes, at most every 4 ticks
(`EngineControllerBlockEntity`). Output ports emit a weak signal on all sides while formed.

<details><summary>Public members (20)</summary>

- `CODEC` *(static)* — MapCodec<EnginePortBlock>
- `MODE` *(static)* — EnumProperty<EnginePortMode>
- `POWER` *(static)* — IntegerProperty: Redstone output level of an output-mode port (written by the controller; 0 for other modes).
- `GEARBOX` *(static)* — BooleanProperty: Formed as a gearbox input or output.
- `PIECE_ENGINE` *(static)* — int: Structure piece numbers of the port kinds (`EnginePortKind` ordinals), used in the multiblock definitions.
- `PIECE_GEARBOX_INPUT` *(static)* — int
- `PIECE_GEARBOX_OUTPUT` *(static)* — int
- `PIECE_RADIATOR` *(static)* — int
- `MSG_NOT_ASSEMBLED` *(static)* — String
- `newBlockEntity(pos, state)` — Data-less block entity so Create pipes connect (see `EnginePortBlockEntity`).
- `getTicker(level, state, type)` — Ticks only with Create: Power Grid installed (its electric/thermal behaviours); otherwise the port never ticks.
- `kind(level, pos, state)` *(static)* — What this port is formed into, or null when it is not formed (kind from its block entity, see `EnginePortKind`).
- `isRadiatorPiece(level, pos, state)` *(static)*
- `isGearboxPiece(level, pos, state)` *(static)*
- `MSG_MODE` *(static)* — String
- `MODE_KEY` *(static)* — String
- `owner(level, pos, state)` *(static)* — The formed engine this port belongs to, or null.
- `outerFace(level, pos, state)` *(static)* — World direction of a formed engine port's outer (connection) face, or null if it has no formed engine.
- `gearboxOwner(level, pos, state)` *(static)* — The formed gearbox this port is the input or output of, or null.
- `applyMode(level, pos, player, mode)` *(static)* — Sets a port's mode (server; right-click screen and sneak shortcut): only for a port of an assembled engine and a mode whose group is offered.

</details>

## EnginePortKind

*enum* `implements StringRepresentable` · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/custom/EnginePortKind.java)

What a formed Engine Port is part of, which picks its formed look, hitbox and behaviour. Stored in the port's block
entity (before, the blockstate property `piece`), written on formation from the structure's
`MultiblockMember#piece` (the ordinal).

<details><summary>Public members (4)</summary>

- `fromPiece(piece)` *(static)* — The kind for a structure member's piece number (its ordinal); out of range = `ENGINE`.
- `byName(name)` *(static)* — Parses a saved name; unknown = `ENGINE`.
- `isGearbox()`
- `getSerializedName()`

</details>

## EnginePortMode

*enum* `implements StringRepresentable` · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/custom/EnginePortMode.java)

What an Engine Port does (blockstate `mode`). Ports only act while their engine is formed.
Modes are grouped: right-click cycles the `Group` (power → fuel → energy → redstone control → redstone output
→ external cooling),
sneak + right-click cycles the sub-mode inside the cooling and the two redstone groups. The serialized names are blockstate values;
never rename them (saved worlds).

<details><summary>Public members (5)</summary>

- `group()`
- `isRedstoneOutput()`
- `getSerializedName()`
- `next()` — First mode of the next group (right-click).
- `nextInGroup()` — Next mode within the same group (sneak + right-click); itself for groups without sub-modes.

</details>

## FacingBlock

*class* `extends DirectionalBlock` · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/custom/FacingBlock.java)

A block with a front face pointing in any of the six directions. Placed with its back against the clicked block
(front = clicked face), like a propeller put onto a shaft end; sneaking places it the other way round.

<details><summary>Public members (2)</summary>

- `CODEC` *(static)* — MapCodec<FacingBlock>
- `getStateForPlacement(context)`

</details>

## FormedMemberBlock

*class* `extends Block` · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/custom/FormedMemberBlock.java)

A multiblock member that stays **itself** when its structure forms (was the base of every member
before): it only gets a FORMED state (none or the structure facing). Used for members with their own function that a
generic `MultiblockPartBlock` cannot carry — the Engine Port (modes, Create pipes, Power Grid wires). Every
other member is replaced by a `MultiblockPartBlock` while formed.

<details><summary>Public members (1)</summary>

- `CODEC` *(static)* — MapCodec<FormedMemberBlock>

</details>

## FuelTankBlock

*class* `extends Block implements EntityBlock` · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/custom/FuelTankBlock.java)

Engine Fuel Tank: a multiblock member that also stores fuel (see `FuelTankBlockEntity`). While its engine is
formed it is a Multiblock Part and its fuel lives in the engine controller; disassembly gives it back.

<details><summary>Public members (2)</summary>

- `CODEC` *(static)* — MapCodec<FuelTankBlock>
- `newBlockEntity(pos, state)`

</details>

## GearboxControllerBlock

*class* `extends HorizontalFacingBlock implements EntityBlock` · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/custom/GearboxControllerBlock.java)

Controller of a gearbox multiblock (mechanical or advanced). Placed in the middle of a long side face; its front
points out of the gearbox, the box extends behind it. Right-click: form (unformed) or open the target-RPM GUI.
Removing or rotating a formed controller releases the structure. Same formed-appearance rules as the engine
controller.

<details><summary>Public members (5)</summary>

- `MECHANICAL_CODEC` *(static)* — MapCodec<GearboxControllerBlock>
- `ADVANCED_CODEC` *(static)* — MapCodec<GearboxControllerBlock>
- `kind()`
- `newBlockEntity(pos, state)`
- `getTicker(level, state, type)`

</details>

## HighSpeedAutomaticClutchBlock

*class* `extends HighSpeedAxisBlock implements EntityBlock` · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/custom/HighSpeedAutomaticClutchBlock.java)

High-Speed Automatic Clutch: like the manual clutch (ENGAGED = one rigid part, otherwise two), but its block entity
disengages it above a configurable IE-RPM threshold and re-engages with hysteresis (see
`AutomaticClutchLogic`).
Right-click opens a small GUI where both speeds can be typed in.

<details><summary>Public members (5)</summary>

- `CODEC` *(static)* — MapCodec<HighSpeedAutomaticClutchBlock>
- `codec()`
- `drivetrainComponent(state, pos)`
- `newBlockEntity(pos, state)`
- `getTicker(level, state, type)`

</details>

## HighSpeedAxisBlock

*class* `extends RotatedPillarBlock implements DrivetrainBlock` · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/custom/HighSpeedAxisBlock.java)

Base of axis-oriented high-speed drivetrain blocks (shaft, clutches). Keeps the network cache in sync with the
block: every placement, removal and state change invalidates the networks at and around it.
Diagnostics are read with the Drivetrain Analyzer item.

## HighSpeedClutchBlock

*class* `extends HighSpeedAxisBlock` · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/custom/HighSpeedClutchBlock.java)

High-Speed Clutch: connects its two end faces along AXIS. ENGAGED (default) = one rigid part (1:1);
disengaged = two independent parts.

Control `MODE`: MANUAL (default) = right-click toggles. REDSTONE = no signal engaged, any signal
(power > 0) disengaged; right-click only reports that redstone is in control. Sneak + right-click with an empty
hand switches the mode (switching to REDSTONE applies the current signal at once).

Switching is safe at any speed: the state change invalidates the network; on engaging, both sides lock at the
angular-momentum-conserving common speed (see the network package), on disengaging each side keeps its speed.
There is no slip phase and no wear yet.

<details><summary>Public members (10)</summary>

- `CODEC` *(static)* — MapCodec<HighSpeedClutchBlock>
- `ENGAGED` *(static)* — BooleanProperty
- `MODE` *(static)* — EnumProperty<ClutchControlMode>
- `MSG_ENGAGED` *(static)* — String
- `MSG_DISENGAGED` *(static)* — String
- `MSG_MODE_MANUAL` *(static)* — String
- `MSG_MODE_REDSTONE` *(static)* — String
- `MSG_REDSTONE_CONTROLLED` *(static)* — String
- `codec()`
- `drivetrainComponent(state, pos)`

</details>

## HighSpeedGearboxBlock

*class* `extends Block implements DrivetrainBlock` · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/custom/HighSpeedGearboxBlock.java)

High-Speed Gearbox: like Create's gearbox, a pure power router. Connects on all six faces, one rigid part, 1:1 on
every face (no speed change; rotation direction is not modelled in this mod). No speed limit.

<details><summary>Public members (2)</summary>

- `CODEC` *(static)* — MapCodec<HighSpeedGearboxBlock>
- `drivetrainComponent(state, pos)`

</details>

## HighSpeedShaftBlock

*class* `extends HighSpeedAxisBlock` · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/custom/HighSpeedShaftBlock.java)

High-Speed Shaft: a thin straight box along its AXIS. Connects only through its two end faces (opposite faces along
the axis), 1:1, massless and lossless. No speed limit (it cannot overspeed). No rotation animation by design.

<details><summary>Public members (3)</summary>

- `CODEC` *(static)* — MapCodec<HighSpeedShaftBlock>
- `codec()`
- `drivetrainComponent(state, pos)`

</details>

## HorizontalFacingBlock

*class* `extends HorizontalDirectionalBlock` · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/custom/HorizontalFacingBlock.java)

A block with a horizontal front face that is placed facing the player. No behavior beyond orientation.

<details><summary>Public members (2)</summary>

- `CODEC` *(static)* — MapCodec<HorizontalFacingBlock>
- `getStateForPlacement(context)`

</details>

## LargePropellerMountBlock

*class* `extends FacingBlock` · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/custom/LargePropellerMountBlock.java)

Large Propeller Mount: what a High-Speed Large Propeller leaves behind when its blades break, and the hub carrier in
the centre of a Gigantic Propeller's front face (a Multiblock Part while that housing is formed).

<details><summary>Public members (1)</summary>

- `CODEC` *(static)* — MapCodec<LargePropellerMountBlock>

</details>

## MaintenanceHatchBlock

*class* `extends HorizontalFacingBlock` · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/custom/MaintenanceHatchBlock.java)

Engine Maintenance Hatch: the service access point of an assembled engine. While the engine is formed the hatch is a
Multiblock Part and its clicks reach `EngineControllerBlockEntity#useOnPart`:

  
- Empty hand: the maintenance screen: every part, the oil and the exhaust deposits.
  
- Engine Oil / Engine Repair Kit: the service action (`EngineControllerBlockEntity#service`).

A loose hatch (this block) only says "Assemble the engine first".

<details><summary>Public members (2)</summary>

- `CODEC` *(static)* — MapCodec<MaintenanceHatchBlock>
- `MSG_NOT_ASSEMBLED` *(static)* — String

</details>

## MultiblockPartBlock

*class* `extends Block implements EntityBlock` · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/custom/MultiblockPartBlock.java)

Multiblock Part (Immersive Engineering style): what every member of a formed multiblock becomes,
except the controller and blocks that keep their own function (`FormedMemberBlock`, the Engine Port).
One block for all multiblocks; its `MultiblockPartBlockEntity` stores the multiblock and the offset from the
controller, the blockstate only the structure facing. Everything else comes from there:

  
- look: its cell of the multiblock's split model, or its original block's model (client, model data);
  
- hitbox: `PartShapes` (hand-written per multiblock);
  
- mining speed, harvest tool, drops and pick-block: those of the original block;
  
- clicks and fluid capability: the controller (`MultiblockController`);
  
- breaking or replacing it (not moving it) disassembles the whole structure: every other part turns back into
      the block of the structure file, this one drops its original block.

Parts never occlude, never block light and do not darken neighbours' ambient occlusion (their shapes vary per
position, and vanilla caches those per blockstate). Pistons cannot move them.

<details><summary>Public members (6)</summary>

- `CODEC` *(static)* — MapCodec<MultiblockPartBlock>
- `FACING` *(static)* — DirectionProperty: The structure facing (= controller facing; UP/DOWN only for vertical-capable multiblocks).
- `ANDESITE` *(static)* — BooleanProperty: the part replaced a Create Andesite Casing (gearbox walls).
- `newBlockEntity(pos, state)`
- `canHarvestBlock(state, level, pos, player)`
- `getCloneItemStack(state, target, level, pos, player)`

</details>

## RadiatorControllerBlock

*class* `extends HorizontalFacingBlock implements EntityBlock` · [source](../../src/main/java/net/alexthecreator/immersive_engines/block/custom/RadiatorControllerBlock.java)

Radiator Controller: the controller of the 3×3×3 `IEMultiblocks#RADIATOR`. Right-click forms the
structure; once formed, right-click reports the coolant levels. While formed it shows its cell of the split radiator
model, like the I4 controller.

<details><summary>Public members (3)</summary>

- `CODEC` *(static)* — MapCodec<RadiatorControllerBlock>
- `newBlockEntity(pos, state)`
- `getTicker(level, state, type)`

</details>

