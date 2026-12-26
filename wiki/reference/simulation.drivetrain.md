# `net.alexthecreator.immersive_engines.simulation.drivetrain`

Addon-owned high-speed (IE-RPM) drivetrain network, separate from Create's kinetic network.

### Units

  
- **IE-RPM**: revolutions per minute of the component's own shaft (1 IE-RPM = 1 rev/min, ω = RPM·2π/60).
      The engine crankshaft speed in RPM is its output speed in IE-RPM. Speeds are magnitudes: rotation
      direction is not modelled (gearboxes do not reverse anything).
  
- **Torque** N·m, **power** W (P = τ·ω), **inertia** kg·m² — the same units as the engine.

### Model

All components joined through connected ports form one **rigid group** (`HighSpeedNetwork`): every node
turns at a fixed multiple `k` of one reference speed (k comes from the gear ratios along the path).
Shafts, gearboxes and clutches are massless and lossless; only `RotatingMember`s (engines, consumers) have
inertia and torque. Each tick `DrivetrainSolver` integrates the group:

```
J_eq = Σ J_i·k_i²            D = Σ k_i·τ_drive,i(k_i·n)      R = Σ k_i·τ_resist,i(k_i·n)
  J_eq · dω_ref/dt = D − R      (ω_ref ≥ 0; at rest it only starts when D > R)
```

Several engines on one group simply add their torques (rigid coupling, no averaging); a stopped engine on the
group is dragged along and acts as a load. When groups join (clutch engaged, block placed) their common speed is
the angular-momentum-conserving one, ω_ref = Σ k_i·J_i·ω_i / J_eq, which is also how a running engine can
mechanically turn over (bump-start) another engine.

### Topology

The topology is derived from blocks (their states are the source of truth) by a bounded breadth-first search
(`NetworkTopology`) and cached per level (`HighSpeedNetworkManager`); nothing about topology is saved.

## AnalyzerInfoProvider

*interface* · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/drivetrain/AnalyzerInfoProvider.java)

Optional extra lines for the Drivetrain Analyzer, implemented by block entities with their own status (e.g. the
High-Speed Converter's connected/tripped state). Called on the server, on demand only.

## AutomaticClutchLogic

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/drivetrain/AutomaticClutchLogic.java)

Trip/reconnect rule and settings limits of the High-Speed Automatic Clutch (pure, unit-tested).

  
- **Trip**: while engaged, it disengages as soon as the speed through it exceeds the disengage speed.
  
- **Reconnect**: while disengaged, it re-engages only when both sides are below the re-engage speed
      *and* it has been disengaged for at least `MIN_DISENGAGED_TICKS`. The re-engage speed is always at
      least `MIN_GAP_RPM` below the disengage speed; that gap plus the minimum off-time prevent chatter.

Both speeds are set by the player in the clutch GUI and validated by `clampThreshold` / `clampReconnect`.

<details><summary>Public members (9)</summary>

- `MIN_DISENGAGED_TICKS` *(static)* — int
- `MIN_THRESHOLD_RPM` *(static)* — int
- `MAX_THRESHOLD_RPM` *(static)* — int
- `MIN_GAP_RPM` *(static)* — int
- `DEFAULT_THRESHOLD_RPM` *(static)* — int
- `DEFAULT_RECONNECT_RPM` *(static)* — int
- `clampThreshold(rpm)` *(static)*
- `clampReconnect(rpm, thresholdRpm)` *(static)* — Re-engage speed: 0 ..
- `nextEngaged(engaged, speedNegSide, speedPosSide, ticksInState, thresholdRpm, reconnectBelowRpm)` *(static)* — - **@param** engaged current state - **@param** speedNegSide last speed of the part at the axis' negative end (the whole clutch while engaged) - **@param** speedPosSide last speed of the part at the positive end (igno...

</details>

## DisplayedSpeed

*interface* · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/drivetrain/DisplayedSpeed.java)

A drivetrain block entity whose client-side animation follows a synced speed (engine crank, propeller rotors).

Normally the server's network solver decides the speed and syncs it. `setDisplayedRpm` overrides only the
**client copy** used for animation, with no torque, load or power behind it, so any speed can be shown ("infinite
torque"). Used by Ponder scenes (`compat/ponder/IEPonderInstructions#setDrivetrainSpeed`), whose levels are
client-side and run no simulation. In a real world the next server sync overwrites it.

## DrivetrainBlock

*interface* · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/drivetrain/DrivetrainBlock.java)

Implemented by blocks that take part in the high-speed network. The returned component must depend only on the
block's own state (and position), so the blockstate stays the single source of truth for topology.
Implementations must call `HighSpeedNetworkManager#invalidate` when their state changes.

## DrivetrainMemberHost

*interface* · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/drivetrain/DrivetrainMemberHost.java)

A block entity that owns a `RotatingMember` (engine controller, consumer). Its server tick must call
`HighSpeedNetworkManager#touch` every tick in which the member may be simulated; a member that is not
touched in a tick freezes its whole group for that tick.

## DrivetrainSolver

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/drivetrain/DrivetrainSolver.java)

Integrates one rigid drivetrain group for one tick (see the package documentation for the equations).
Pure Java, explicit Euler with `SUBSTEPS` sub-steps like the standalone engine.

<details><summary>Public members (3)</summary>

- `SUBSTEPS` *(static)* — int
- `commonOmega(entries)` *(static)* — Momentum-conserving common reference speed of members that are about to be locked together, rad/s.
- `step(entries, locked)` *(static)* — Advances the group one tick.

</details>

## HighSpeedNetwork

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/drivetrain/HighSpeedNetwork.java)

One cached rigid drivetrain group: its discovered topology plus the last simulated reference speed.
Created and dropped by `HighSpeedNetworkManager`; never saved (rebuilt from blocks on demand).

<details><summary>Public members (8)</summary>

- `status()`
- `speedFactors()`
- `members()`
- `nodeCount()`
- `wasFrozen()` — Whether the last step attempt was frozen (it is then rediscovered sooner).
- `speedAt(node)` — Last simulated speed at a node, IE-RPM (0 if the node is not part of this network).
- `safeRpmAt(node)` — Safe speed limit at a node, IE-RPM (infinite if unknown).
- `overspeedNodeCount()` — Number of nodes currently above their safe speed limit (diagnostics only).

</details>

## HighSpeedNetworkManager

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/drivetrain/HighSpeedNetworkManager.java)

Per-level cache and tick driver of high-speed networks. Server thread only; nothing is persisted.

### Lifecycle

  
- Members (engine controllers, consumers) call `touch` from their block-entity tick.
  
- After all block entities ticked (`LevelTickEvent.Post`), `tick` looks up each touched member's
      cached network, (re)discovers it if missing or due, and steps every network once with
      `DrivetrainSolver`.

### Invalidation

  
- Drivetrain blocks call `invalidate` on placement, removal and every state change (clutch toggles);
      engines call it when their structure forms or breaks. Networks touching that position or a neighbour are
      dropped and rediscovered on the next tick that needs them.
  
- Chunk unload drops every network with a node in that chunk (`onChunkUnload`).
  
- Backstop for changes that bypass block callbacks (configurable, `IEConfig`): OK networks are rediscovered every
      `REVALIDATE_INTERVAL_TICKS`, frozen/jammed ones every `RETRY_INTERVAL_TICKS`.

There is never a world scan: discovery is a bounded walk from a member over connected ports only.

<details><summary>Public members (12)</summary>

- `REVALIDATE_INTERVAL_TICKS` *(static)* — int
- `RETRY_INTERVAL_TICKS` *(static)* — int
- `get(level)` *(static)*
- `touch(memberPos, portNode)` — A member may be simulated this tick.
- `invalidate(pos)` — A drivetrain-relevant block at `pos` changed: drop networks at it and its neighbours.
- `onBlockChanged(level, pos)` *(static)* — Call from a drivetrain block's onPlace/onRemove when its state actually changed (server side only acts).
- `componentAt(pos)` — The drivetrain component at a loaded position (for the analyzer), or null.
- `networksAt(pos)` — Networks currently containing a node at `pos` (one per rigid group; a disengaged clutch has two).
- `networkFor(node)` — The network containing `node`, (re)discovering and caching it on demand if needed — also networks without any member (plain shafts), which are cached but never stepped.
- `speedAt(node)` — Current speed of a node, RPM (0 if it is not part of any drivetrain or not driven).
- `effectiveInertiaAt(memberPos, ownInertia)` — Inertia of the whole network of a member as seen at that member's shaft (Σ k²·J / k_self²), kg·m².
- `powerDemandAt(memberPos)` — Highest `RotatingMember#powerDemand` of the members on the network of `memberPos` (`NaN` when no member drives, or the member has no cached network).

</details>

## LevelTopologyView

*class* `implements NetworkTopology.View` · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/drivetrain/LevelTopologyView.java)

Reads drivetrain components from a level. Never loads chunks: unloaded positions are reported as such.

Besides `DrivetrainBlock`s it models formed engines: the controller is a hub node (the engine member, no
faces) rigidly linked to every Engine Port of its structure that is in `EnginePortMode#POWER_OUTPUT` mode;
each such port connects through its outer face. All output ports of one engine are therefore the same crankshaft.

<details><summary>Public members (2)</summary>

- `isLoaded(pos)`
- `componentAt(pos)`

</details>

## NetworkDiagnostics

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/drivetrain/NetworkDiagnostics.java)

Drivetrain readout for the Drivetrain Analyzer (on demand only: nothing here runs per tick or logs). For parts not
attached to any engine/consumer it does one bounded, uncached discovery.

<details><summary>Public members (12)</summary>

- `KEY` *(static)* — String
- `SIDE` *(static)* — String
- `SPEED` *(static)* — String
- `SPEED_NO_LIMIT` *(static)* — String: Speed without a safe limit: parts that cannot overspeed (see `NetworkTopology#NO_LIMIT`).
- `NETWORK` *(static)* — String
- `STATUS_LINE` *(static)* — String
- `OVERSPEED` *(static)* — String
- `PORT_MODE` *(static)* — String
- `PORT_INACTIVE` *(static)* — String
- `NONE` *(static)* — String
- `STATUS` *(static)* — String
- `send(level, pos, player)` *(static)* — Sends the readout for the block at `pos` to the player's chat.

</details>

## NetworkEvents

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/drivetrain/NetworkEvents.java)

Game-bus hooks of the high-speed network (server levels only).

<details><summary>Public members (3)</summary>

- `onLevelTick(event)` *(static)* — After all block entities of the level ticked: simulate the drivetrains they touched.
- `onChunkUnload(event)` *(static)*
- `onLevelUnload(event)` *(static)*

</details>

## NetworkTopology

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/drivetrain/NetworkTopology.java)

Connection discovery: a bounded breadth-first search from one node over connected ports. Pure (reads the world
only through a `View`), deterministic (fixed `Direction#values()` order) and unit-tested.

### Connection rule

Two blocks connect when each has a port on the shared face (A's port on side d, B's port on side d.opposite).
Port speeds must match: f_A·s_A = f_B·s_B, so a node's speed factor is k_B = k_A·f_A / f_B. Reaching a node again
with a different k (a loop through inconsistent gear ratios) makes the network `HighSpeedNetwork.Status#JAMMED`.

<details><summary>Public members (3)</summary>

- `MAX_NODES` *(static)* — int: Upper bound on nodes per network; larger networks are not simulated (TOO_LARGE).
- `NO_LIMIT` *(static)* — double: Safe limit of parts that cannot overspeed (shafts, gearboxes, clutches, converter, alternator, dynamometer): only engines and propellers wear out above a speed, so only they have a limit and the analyzer shows none here.
- `discover(view, start)` *(static)* — Discovers the network containing `start`.

</details>

## PortLayouts

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/drivetrain/PortLayouts.java)

Port layouts of the drivetrain blocks (pure, so the connection rules are unit-testable without block bootstrap).

<details><summary>Public members (2)</summary>

- `axial(axis, negGroup, posGroup)` *(static)* — Shaft / clutch: only the two opposite faces along `axis`, 1:1.
- `allSides()` *(static)* — All six faces, one group, 1:1 (gearbox, testing dynamometer).

</details>

## RotatingMember

*interface* · [source](../../src/main/java/net/alexthecreator/immersive_engines/simulation/drivetrain/RotatingMember.java)

Something with inertia and torque that is rigidly coupled to a drivetrain group: an engine or a consumer.
Called by `DrivetrainSolver` once per tick in this order: `beginStep()`, then for each sub-step
`driveTorqueNm`, `resistTorqueNm` and `afterSubstep`, then `endStep`.
Speeds are in the member's own frame (IE-RPM at its port), torques in N·m, all ≥ 0.

## Unit tests

- `AutomaticClutchLogicTest`
- `DrivetrainSolverTest`
- `GearboxPropellerDrivetrainTest` — Two I4 engines at full throttle → gearbox (built-in clutch) → large propeller, stepped like `GearboxControllerBlockEntity`: clutch update, then the input network, then the output network.
- `NetworkTopologyTest`
- `PropellerDrivetrainTest` — The I4 driving the large propeller through the real solver: settling speed, thrust, overspeed with two engines.

