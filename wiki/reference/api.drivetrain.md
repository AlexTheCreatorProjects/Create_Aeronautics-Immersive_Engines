# `net.alexthecreator.immersive_engines.api.drivetrain`

High-speed drivetrain API. A network is all blocks joined through matching `DrivetrainPort`s;
each rigid group of it turns at one speed (scaled by the gear ratios of the ports). Only
`RotatingMember`s have inertia and torque; shafts, gearboxes and clutches are massless.

### A passive part (shaft-like)

The block implements `DrivetrainBlock` and returns
`new DrivetrainComponent(PortLayouts.axial(axis, 0, 0), DrivetrainComponent.NO_LIMIT, null)`; it calls
`ImmersiveEnginesApi#drivetrainChanged` from `onPlace` and `onRemove`.

### A member (consumer or producer)

Additionally its block entity implements `DrivetrainMemberHost`, the component's
`memberPos` is the block entity's position, and the server tick calls
`ImmersiveEnginesApi#touchMember` every tick. Read the speed with
`RotatingMember#rpm()` of your member, or anywhere with
`ImmersiveEnginesApi#speedAt`. `AnalyzerInfoProvider` adds lines to the
Drivetrain Analyzer.

## AnalyzerInfoProvider

*interface* · [source](../../src/main/java/net/alexthecreator/immersive_engines/api/drivetrain/AnalyzerInfoProvider.java)

Optional extra lines for the Drivetrain Analyzer, implemented by block entities with their own status (e.g. the
High-Speed Converter's connected/tripped state). Called on the server, on demand only.

## DrivetrainBlock

*interface* · [source](../../src/main/java/net/alexthecreator/immersive_engines/api/drivetrain/DrivetrainBlock.java)

Implemented by blocks that take part in the high-speed network. The returned component must depend only on the
block's own state (and position), so the blockstate stays the single source of truth for topology.
Implementations must call `ImmersiveEnginesApi#drivetrainChanged` when their state changes (placed, removed,
connections changed).

## DrivetrainComponent

*record* `(List<DrivetrainPort> ports, double safeRpm, @Nullable BlockPos memberPos, List<DrivetrainNode> links)` · [source](../../src/main/java/net/alexthecreator/immersive_engines/api/drivetrain/DrivetrainComponent.java)

What the high-speed network sees at one position, returned by `DrivetrainBlock#drivetrainComponent`.

- **@param** ports     connectable faces (`PortLayouts` has the common layouts)
- **@param** safeRpm   component safe speed limit at its node (RPM), for diagnostics; `NO_LIMIT` for parts that
                 cannot overspeed
- **@param** memberPos position of the block entity (`DrivetrainMemberHost`) whose `RotatingMember` sits on
                 group 0 of this node, if any
- **@param** links     rigid 1:1 connections to other nodes that are not through a shared face (an engine's
                 controller and its output ports); must be listed on both sides

<details><summary>Public members (2)</summary>

- `NO_LIMIT` *(static)* — double: Safe limit of parts that cannot overspeed (shafts, gearboxes, clutches, converter, alternator): only engines and propellers wear out above a speed, so only they have a limit and the analyzer shows none here.
- `port(side)` — The port on `side`, or null.

</details>

## DrivetrainMemberHost

*interface* · [source](../../src/main/java/net/alexthecreator/immersive_engines/api/drivetrain/DrivetrainMemberHost.java)

A block entity that owns a `RotatingMember` (engine controller, consumer). Its server tick must call
`ImmersiveEnginesApi#touchMember` every tick in which the member may be simulated; a member that is not
touched in a tick freezes its whole group for that tick.

## DrivetrainNode

*record* `(BlockPos pos, int group)` · [source](../../src/main/java/net/alexthecreator/immersive_engines/api/drivetrain/DrivetrainNode.java)

One rigid part of a drivetrain block: blocks with several groups (a disengaged clutch) are several nodes.

- **@param** pos   the block
- **@param** group which rigid part of it (see `DrivetrainPort#group()`); 0 for blocks with one part

## DrivetrainPort

*record* `(Direction side, int group, double speedFactor)` · [source](../../src/main/java/net/alexthecreator/immersive_engines/api/drivetrain/DrivetrainPort.java)

A connectable face of a drivetrain block. Two blocks connect when each has a port on the shared face.

- **@param** side        the face
- **@param** group       which rigid part of the block this face belongs to
- **@param** speedFactor face speed / node speed (1 for straight-through parts; 0.5 for a gearbox's secondary faces)

## NetworkStatus

*enum* · [source](../../src/main/java/net/alexthecreator/immersive_engines/api/drivetrain/NetworkStatus.java)

State of a rigid drivetrain group. Ordered from best to worst; discovery keeps the worst it saw.

## PortLayouts

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/api/drivetrain/PortLayouts.java)

Port layouts of the drivetrain blocks (pure, so the connection rules are unit-testable without block bootstrap).

<details><summary>Public members (2)</summary>

- `axial(axis, negGroup, posGroup)` *(static)* — Shaft / clutch: only the two opposite faces along `axis`, 1:1.
- `allSides()` *(static)* — All six faces, one group, 1:1 (gearbox).

</details>

## RotatingMember

*interface* · [source](../../src/main/java/net/alexthecreator/immersive_engines/api/drivetrain/RotatingMember.java)

Something with inertia and torque that is rigidly coupled to a drivetrain group: an engine or a consumer.
A block entity owns it (`DrivetrainMemberHost`); its block returns the `DrivetrainComponent` with `memberPos` from the block.
Called by the drivetrain solver once per tick in this order: `beginStep()`, then for each sub-step
`driveTorqueNm`, `resistTorqueNm` and `afterSubstep`, then `endStep`.
Speeds are in the member's own frame (RPM at its port), torques in N·m, all ≥ 0.

