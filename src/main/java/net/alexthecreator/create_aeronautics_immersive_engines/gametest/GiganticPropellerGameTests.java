package net.alexthecreator.create_aeronautics_immersive_engines.gametest;

import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.BoundingBox3i;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason;
import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.block.IEBlocks;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.EnginePortBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.EnginePortMode;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.FacingBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.compat.sable.GiganticPropellerBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.compat.sable.HighSpeedLargePropellerBlockEntity.ThrustDirection;
import net.alexthecreator.create_aeronautics_immersive_engines.fluid.IEFluids;
import net.alexthecreator.create_aeronautics_immersive_engines.item.IEItems;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.FormedState;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.IEMultiblocks;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.MultiblockFormation;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.MultiblockMember;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.StructureOrientation;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.engine.EngineNotice;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.engine.EngineState;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.propeller.GiganticRotor;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.propeller.PropellerMath;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.propeller.PropellerSpec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/**
 * Gigantic Propeller (Stage 11). Template 11×5×9: the I4 at the default position (controller (2,1,1) facing NORTH),
 * a power port on its left side (3,1,2) facing east, and the gigantic propeller to the east of it.
 */
@GameTestHolder(CreateAeronauticsImmersiveEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class GiganticPropellerGameTests {
    private static final String TEMPLATE = "empty_11x5x9";
    private static final BlockPos PORT = new BlockPos(3, 1, 2);
    /** Horizontal setup: controller right next to the port, facing east (its back = the input faces the port). */
    private static final BlockPos SIDE_CONTROLLER = new BlockPos(4, 1, 2);

    // ---------------------------------------------------------------- helpers

    /** Places the controller, the mount (facing out) and the 25 casings (unformed); returns the casing positions. */
    private static List<BlockPos> buildHousing(GameTestHelper helper, BlockPos controller, Direction facing) {
        helper.setBlock(controller, IEBlocks.GIGANTIC_PROPELLER_CONTROLLER.get().defaultBlockState().setValue(FacingBlock.FACING, facing));
        List<BlockPos> casings = new ArrayList<>();
        for (MultiblockMember member : IEMultiblocks.GIGANTIC_PROPELLER.members()) {
            BlockPos pos = StructureOrientation.toWorld(controller, facing, member.offset());
            if (member.block().get() == IEBlocks.LARGE_PROPELLER_MOUNT.get()) {
                helper.setBlock(pos, IEBlocks.LARGE_PROPELLER_MOUNT.get().defaultBlockState().setValue(FacingBlock.FACING, facing));
                continue;
            }
            helper.setBlock(pos, IEBlocks.GIGANTIC_PROPELLER_CASING.get());
            casings.add(pos);
        }
        return casings;
    }

    private static EngineControllerBlockEntity buildEngine(GameTestHelper helper) {
        EngineControllerBlockEntity engine = EngineGameTests.buildAndForm(helper, h -> h.setBlock(PORT,
                IEBlocks.ENGINE_PORT.get().defaultBlockState().setValue(EnginePortBlock.MODE, EnginePortMode.POWER_OUTPUT)));
        EngineGameTests.fillFuel(helper, new FluidStack(IEFluids.GASOLINE.get(), 8000));
        EngineGameTests.charge(helper, 20_000);
        return engine;
    }

    private static void startAtFullThrottle(GameTestHelper helper, EngineControllerBlockEntity engine) {
        helper.assertTrue(engine.start() == EngineNotice.NONE, "start refused: " + engine.engine().notice());
        engine.engine().setThrottle(1.0);
    }

    // ---------------------------------------------------------------- structure

    @GameTest(template = TEMPLATE)
    public static void housingFormsFacingUpAndUnformsWhenACasingBreaks(GameTestHelper helper) {
        BlockPos controller = new BlockPos(5, 1, 4);
        List<BlockPos> casings = buildHousing(helper, controller, Direction.UP);
        helper.assertTrue(casings.size() == 25, "25 casings");
        helper.assertTrue(helper.getBlockState(controller.above(1)).is(IEBlocks.GIGANTIC_PROPELLER_CASING.get()), "cube extends upwards");
        helper.assertTrue(helper.getBlockState(controller.above(2)).is(IEBlocks.LARGE_PROPELLER_MOUNT.get()), "mount 2 blocks in front");
        // A mount facing the wrong way is reported as such.
        helper.setBlock(controller.above(2), IEBlocks.LARGE_PROPELLER_MOUNT.get().defaultBlockState().setValue(FacingBlock.FACING, Direction.NORTH));
        MultiblockFormation.FormResult wrong = MultiblockFormation.tryForm(helper.getLevel(), helper.absolutePos(controller), IEMultiblocks.GIGANTIC_PROPELLER);
        helper.assertTrue(wrong instanceof MultiblockFormation.FormResult.WrongOrientation, "expected WrongOrientation, got " + wrong);
        helper.setBlock(controller.above(2), IEBlocks.LARGE_PROPELLER_MOUNT.get().defaultBlockState().setValue(FacingBlock.FACING, Direction.UP));
        MultiblockFormation.FormResult result = MultiblockFormation.tryForm(helper.getLevel(), helper.absolutePos(controller), IEMultiblocks.GIGANTIC_PROPELLER);
        helper.assertTrue(result instanceof MultiblockFormation.FormResult.Formed, "expected Formed, got " + result);
        for (BlockPos pos : casings) {
            helper.assertTrue(helper.getBlockState(pos).getValue(MultiblockFormation.FORMED) == FormedState.UP, "casing formed UP at " + pos);
        }
        helper.assertTrue(helper.getBlockState(controller).getValue(MultiblockFormation.FORMED) == FormedState.UP, "controller formed UP");
        helper.assertTrue(MultiblockFormation.isFormed(helper.getBlockState(controller.above(2))), "mount formed");
        // Breaking the mount (a plain-looking block) unforms the housing at once.
        helper.destroyBlock(controller.above(2));
        helper.assertTrue(!MultiblockFormation.isFormed(helper.getBlockState(controller)), "controller released by the mount");
        helper.setBlock(controller.above(2), IEBlocks.LARGE_PROPELLER_MOUNT.get().defaultBlockState().setValue(FacingBlock.FACING, Direction.UP));
        helper.assertTrue(MultiblockFormation.tryForm(helper.getLevel(), helper.absolutePos(controller), IEMultiblocks.GIGANTIC_PROPELLER)
                instanceof MultiblockFormation.FormResult.Formed, "re-forms");
        helper.destroyBlock(casings.get(13));
        helper.assertTrue(!MultiblockFormation.isFormed(helper.getBlockState(controller)), "controller released");
        helper.assertTrue(!MultiblockFormation.isFormed(helper.getBlockState(casings.get(0))), "casings released");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void housingDoesNotFormWithAMissingCasing(GameTestHelper helper) {
        BlockPos controller = new BlockPos(5, 2, 4);
        List<BlockPos> casings = buildHousing(helper, controller, Direction.SOUTH);
        helper.setBlock(casings.get(5), net.minecraft.world.level.block.Blocks.STONE);
        MultiblockFormation.FormResult result = MultiblockFormation.tryForm(helper.getLevel(), helper.absolutePos(controller), IEMultiblocks.GIGANTIC_PROPELLER);
        helper.assertTrue(result instanceof MultiblockFormation.FormResult.Mismatch, "expected Mismatch, got " + result);
        helper.assertTrue(!MultiblockFormation.isFormed(helper.getBlockState(casings.get(0))), "nothing formed");
        helper.succeed();
    }

    // ---------------------------------------------------------------- drivetrain + thrust

    /**
     * One I4 at full throttle drives a 16-block rotor directly. The load at the input equals the large propeller's
     * (built-in reduction gear), thrust is s^(2/3) = 2.52× the large propeller's at that speed, the rotor turns
     * 10.08× slower, and the slot is locked while turning. Breaking a casing removes the thrust at once.
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 900)
    public static void engineDrivesTheGiganticRotorWithTheLargePropellersLoad(GameTestHelper helper) {
        EngineControllerBlockEntity engine = buildEngine(helper);
        List<BlockPos> casings = buildHousing(helper, SIDE_CONTROLLER, Direction.EAST);
        MultiblockFormation.tryForm(helper.getLevel(), helper.absolutePos(SIDE_CONTROLLER), IEMultiblocks.GIGANTIC_PROPELLER);
        GiganticPropellerBlockEntity propeller = helper.getBlockEntity(SIDE_CONTROLLER);
        helper.assertTrue(propeller.isFormed(), "housing formed");
        helper.assertTrue(propeller.insertRotor(new ItemStack(IEItems.GIGANTIC_ROTOR_16.get())).isEmpty(), "rotor accepted");
        helper.assertTrue(propeller.insertRotor(new ItemStack(IEItems.GIGANTIC_ROTOR_8.get())).getCount() == 1, "only one rotor fits");
        propeller.setThrustDirection(ThrustDirection.TOWARDS_FRONT);
        helper.runAfterDelay(2, () -> startAtFullThrottle(helper, engine));
        // The rotor has 2.5x the large propeller's inertia: give it time to settle (spin-up torque would show as load).
        helper.runAfterDelay(800, () -> {
            PropellerSpec spec = GiganticRotor.RADIUS_16.spec();
            double rpm = propeller.rotor().rpm();
            helper.assertTrue(engine.engine().state() == EngineState.RUNNING, "engine " + engine.engine().state() + " / " + engine.engine().notice());
            helper.assertTrue(propeller.rotor().spec() == spec, "rotor spec active: " + propeller.rotor().spec());
            helper.assertTrue(Math.abs(rpm - engine.engine().rpm()) < 1e-6, "input turns with the crank");
            helper.assertTrue(rpm > 4000 && rpm < PropellerMath.SAFE_RPM, "settling speed " + rpm);
            double load = spec.shaftResistTorqueNm(rpm);
            helper.assertTrue(Math.abs(load - PropellerMath.shaftResistTorqueNm(rpm)) < 1e-9, "same input load as the large propeller");
            helper.assertTrue(Math.abs(engine.engine().shaftTorqueNm() - load) < 0.05 * load,
                    "engine shaft torque " + engine.engine().shaftTorqueNm() + " vs rotor load " + load);
            double ratio = propeller.rotor().thrustPn() / PropellerMath.thrustPn(rpm);
            helper.assertTrue(Math.abs(ratio - Math.pow(4, 2.0 / 3.0)) < 1e-6, "thrust ratio " + ratio);
            helper.assertTrue(Math.abs(propeller.rotor().rotorRpm() * Math.pow(4, 5.0 / 3.0) - rpm) < 1e-6, "rotor reduction");
            helper.assertTrue(propeller.getThrust() < -5000, "pull thrust " + propeller.getThrust());
            helper.assertTrue(propeller.isActive(), "active");
            helper.assertTrue(propeller.isRotorLocked(), "rotor slot locked while turning");
            CreateAeronauticsImmersiveEngines.LOGGER.info("Gigantic propeller test: {} RPM input, {} RPM rotor, {} pN (large propeller: {} pN), {} N·m",
                    Math.round(rpm), Math.round(propeller.rotor().rotorRpm()), Math.round(propeller.rotor().thrustPn()),
                    Math.round(PropellerMath.thrustPn(rpm)), Math.round(load));
            helper.destroyBlock(casings.get(0));
            helper.assertTrue(!propeller.isFormed() && !propeller.isActive(), "no thrust without the housing");
            helper.assertTrue(propeller.rotor().spec() == PropellerSpec.HUB_ONLY, "bare hub when unformed");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void overspeedShattersTheRotorButKeepsTheHousing(GameTestHelper helper) {
        BlockPos controller = new BlockPos(5, 1, 4);
        buildHousing(helper, controller, Direction.UP);
        MultiblockFormation.tryForm(helper.getLevel(), helper.absolutePos(controller), IEMultiblocks.GIGANTIC_PROPELLER);
        GiganticPropellerBlockEntity propeller = helper.getBlockEntity(controller);
        propeller.insertRotor(new ItemStack(IEItems.GIGANTIC_ROTOR_8.get()));
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(propeller.rotor().spec() == GiganticRotor.RADIUS_8.spec(), "8-block rotor active");
            propeller.rotor().setFatigue(PropellerMath.FATIGUE_LIMIT * 0.5);
        });
        helper.runAfterDelay(4, () -> {
            helper.assertTrue(propeller.inventory().getStackInSlot(0).getDamageValue() == 500, "fatigue stored as item damage: "
                    + propeller.inventory().getStackInSlot(0).getDamageValue());
            propeller.rotor().setFatigue(PropellerMath.FATIGUE_LIMIT);
        });
        helper.runAfterDelay(6, () -> {
            helper.assertTrue(propeller.inventory().getStackInSlot(0).isEmpty(), "rotor destroyed");
            helper.assertTrue(propeller.isFormed(), "housing kept");
            helper.assertTrue(propeller.rotor().spec() == PropellerSpec.HUB_ONLY, "bare hub");
            helper.succeed();
        });
    }

    // ---------------------------------------------------------------- Sable ship

    private static final int LIFT_BLOCKS = 16;
    private static final int MEASURE_TICKS = 10;

    /**
     * Real Sable assembly: engine → shafts → gearbox → gigantic propeller facing UP with a 16-block rotor, started
     * on the ground, assembled, lifted into free air; the rotor's thrust must lift the whole ship, the rotor item
     * must move with the controller (not duplicated) and the controller must be registered as the ship's actor.
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 700)
    public static void giganticRotorLiftsAnAssembledShip(GameTestHelper helper) {
        BlockPos gearbox = new BlockPos(6, 1, 2);
        BlockPos controller = gearbox.above();
        EngineControllerBlockEntity engine = buildEngine(helper);
        buildHousing(helper, controller, Direction.UP);
        MultiblockFormation.tryForm(helper.getLevel(), helper.absolutePos(controller), IEMultiblocks.GIGANTIC_PROPELLER);
        GiganticPropellerBlockEntity propeller = helper.getBlockEntity(controller);
        propeller.insertRotor(new ItemStack(IEItems.GIGANTIC_ROTOR_16.get()));
        propeller.setThrustDirection(ThrustDirection.TOWARDS_FRONT);
        BlockState shaft = IEBlocks.HIGH_SPEED_SHAFT.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        helper.setBlock(PORT.east(), shaft);
        helper.setBlock(PORT.east(2), shaft);
        helper.runAfterDelay(2, () -> startAtFullThrottle(helper, engine));
        // Couple once the engine runs (the starter is not meant to crank a big rotor), as a player would with a clutch.
        helper.runAfterDelay(150, () -> {
            helper.assertTrue(engine.engine().state() == EngineState.RUNNING, "engine started: " + engine.engine().notice());
            helper.setBlock(gearbox, IEBlocks.HIGH_SPEED_GEARBOX.get());
        });
        ServerSubLevel[] ship = new ServerSubLevel[1];
        double[] before = new double[1];
        BlockPos anchor = EngineGameTests.CONTROLLER;
        helper.runAfterDelay(350, () -> {
            helper.assertTrue(propeller.rotor().rpm() > 3000, "rotor driven before assembly: " + propeller.rotor().rpm());
            List<BlockPos> blocks = new ArrayList<>();
            for (BlockPos rel : BlockPos.betweenClosed(0, 1, 0, 10, 4, 8)) {
                if (!helper.getBlockState(rel).isAir()) {
                    blocks.add(helper.absolutePos(rel.immutable()));
                }
            }
            ship[0] = SubLevelAssemblyHelper.assembleBlocks(helper.getLevel(), helper.absolutePos(anchor), blocks, BoundingBox3i.from(blocks));
            helper.assertTrue(ship[0] != null && !ship[0].isRemoved(), "ship assembled");
            helper.assertTrue(helper.getBlockState(controller).isAir(), "old controller removed");
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    new net.minecraft.world.phys.AABB(helper.absolutePos(BlockPos.ZERO)).inflate(16)).isEmpty(), "no rotor dropped");
            org.joml.Vector3d lifted = new org.joml.Vector3d(ship[0].logicalPose().position()).add(0, LIFT_BLOCKS, 0);
            container(helper).physicsSystem().getPipeline().teleport(ship[0], lifted, ship[0].logicalPose().orientation());
        });
        helper.runAfterDelay(351, () -> {
            GiganticPropellerBlockEntity moved = movedPropeller(helper, ship[0], anchor, controller);
            helper.assertTrue(moved.isFormed(), "housing still formed on the ship");
            helper.assertTrue(moved.mountedRotor() == GiganticRotor.RADIUS_16, "rotor moved with the controller");
            boolean registered = false;
            for (BlockEntitySubLevelActor actor : ship[0].getPlot().getBlockEntityActors()) {
                registered |= actor == moved;
            }
            helper.assertTrue(registered, "controller registered as a Sable actor of the ship");
            before[0] = ship[0].logicalPose().position().y();
        });
        helper.runAfterDelay(351 + MEASURE_TICKS, () -> {
            GiganticPropellerBlockEntity moved = movedPropeller(helper, ship[0], anchor, controller);
            double rise = ship[0].logicalPose().position().y() - before[0];
            String info = String.format(java.util.Locale.ROOT,
                    "mass %.1f kpg (weight %.0f pN), input %d RPM, rotor %d RPM, thrust %d pN (scaled %d), rise %.2f blocks in %d ticks",
                    ship[0].getMassTracker().getMass(), ship[0].getMassTracker().getMass() * 11,
                    Math.round(moved.rotor().rpm()), Math.round(moved.rotor().rotorRpm()), Math.round(moved.rotor().thrustPn()),
                    Math.round(Math.abs(moved.getScaledThrust())), rise, MEASURE_TICKS);
            CreateAeronauticsImmersiveEngines.LOGGER.info("Gigantic propeller ship test: {}", info);
            helper.assertTrue(moved.isActive(), "active on the ship: " + info);
            // Free fall alone would be -1.4 blocks in 10 ticks. The gigantic rotor's low airflow (~12 m/s) limits the climb
            // speed: Sable fades thrust as the ship approaches it, so the climb is slower than with small propellers.
            helper.assertTrue(rise > 1.5, "the rotor lifts the ship against gravity: " + info);
            ServerSubLevelContainer container = container(helper);
            if (!ship[0].isRemoved()) {
                container.removeSubLevel(ship[0], SubLevelRemovalReason.REMOVED);
            }
            helper.succeed();
        });
    }

    private static GiganticPropellerBlockEntity movedPropeller(GameTestHelper helper, ServerSubLevel ship, BlockPos anchorRel, BlockPos rel) {
        BlockPos inPlot = ship.getPlot().getCenterBlock().offset(rel.subtract(anchorRel));
        ServerLevel level = helper.getLevel();
        helper.assertTrue(level.getBlockEntity(inPlot) instanceof GiganticPropellerBlockEntity, "controller BE moved to the plot");
        return (GiganticPropellerBlockEntity) level.getBlockEntity(inPlot);
    }

    private static ServerSubLevelContainer container(GameTestHelper helper) {
        ServerSubLevelContainer container = SubLevelContainer.getContainer(helper.getLevel());
        helper.assertTrue(container != null, "Sable container missing");
        return container;
    }
}
