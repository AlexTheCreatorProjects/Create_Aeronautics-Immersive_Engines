package net.alexthecreator.immersive_engines.gametest;

import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason;
import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.IEBlocks;
import net.alexthecreator.immersive_engines.block.custom.EnginePortBlock;
import net.alexthecreator.immersive_engines.block.custom.EnginePortMode;
import net.alexthecreator.immersive_engines.block.custom.FacingBlock;
import net.alexthecreator.immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.immersive_engines.compat.sable.HighSpeedLargePropellerBlockEntity;
import net.alexthecreator.immersive_engines.compat.sable.HighSpeedLargePropellerBlockEntity.ThrustDirection;
import net.alexthecreator.immersive_engines.simulation.engine.EngineNotice;
import net.alexthecreator.immersive_engines.simulation.engine.EngineState;
import net.alexthecreator.immersive_engines.fluid.IEFluids;
import net.alexthecreator.immersive_engines.multiblock.FormedState;
import net.alexthecreator.immersive_engines.multiblock.IEMultiblocks;
import net.alexthecreator.immersive_engines.multiblock.MultiblockFormation;
import net.alexthecreator.immersive_engines.multiblock.StructureValidator;
import net.alexthecreator.immersive_engines.simulation.drivetrain.HighSpeedNetworkManager;
import net.alexthecreator.immersive_engines.simulation.propeller.PropellerMath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.alexthecreator.immersive_engines.item.IEItems;
import net.alexthecreator.immersive_engines.item.custom.LargePropellerItem;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * Large propeller: engine port (1,1,2) → gearbox (0,1,2) → propeller (0,2,2), facing UP (port on its bottom face).
 * The Sable tests use the real Sable 2.0.6 runtime: {@link SubLevelAssemblyHelper#assembleBlocks} is the same call
 * Simulated/Aeronautics' Physics Assembler makes, and {@link SubLevelAssemblyHelper#moveBlocks} with a rotation is
 * what their disassembly does.
 */
@GameTestHolder(ImmersiveEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PropellerGameTests {
    private static final String TEMPLATE = "empty_5x5x9";
    private static final BlockPos PORT = new BlockPos(1, 1, 2);
    private static final BlockPos GEARBOX = new BlockPos(0, 1, 2);
    private static final BlockPos PROPELLER = new BlockPos(0, 2, 2);

    private static EngineControllerBlockEntity buildEngineWithPropeller(GameTestHelper helper, ThrustDirection direction) {
        EngineControllerBlockEntity engine = EngineGameTests.buildAndForm(helper, h -> h.setBlock(PORT,
                IEBlocks.ENGINE_PORT.get().defaultBlockState().setValue(EnginePortBlock.MODE, EnginePortMode.POWER_OUTPUT)));
        EngineGameTests.fillFuel(helper, new FluidStack(IEFluids.GASOLINE.get(), 8000));
        EngineGameTests.charge(helper, 20_000);
        helper.setBlock(GEARBOX, IEBlocks.HIGH_SPEED_GEARBOX.get());
        helper.setBlock(PROPELLER, IEBlocks.HIGH_SPEED_LARGE_PROPELLER.get().defaultBlockState().setValue(FacingBlock.FACING, Direction.UP));
        HighSpeedLargePropellerBlockEntity propeller = helper.getBlockEntity(PROPELLER);
        propeller.setThrustDirection(direction);
        return engine;
    }

    private static void startAtFullThrottle(GameTestHelper helper, EngineControllerBlockEntity engine) {
        helper.assertTrue(engine.start() == EngineNotice.NONE, "start refused: " + engine.engine().notice());
        engine.engine().setThrottle(1.0);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 500)
    public static void engineDrivesThePropellerWhichLoadsItAndPointsItsThrust(GameTestHelper helper) {
        EngineControllerBlockEntity engine = buildEngineWithPropeller(helper, ThrustDirection.TOWARDS_FRONT);
        helper.runAfterDelay(2, () -> startAtFullThrottle(helper, engine));
        helper.runAfterDelay(400, () -> {
            HighSpeedLargePropellerBlockEntity propeller = helper.getBlockEntity(PROPELLER);
            double rpm = propeller.rotor().rpm();
            helper.assertTrue(engine.engine().state() == EngineState.RUNNING, "engine " + engine.engine().state());
            helper.assertTrue(Math.abs(rpm - engine.engine().rpm()) < 1e-6, "propeller turns with the crank");
            helper.assertTrue(rpm > 4000 && rpm < PropellerMath.SAFE_RPM, "settling speed " + rpm);
            double load = PropellerMath.shaftResistTorqueNm(rpm);
            helper.assertTrue(Math.abs(engine.engine().shaftTorqueNm() - load) < 0.05 * load,
                    "engine shaft torque " + engine.engine().shaftTorqueNm() + " vs propeller load " + load);
            // Sable convention: force = normal(FACING) × (−thrust): pulling towards the front (up) needs thrust < 0.
            helper.assertTrue(propeller.getThrust() < -1000, "pull thrust " + propeller.getThrust());
            helper.assertTrue(propeller.getAirflow() < 0, "airflow has the thrust's sign");
            helper.assertTrue(propeller.isActive(), "active");
            propeller.setThrustDirection(ThrustDirection.TOWARDS_BACK);
            helper.assertTrue(propeller.getThrust() > 1000, "push thrust " + propeller.getThrust());
            helper.assertTrue(propeller.rotor().fatigue() > 0 && propeller.rotor().fatigue() < 1e-3, "only slow normal wear below the safe speed: " + propeller.rotor().fatigue());
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void overspeedFatigueReplacesThePropellerWithTheMountOnce(GameTestHelper helper) {
        EngineControllerBlockEntity engine = buildEngineWithPropeller(helper, ThrustDirection.TOWARDS_FRONT);
        helper.runAfterDelay(2, () -> startAtFullThrottle(helper, engine));
        helper.runAfterDelay(40, () -> {
            HighSpeedLargePropellerBlockEntity propeller = helper.getBlockEntity(PROPELLER);
            helper.assertTrue(propeller.rotor().rpm() > 0, "propeller turning before failure");
            propeller.rotor().load(propeller.rotor().rpm(), PropellerMath.FATIGUE_LIMIT); // as if it had overspeeded
        });
        helper.runAfterDelay(43, () -> {
            BlockState state = helper.getBlockState(PROPELLER);
            helper.assertTrue(state.is(IEBlocks.LARGE_PROPELLER_MOUNT.get()), "replaced by the mount: " + state);
            helper.assertTrue(state.getValue(FacingBlock.FACING) == Direction.UP, "mount keeps the facing");
            AABB area = new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(8);
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).isEmpty(), "no drops");
            helper.assertTrue(Math.abs(engine.engine().shaftTorqueNm()) < 1e-6, "engine unloaded: " + engine.engine().shaftTorqueNm());
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- Sable ships

    private static List<BlockPos> nonAirBlocks(GameTestHelper helper) {
        List<BlockPos> blocks = new ArrayList<>();
        for (BlockPos rel : BlockPos.betweenClosed(0, 1, 0, 4, 4, 8)) {
            if (!helper.getBlockState(rel).isAir()) {
                blocks.add(helper.absolutePos(rel.immutable()));
            }
        }
        return blocks;
    }

    private static ServerSubLevel assemble(GameTestHelper helper, BlockPos anchorRel) {
        List<BlockPos> blocks = nonAirBlocks(helper);
        return SubLevelAssemblyHelper.assembleBlocks(helper.getLevel(), helper.absolutePos(anchorRel), blocks, BoundingBox3i.from(blocks));
    }

    /** Where a block at test-relative {@code rel} ends up in the plot (assembly with no rotation). */
    private static BlockPos inPlot(GameTestHelper helper, ServerSubLevel ship, BlockPos anchorRel, BlockPos rel) {
        return ship.getPlot().getCenterBlock().offset(rel.subtract(anchorRel));
    }

    private static void discard(GameTestHelper helper, ServerSubLevel ship) {
        ServerSubLevelContainer container = SubLevelContainer.getContainer(helper.getLevel());
        if (container != null && !ship.isRemoved()) {
            container.removeSubLevel(ship, SubLevelRemovalReason.REMOVED);
        }
    }

    /**
     * Ship: the I4 with four power ports (both sides, back = 2 and 3), each → gearbox → propeller facing up, placed
     * symmetrically around the engine's centre of mass so the thrust lifts the ship instead of flipping it.
     */
    private static final List<BlockPos> SHIP_PORTS = List.of(new BlockPos(1, 1, 3), new BlockPos(1, 1, 4),
            new BlockPos(3, 1, 3), new BlockPos(3, 1, 4));

    private static BlockPos outside(BlockPos port) {
        return port.getX() < EngineGameTests.CONTROLLER.getX() ? port.west() : port.east();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 700)
    public static void runningEngineSurvivesShipAssemblyAndThePropellersLiftTheShip(GameTestHelper helper) {
        // Pulling towards the front (up): the ship, lifted into free air, climbs against gravity.
        shipTest(helper, ThrustDirection.TOWARDS_FRONT, rise -> rise > 3.0, "thrust lifts the ship");
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 700)
    public static void propellersPushingTowardsTheirBackDriveTheShipDown(GameTestHelper helper) {
        // Free fall alone would be 0.5 * 11 m/s^2 * (0.5 s)^2 = 1.4 blocks in the measured 10 ticks.
        shipTest(helper, ThrustDirection.TOWARDS_BACK, rise -> rise < -3.0, "thrust drives the ship down faster than gravity");
    }

    private static final int LIFT_BLOCKS = 16;
    private static final int MEASURE_TICKS = 10;

    private static ServerSubLevelContainer container(GameTestHelper helper) {
        ServerSubLevelContainer container = SubLevelContainer.getContainer(helper.getLevel());
        helper.assertTrue(container != null, "Sable container missing");
        return container;
    }

    /**
     * Builds the four-propeller ship, runs the engine at full throttle, assembles it with Sable, lifts the ship
     * {@link #LIFT_BLOCKS} into free air (Sable's own pipeline teleport, as used by assembly) and checks the vertical
     * displacement {@link #MEASURE_TICKS} ticks later. Also checks that engine and propeller state survived assembly.
     */
    private static void shipTest(GameTestHelper helper, ThrustDirection direction,
                                 java.util.function.DoublePredicate riseOk, String expectation) {
        BlockPos anchor = EngineGameTests.CONTROLLER;
        EngineControllerBlockEntity engine = EngineGameTests.buildAndForm(helper, h -> {
            for (BlockPos port : SHIP_PORTS) {
                h.setBlock(port, IEBlocks.ENGINE_PORT.get().defaultBlockState().setValue(EnginePortBlock.MODE, EnginePortMode.POWER_OUTPUT));
            }
        });
        EngineGameTests.fillFuel(helper, new FluidStack(IEFluids.GASOLINE.get(), 8000));
        EngineGameTests.charge(helper, 20_000);
        for (BlockPos port : SHIP_PORTS) {
            helper.setBlock(outside(port).above(), IEBlocks.HIGH_SPEED_LARGE_PROPELLER.get().defaultBlockState()
                    .setValue(FacingBlock.FACING, Direction.UP));
            HighSpeedLargePropellerBlockEntity propeller = helper.getBlockEntity(outside(port).above());
            propeller.setThrustDirection(direction);
        }
        helper.runAfterDelay(2, () -> startAtFullThrottle(helper, engine));
        // The electric starter cannot crank against four propellers (inertia), so they are coupled once the engine
        // runs at full throttle, as a player would do with a clutch.
        helper.runAfterDelay(150, () -> {
            helper.assertTrue(engine.engine().state() == EngineState.RUNNING, "engine started: " + engine.engine().notice());
            for (BlockPos port : SHIP_PORTS) {
                helper.setBlock(outside(port), IEBlocks.HIGH_SPEED_GEARBOX.get());
            }
        });
        ServerSubLevel[] ship = new ServerSubLevel[1];
        double[] before = new double[3];
        helper.runAfterDelay(300, () -> {
            helper.assertTrue(engine.engine().state() == EngineState.RUNNING, "running before assembly: " + engine.engine().notice());
            before[0] = engine.engine().rpm();
            before[1] = engine.engine().temperatureC();
            ship[0] = assemble(helper, anchor);
            helper.assertTrue(ship[0] != null && !ship[0].isRemoved(), "ship assembled");
            helper.assertTrue(helper.getBlockState(anchor).isAir() && helper.getBlockState(outside(SHIP_PORTS.get(0)).above()).isAir(),
                    "old blocks removed");
            org.joml.Vector3d lifted = new org.joml.Vector3d(ship[0].logicalPose().position()).add(0, LIFT_BLOCKS, 0);
            container(helper).physicsSystem().getPipeline().teleport(ship[0], lifted, ship[0].logicalPose().orientation());
        });
        helper.runAfterDelay(301, () -> {
            ServerLevel level = helper.getLevel();
            BlockPos controllerPos = inPlot(helper, ship[0], anchor, anchor);
            helper.assertTrue(level.getBlockEntity(controllerPos) instanceof EngineControllerBlockEntity, "controller BE moved");
            EngineControllerBlockEntity moved = (EngineControllerBlockEntity) level.getBlockEntity(controllerPos);
            helper.assertTrue(moved.isFormed(), "engine still formed on the ship");
            helper.assertTrue(moved.engine().state() == EngineState.RUNNING, "engine still running: " + moved.engine().state()
                    + " / " + moved.engine().notice());
            helper.assertTrue(Math.abs(moved.engine().rpm() - before[0]) < 0.1 * before[0],
                    "rpm kept: " + moved.engine().rpm() + " (was " + before[0] + ")");
            helper.assertTrue(Math.abs(moved.engine().temperatureC() - before[1]) < 5, "temperature kept");
            for (BlockPos port : SHIP_PORTS) {
                BlockPos propellerPos = inPlot(helper, ship[0], anchor, outside(port).above());
                helper.assertTrue(level.getBlockEntity(propellerPos) instanceof HighSpeedLargePropellerBlockEntity, "propeller BE moved");
                HighSpeedLargePropellerBlockEntity propeller = (HighSpeedLargePropellerBlockEntity) level.getBlockEntity(propellerPos);
                helper.assertTrue(propeller.thrustDirectionSetting() == direction, "thrust setting kept");
                boolean registered = false;
                for (BlockEntitySubLevelActor actor : ship[0].getPlot().getBlockEntityActors()) {
                    registered |= actor == propeller;
                }
                helper.assertTrue(registered, "propeller registered as a Sable actor of the ship");
                helper.assertTrue(HighSpeedNetworkManager.get(level).networksAt(helper.absolutePos(outside(port))).isEmpty(),
                        "no stale network left at an old gearbox position");
            }
            before[2] = ship[0].logicalPose().position().y();
        });
        helper.runAfterDelay(301 + MEASURE_TICKS, () -> {
            ServerLevel level = helper.getLevel();
            EngineControllerBlockEntity moved = (EngineControllerBlockEntity) level.getBlockEntity(inPlot(helper, ship[0], anchor, anchor));
            HighSpeedLargePropellerBlockEntity propeller = (HighSpeedLargePropellerBlockEntity) level.getBlockEntity(
                    inPlot(helper, ship[0], anchor, outside(SHIP_PORTS.get(0)).above()));
            double rise = ship[0].logicalPose().position().y() - before[2];
            org.joml.Vector3d v = container(helper).physicsSystem().getPipeline().getLinearVelocity(ship[0], new org.joml.Vector3d());
            String info = String.format(java.util.Locale.ROOT,
                    "%s: mass %.1f kpg (weight %.0f pN), 4 propellers at %d RPM, %d pN each (scaled %d), rise %.2f blocks in %d ticks, v %s",
                    direction, ship[0].getMassTracker().getMass(), ship[0].getMassTracker().getMass() * 11,
                    Math.round(propeller.rotor().rpm()), Math.round(propeller.rotor().thrustPn()),
                    Math.round(Math.abs(propeller.getScaledThrust())), rise, MEASURE_TICKS, v);
            ImmersiveEngines.LOGGER.info("Propeller ship test: {}", info);
            helper.assertTrue(moved.engine().state() == EngineState.RUNNING, "engine running on the ship");
            helper.assertTrue(propeller.rotor().rpm() > 2000, "propellers driven on the ship: " + info);
            helper.assertTrue(riseOk.test(rise), expectation + ": " + info);
            discard(helper, ship[0]);
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void formedEngineSurvivesARotatedDisassembly(GameTestHelper helper) {
        BlockPos anchor = EngineGameTests.CONTROLLER;
        EngineGameTests.buildAndForm(helper);
        EngineGameTests.fillFuel(helper, new FluidStack(IEFluids.GASOLINE.get(), 3000));
        ServerSubLevel[] ship = new ServerSubLevel[1];
        BlockPos goalRel = new BlockPos(anchor.getX(), anchor.getY(), 7);
        helper.runAfterDelay(2, () -> {
            ship[0] = assemble(helper, anchor);
            helper.assertTrue(ship[0] != null, "ship assembled");
        });
        helper.runAfterDelay(4, () -> {
            ServerLevel level = helper.getLevel();
            BlockPos plotAnchor = ship[0].getPlot().getCenterBlock();
            List<BlockPos> blocks = new ArrayList<>();
            for (BlockPos p : BlockPos.betweenClosed(plotAnchor.offset(-8, -8, -8), plotAnchor.offset(8, 8, 8))) {
                if (!level.getBlockState(p).isAir()) {
                    blocks.add(p.immutable());
                }
            }
            Rotation rotation = Rotation.CLOCKWISE_180;
            // Same transform construction as Simulated's SimAssemblyHelper#disassembleSubLevel.
            SubLevelAssemblyHelper.AssemblyTransform transform = new SubLevelAssemblyHelper.AssemblyTransform(
                    plotAnchor, helper.absolutePos(goalRel), 4 - rotation.ordinal(), rotation, level);
            SubLevelAssemblyHelper.moveBlocks(level, transform, blocks);
        });
        helper.runAfterDelay(30, () -> { // past the controller's 20-tick re-validation
            BlockState controller = helper.getBlockState(goalRel);
            helper.assertTrue(controller.is(IEBlocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE_CONTROLLER.get()), "controller at the goal: " + controller);
            Direction facing = controller.getValue(BlockStateProperties.HORIZONTAL_FACING);
            helper.assertTrue(facing == Direction.SOUTH, "controller rotated: " + facing);
            helper.assertTrue(controller.getValue(MultiblockFormation.FORMED) == FormedState.SOUTH, "controller FORMED rotated: " + controller);
            BlockPos fuelTank = goalRel.above();
            helper.assertTrue(helper.getBlockState(fuelTank).getValue(net.alexthecreator.immersive_engines.block.custom.MultiblockPartBlock.FACING) == Direction.SOUTH,
                    "part facing rotated: " + helper.getBlockState(fuelTank));
            StructureValidator.Result result = MultiblockFormation.validate(helper.getLevel(), helper.absolutePos(goalRel), facing,
                    IEMultiblocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE);
            helper.assertTrue(result.isValid(), "structure valid after disassembly: " + result);
            EngineControllerBlockEntity moved = helper.getBlockEntity(goalRel);
            helper.assertTrue(moved.isFormed(), "engine still formed after disassembly");
            discard(helper, ship[0]);
            helper.succeed();
        });
    }

    /** Prerelease10.4: a broken-out propeller keeps its blade fatigue on the item; a repair kit takes off 25 %, only when stopped. */
    @GameTest(template = TEMPLATE)
    public static void largePropellerKeepsFatigueOnItsItemAndRepairKitsRepairIt(GameTestHelper helper) {
        BlockState state = IEBlocks.HIGH_SPEED_LARGE_PROPELLER.get().defaultBlockState().setValue(FacingBlock.FACING, Direction.UP);
        helper.setBlock(PROPELLER, state);
        HighSpeedLargePropellerBlockEntity worn = helper.getBlockEntity(PROPELLER);
        worn.rotor().setFatigue(0.6);
        List<ItemStack> drops = Block.getDrops(state, helper.getLevel(), helper.absolutePos(PROPELLER), worn);
        helper.assertTrue(drops.size() == 1 && drops.get(0).is(IEBlocks.HIGH_SPEED_LARGE_PROPELLER.get().asItem()), "drops " + drops);
        ItemStack item = drops.get(0);
        helper.assertTrue(Math.abs(LargePropellerItem.fatigueOf(item) - 0.6) < 1e-9, "item fatigue " + LargePropellerItem.fatigueOf(item));
        helper.assertTrue(item.isBarVisible(), "no fatigue bar on a worn propeller item");

        helper.setBlock(PROPELLER, Blocks.AIR);
        helper.setBlock(PROPELLER, state);
        HighSpeedLargePropellerBlockEntity placed = helper.getBlockEntity(PROPELLER);
        placed.applyComponentsFromItemStack(item);
        helper.assertTrue(Math.abs(placed.rotor().fatigue() - 0.6) < 1e-9, "placed fatigue " + placed.rotor().fatigue());

        Player mechanic = helper.makeMockPlayer(GameType.SURVIVAL);
        mechanic.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(IEItems.ENGINE_REPAIR_KIT.get(), 2));
        helper.useBlock(PROPELLER, mechanic);
        helper.assertTrue(Math.abs(placed.rotor().fatigue() - 0.35) < 1e-9, "repaired fatigue " + placed.rotor().fatigue());
        helper.assertTrue(mechanic.getMainHandItem().getCount() == 1, "repair kit not consumed");
        helper.useBlock(PROPELLER, mechanic);
        helper.useBlock(PROPELLER, mechanic); // no kit left: nothing happens
        helper.assertTrue(Math.abs(placed.rotor().fatigue() - 0.1) < 1e-9, "second repair " + placed.rotor().fatigue());

        placed.rotor().setFatigue(0); // an unworn propeller drops a plain item that stacks with new ones
        ItemStack fresh = Block.getDrops(state, helper.getLevel(), helper.absolutePos(PROPELLER), placed).get(0);
        helper.assertTrue(ItemStack.isSameItemSameComponents(fresh, new ItemStack(IEBlocks.HIGH_SPEED_LARGE_PROPELLER.get())), "unworn drop " + fresh);
        helper.succeed();
    }
}
