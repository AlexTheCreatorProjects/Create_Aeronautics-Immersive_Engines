# `net.alexthecreator.immersive_engines.client.render.animation`

## EngineAnimationContext

*record* `(double crankAngle, double visualCrankAngle, EngineState state, double stateSeconds, double rpm, double load, float partialTick)` · [source](../../src/main/java/net/alexthecreator/immersive_engines/client/render/animation/EngineAnimationContext.java)

CLIENT ONLY. Everything an engine part animation may depend on, for one frame. All values come from the engine
controller's synced client copy (state, RPM, load) — animations never affect the simulation.

- **@param** crankAngle       true crankshaft angle, radians (grows continuously; wraps every 1000 turns)
- **@param** visualCrankAngle crank angle slowed by the engine's visual speed factor, radians. **Use this one** for
                        motion that follows the crank: real crank speeds (13–110 rev/s) strobe at normal frame
                        rates. Parts that use it stay in step with each other.
- **@param** state            synced engine state (CRANKING, RUNNING, …)
- **@param** stateSeconds     seconds since `state` last changed (interpolated); e.g. ease a starter pinion in
- **@param** rpm              synced crank speed
- **@param** load             combustion torque / peak torque, 0..1
- **@param** partialTick      frame interpolation, 0..1

<details><summary>Public members (4)</summary>

- `of(engine, partialTick, visualSpeedFactor)` *(static)*
- `isCranking()`
- `isRunning()`
- `isActive()` — CRANKING, RUNNING or STOPPING.

</details>

## EngineFlywheelApi

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/client/render/animation/EngineFlywheelApi.java)

CLIENT ONLY. The one place to declare how an engine's moving parts animate. Drawn by the Flywheel visual
(`EngineMovingPartsVisual`) or, without Flywheel, the block-entity renderer — both read this table.

```
EngineFlywheelApi.engine(IEMultiblocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE.id())
        .visualSpeed(0.1F)
        // always turns with the crank
        .part("block/formed/i4/moving/crank_pulley", 0, 0, 0)
            .spinWithCrank(8, 4, 3, Direction.Axis.Z, 1.0F)
            .add()
        // starter: pinion slides in and spins only while cranking
        .part("block/formed/i4/moving/starter_pinion", 1, 0, 2)
            .whileCranking(PartAnimation.easeInWhile(Direction.Axis.Z, -2, 0.2F, EnumSet.of(EngineState.CRANKING)))
            .whileCranking(PartAnimation.spinWithCrank(new Vector3f(4, 3, 8), Direction.Axis.Z, -10))
            .add()
        // animated texture (.png.mcmeta) that should only be seen while cranking
        .part("block/formed/i4/moving/starter_glow", 1, 0, 2).visibleOnlyWhileCranking().add();

```

### Texture animations that only play in some states

Vanilla animated textures (`.png.mcmeta`) run all the time. To show one only while cranking, put the faces
that use it into their own part model and make that part `PartBuilder#visibleOnlyWhileCranking()`; if the
static version of those faces must disappear meanwhile, make it a part too and mark it
`PartBuilder#hiddenWhileCranking()` (chunk-rendered formed geometry cannot be hidden per frame). The animation
then shows whatever frame the texture is at when it appears; it does not restart.

### Rules

  
- Declare everything before models are baked: from the client mod constructor (as `IEEngineAnimations`
      does). Parts added later are ignored with a warning — their models would not be baked.
  
- Part models are ordinary block models, authored like the formed pieces for a controller facing NORTH; the
      slot is controller-local `(right, up, back)`.
  
- Animations are presentation only: they read the synced state and never affect the simulation.

<details><summary>Public members (7)</summary>

- `DEFAULT_VISUAL_SPEED` *(static)* — float: Crank speeds strobe at frame rate; 0.1 = a tenth of the true speed.
- `engine(multiblockId)` *(static)* — Starts (or continues) the declaration for the engine multiblock `multiblockId`.
- `EngineBuilder` *(static)* — class
- `PartBuilder` *(static)* — class
- `animationsFor(multiblockId)` *(static)*
- `partsFor(multiblockId)` *(static)*
- `registerAdditional(event)` *(static)* — Part models are not referenced by blockstates, so they must be registered to be baked.

</details>

## IEEngineAnimations

*class* · [source](../../src/main/java/net/alexthecreator/immersive_engines/client/render/animation/IEEngineAnimations.java)

CLIENT ONLY. This mod's engine animations, declared through `EngineFlywheelApi`. Called once from the client
mod constructor (before models are baked). Add new moving parts here.

<details><summary>Public members (1)</summary>

- `register()` *(static)*

</details>

## PartAnimation

*interface* · [source](../../src/main/java/net/alexthecreator/immersive_engines/client/render/animation/PartAnimation.java)

CLIENT ONLY. One step of a moving part's animation: transforms the pose stack for this frame.

The pose stack is already at the part's slot in **model space**: origin = the slot's lower north-west
corner of a controller facing NORTH, 1 unit = 1 block (16 model pixels). Steps of a part run in the order they were
added, each on top of the previous one (like nesting transforms). Write your own as a lambda:

```
(ctx, pose) -> pose.translate(0, Math.sin(ctx.visualCrankAngle()) * 2 / 16.0, 0) // 2 px bob

```

Runs every frame, possibly off the main thread (Flywheel): only read `ctx`, never the world.

