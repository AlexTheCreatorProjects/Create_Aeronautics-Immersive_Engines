# `net.alexthecreator.immersive_engines.compat.sable`

## AirSpeedSampler

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/compat/sable/AirSpeedSampler.java)

Air speed of a block on a Sable sub-level, for air-side cooling. Off a sub-level it is 0 (wind alone
does not count). Sampled at most once per `INTERVAL_TICKS` ticks per block entity, because the lookup walks
the sub-level container.

Verified against sable-common 2.0.6: `ActiveSableCompanion.getContaining(Level, BlockPos)` and
`getVelocityRelativeToAir(Level, Vec3)` (sub-level velocity at the point minus registered wind, m/s).

<details><summary>Public members (3)</summary>

- `INTERVAL_TICKS` *(static)* — int
- `sample(level, pos)` — Air speed in m/s, refreshed every `INTERVAL_TICKS` ticks.
- `last()` — Last sampled value (m/s), without sampling.

</details>

## GiganticPropellerBlockEntity

*class* `extends BlockEntity implements MultiblockController, MenuProvider, DrivetrainMemberHost, AnalyzerInfoProvider, BlockEntityPropeller, BlockEntitySubLevelPrope...` · [source](../../src/main/java/net/alexthecreator/immersive_engines/compat/sable/GiganticPropellerBlockEntity.java)

Gigantic Propeller controller: a load on the IE-RPM network (`PropellerRotor`) whose type is the mounted
rotor (`GiganticRotor`, numbers in `PropellerSpec#giganticRotor`), and a Sable propeller actor exactly
like `HighSpeedLargePropellerBlockEntity` (same sign convention, server-side force only, at this block's
centre on the rotor axis).

  
- **Rotor slot** (GUI): one `GiganticRotorItem`. It can only be changed while the input shaft is
      stopped. Blade fatigue is stored as the item's damage, so it stays with the rotor; at the fatigue limit the
      rotor shatters (the item is destroyed, the housing stays).
  
- **Thrust** only when formed and a rotor is mounted; otherwise the input turns a bare hub
      (`PropellerSpec#HUB_ONLY`: friction only).
  
- **Thrust direction**: a GUI button (the controller's sides are covered by the housing).

<details><summary>Public members (35)</summary>

- `VISUAL_SPEED_FACTOR` *(static)* — float: Displayed blade speed / real blade speed: real gigantic rotor speeds strobe at normal frame rates.
- `isFormed()`
- `facing()`
- `rotor()`
- `inventory()`
- `mountedRotor()`
- `isRotorLocked()` — Rotor slot changes are refused while the input turns (server authority; the GUI also locks the slot).
- `thrustDirection()`
- `setThrustDirection(direction)`
- `toggleThrustDirection()`
- `insertRotor(stack)` — Server: puts a rotor into the slot (tests, GUI goes through the slot).
- `serverTick()`
- `clientTick()`
- `onUse(player)`
- `onMemberChanged(memberPos)`
- `onUnformed()` — The housing is gone: the rotor no longer counts (bare hub), the input keeps turning freely.
- `drivetrainMember()`
- `afterDrivetrainStep()`
- `getPropeller()`
- `getBlockDirection()`
- `getThrust()` — Signed for Sable: positive pushes towards −FACING (back), negative pulls towards the front.
- `getAirflow()`
- `isActive()`
- `isOnShip()`
- `effectiveThrustPn()` — Thrust as applied (Sable-scaled on a ship), pN, ≥ 0.
- `addAnalyzerLines(lines)`
- `getDisplayName()`
- `createMenu(containerId, playerInventory, player)`
- `setDisplayedRpm(rpm)` — Ponder: show this input-shaft speed without a simulation behind it (see `DisplayedSpeed`).
- `rotorKind()`
- `rotorFacing()`
- `rotorAngle(partialTick)`
- `getUpdateTag(registries)`
- `getUpdatePacket()`
- `clearContent()` — Sable assembly saves this block entity, then clears the old copy before removing it: no duplicated rotor.

</details>

## GiganticPropellerControllerBlock

*class* `extends FacingBlock implements EntityBlock, DrivetrainBlock` · [source](../../src/main/java/net/alexthecreator/immersive_engines/compat/sable/GiganticPropellerControllerBlock.java)

Gigantic Propeller Controller. FACING (any of six directions) is the rotor side; the high-speed input is the back
face. Placed like the large propeller (back against the clicked block). It sits in the centre of the back face of
the 3×3×3 housing (`IEMultiblocks#GIGANTIC_PROPELLER`). Right-click: form (unformed) or open the rotor GUI.
The drive port works formed or not; thrust needs the formed housing and a mounted rotor.

<details><summary>Public members (5)</summary>

- `CODEC` *(static)* — MapCodec<GiganticPropellerControllerBlock>
- `getStateForPlacement(context)` — Inverted compared with other facing blocks (user request): the front points INTO the clicked block, so placing the controller against the back of the casing cube faces it into the cube; sneak-place to face away instead.
- `newBlockEntity(pos, state)`
- `getTicker(level, state, type)`
- `drivetrainComponent(state, pos)`

</details>

## HighSpeedLargePropellerBlock

*class* `extends FacingBlock implements IBE<HighSpeedLargePropellerBlockEntity>, DrivetrainBlock` · [source](../../src/main/java/net/alexthecreator/immersive_engines/compat/sable/HighSpeedLargePropellerBlock.java)

High-Speed Large Propeller. FACING is the front (blade side); the high-speed port is the back face. Placed with its
back against the clicked block (e.g. a shaft end). The thrust direction (towards the front or the back) is chosen
with Create's value box on the four sides. Thrust reaches a ship only when the block is on a Sable sub-level.

<details><summary>Public members (4)</summary>

- `CODEC` *(static)* — MapCodec<HighSpeedLargePropellerBlock>
- `getBlockEntityClass()`
- `getBlockEntityType()`
- `drivetrainComponent(state, pos)`

</details>

## HighSpeedLargePropellerBlockEntity

*class* `extends SmartBlockEntity implements DrivetrainMemberHost, AnalyzerInfoProvider, BlockEntityPropeller, BlockEntitySubLevelPropellerActor, PropellerRotorHost, ...` · [source](../../src/main/java/net/alexthecreator/immersive_engines/compat/sable/HighSpeedLargePropellerBlockEntity.java)

High-Speed Large Propeller: a load on the IE-RPM network (`PropellerRotor`, model in `PropellerMath`)
and a Sable propeller actor.

### Sable integration (verified against sable-common 2.0.6 sources)

Implements `BlockEntityPropeller` + `BlockEntitySubLevelPropellerActor`. When this block is inside a
sub-level's plot, Sable's `LevelPlot#onBlockChange` registers the block entity as an actor and calls
`sable$physicsTick(ServerSubLevel, RigidBodyHandle, timeStep)` on the server thread for every physics
sub-step; the default implementation queues a point force at the block centre into the sub-level's PROPULSION
force group: force = normal(FACING) × getScaledThrust() (= −getThrust() × airflow scaling × air pressure). Outside a
sub-level nothing calls it, so a propeller on the ground only loads the drivetrain. All values come from server
state; the client never decides thrust.

### Thrust direction

Rotation direction is not modelled, so the direction is a setting. Same selector as Aeronautics' propeller bearing
(user decision): Create's `DirectionalExtenderScrollOptionSlot` on the four sides, icons and labels "Pull air
when clockwise" / "Push air when clockwise". `ThrustDirection#TOWARDS_FRONT` ("pull") pulls the ship towards
the front face, `ThrustDirection#TOWARDS_BACK` ("push") pushes it towards the back. Sign convention for Sable: a positive `getThrust()` pushes towards −FACING.

### Overspeed

Fatigue accumulates above `PropellerMath#SAFE_RPM` and is saved. At the limit the server replaces this block
with a Large Propeller Mount (same facing) in one `setBlock`: no drops, no break particles/animation. The
replacement runs in this block entity's own tick, never inside the drivetrain step.

<details><summary>Public members (25)</summary>

- `VISUAL_SPEED_FACTOR` *(static)* — float: Displayed blade speed / real speed: real propeller speeds (80+ rev/s) strobe at normal frame rates.
- `addBehaviours(behaviours)`
- `rotor()`
- `thrustDirectionSetting()`
- `setThrustDirection(direction)` — Sets the thrust direction (server side; also used by tests).
- `tick()`
- `drivetrainMember()`
- `afterDrivetrainStep()`
- `getPropeller()`
- `getBlockDirection()`
- `getThrust()` — Signed for Sable: positive pushes towards −FACING (back), negative pulls towards the front.
- `getAirflow()` — Same sign as `getThrust()` (Sable compares it with the ship's velocity along FACING).
- `isActive()`
- `isOnShip()`
- `effectiveThrustPn()` — Thrust as applied (Sable-scaled on a ship), pN, ≥ 0; off a ship the unscaled value (nothing is applied).
- `addAnalyzerLines(lines)`
- `setDisplayedRpm(rpm)` — Ponder: show this speed without a simulation behind it (see `DisplayedSpeed`).
- `clientRpm()` — Synced speed (client), IE-RPM.
- `getBladeAngle(partialTick)` — Displayed blade angle in degrees (slowed by `VISUAL_SPEED_FACTOR`), interpolated (client only).
- `rotorKind()`
- `rotorFacing()`
- `rotorAngle(partialTick)`
- `REPAIR_KIT_FATIGUE` *(static)* — double: Fatigue one Engine Repair Kit removes: a quarter of the limit, like the 25 % condition it gives an engine.
- `repair(player, kit)` — Repairs the blades with a kit (server only): only while the propeller stands still and is worn.
- `addToGoggleTooltip(tooltip, isPlayerSneaking)`

</details>

## PropellerRotorHost

*interface* · [source](../../src/main/java/net/alexthecreator/immersive_engines/compat/sable/PropellerRotorHost.java)

Implemented by propeller block entities whose rotor is drawn by the client (`client/render/RotorVisual`,
fallback `RotorRenderer`). Common code: only plain data, no client classes. The client maps
`rotorKind()` to models and geometry (`client/render/RotorModels`).

## PropellerWash

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/compat/sable/PropellerWash.java)

Propeller wash (the slipstream behind a spinning propeller), modelled on Aeronautics' propeller bearing
(`PropellerActorBehaviour`: air particles over the disk, entities in the stream pushed along it). Common code,
called every tick on both sides:

  
- client: air particles (Create's `AirParticleData`) from random points of the rotor disk, flowing
      downstream, and the push on the locally controlled player;
  
- server: the push on every other entity (mobs, items, ...).

The stream is a cylinder of the rotor's radius starting at the disk and reaching `range` blocks downstream.
On a Sable sub-level the disk, its axis and all particle positions are projected into the world, so the stream follows
the ship's rotation.

**Cost:** one entity query of the stream's bounding box per spinning propeller per tick (as Aeronautics does),
nothing when stopped; at most `MAX_PARTICLES_PER_TICK` particles per propeller per tick on the client.

<details><summary>Public members (4)</summary>

- `MIN_AIRFLOW_MS` *(static)* — double: Below this airflow there is no visible or felt wash, m/s.
- `MAX_RANGE_BLOCKS` *(static)* — double
- `range(airflowMs, radius)` *(static)* — Stream length downstream of the disk, blocks: grows with airflow, larger disks throw further.
- `tick(level, origin, center, axis, airSign, radius, airflowMs)` *(static)* — - **@param** center rotor disk centre, in the block entity's (possibly sub-level plot) coordinates - **@param** axis rotor axis (the block's facing) - **@param** airSign +1 if the air leaves the disk along `axis`, −1 ...

</details>

