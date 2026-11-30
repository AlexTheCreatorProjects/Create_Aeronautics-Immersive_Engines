package net.alexthecreator.create_aeronautics_immersive_engines.gametest;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.block.ModBlocks;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.HighSpeedClutchBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.AutomaticClutchBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.CreativeDynamometerBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.engine.EngineNotice;
import net.alexthecreator.create_aeronautics_immersive_engines.engine.EngineState;
import net.alexthecreator.create_aeronautics_immersive_engines.fluid.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * In-world high-speed network tests. The I4 is built like in {@link EngineGameTests} (controller at (2,1,1) facing
 * north, so the engine extends south and its output port is the south face of the hatch at (2,1,6)); drivetrain
 * blocks go at z = 7 and 8.
 */
@GameTestHolder(CreateAeronauticsImmersiveEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class NetworkGameTests {
    private static final String TEMPLATE = "empty_5x5x9";
    private static final BlockPos NEXT_TO_PORT = new BlockPos(2, 1, 7);
    private static final BlockPos BEYOND = new BlockPos(2, 1, 8);

    private static EngineControllerBlockEntity runningEngine(GameTestHelper helper) {
        EngineControllerBlockEntity controller = EngineGameTests.buildAndForm(helper);
        EngineGameTests.fillFuel(helper, new FluidStack(ModFluids.GASOLINE.get(), 4000));
        EngineGameTests.charge(helper, 20_000);
        return controller;
    }

    private static void start(GameTestHelper helper, EngineControllerBlockEntity controller, double throttle) {
        helper.assertTrue(controller.start() == EngineNotice.NONE, "start refused: " + controller.engine().notice());
        controller.engine().setThrottle(throttle);
    }

    private static CreativeDynamometerBlockEntity dyno(GameTestHelper helper, BlockPos pos, double brakeNm) {
        helper.setBlock(pos, ModBlocks.CREATIVE_DYNAMOMETER.get());
        CreativeDynamometerBlockEntity dyno = helper.getBlockEntity(pos);
        dyno.setBrakeNm(brakeNm);
        return dyno;
    }

    private static BlockState axis(Block block, Direction.Axis axis) {
        return block.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 400)
    public static void engineDrivesDynamometerThroughShaftAndBreakingTheShaftDisconnects(GameTestHelper helper) {
        EngineControllerBlockEntity controller = runningEngine(helper);
        helper.setBlock(NEXT_TO_PORT, axis(ModBlocks.HIGH_SPEED_SHAFT.get(), Direction.Axis.Z));
        CreativeDynamometerBlockEntity dyno = dyno(helper, BEYOND, 0);
        helper.runAfterDelay(2, () -> start(helper, controller, 1.0));
        helper.runAfterDelay(100, () -> dyno.setBrakeNm(60)); // after start-up: the starter cannot crank against a brake
        helper.runAfterDelay(250, () -> {
            helper.assertTrue(controller.engine().state() == EngineState.RUNNING, "state " + controller.engine().state());
            helper.assertTrue(dyno.rpm() > 1000, "dynamometer not driven: " + dyno.rpm());
            helper.assertTrue(Math.abs(dyno.rpm() - controller.engine().rpm()) < 1e-6, "shaft is 1:1");
            helper.assertTrue(Math.abs(controller.engine().shaftTorqueNm() - 60) < 2, "engine sees the 60 N·m load: " + controller.engine().shaftTorqueNm());
            helper.destroyBlock(NEXT_TO_PORT);
        });
        helper.runAfterDelay(260, () -> {
            helper.assertTrue(Math.abs(controller.engine().shaftTorqueNm()) < 1e-6, "engine still loaded after the shaft broke");
            helper.assertTrue(dyno.rpm() < controller.engine().rpm(), "dynamometer still coupled");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public static void shaftDoesNotConnectThroughItsSide(GameTestHelper helper) {
        EngineControllerBlockEntity controller = runningEngine(helper);
        helper.setBlock(NEXT_TO_PORT, axis(ModBlocks.HIGH_SPEED_SHAFT.get(), Direction.Axis.X)); // wrong axis
        CreativeDynamometerBlockEntity dyno = dyno(helper, BEYOND, 0);
        helper.runAfterDelay(2, () -> start(helper, controller, 0.3));
        helper.runAfterDelay(150, () -> {
            helper.assertTrue(controller.engine().rpm() > 600, "engine should run");
            helper.assertTrue(dyno.rpm() == 0, "side-on shaft must not transmit: " + dyno.rpm());
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 400)
    public static void gearboxSecondaryTurnsAtHalfSpeed(GameTestHelper helper) {
        EngineControllerBlockEntity controller = runningEngine(helper);
        helper.setBlock(NEXT_TO_PORT, axis(ModBlocks.HIGH_SPEED_GEARBOX.get(), Direction.Axis.Z)); // primary along the crank
        CreativeDynamometerBlockEntity secondary = dyno(helper, NEXT_TO_PORT.east(), 0);
        CreativeDynamometerBlockEntity primary = dyno(helper, BEYOND, 0);
        helper.runAfterDelay(2, () -> start(helper, controller, 1.0));
        helper.runAfterDelay(100, () -> secondary.setBrakeNm(40));
        helper.runAfterDelay(250, () -> {
            double rpm = controller.engine().rpm();
            helper.assertTrue(rpm > 1000, "engine rpm " + rpm);
            helper.assertTrue(Math.abs(primary.rpm() - rpm) < 1e-6, "primary 1:1: " + primary.rpm());
            helper.assertTrue(Math.abs(secondary.rpm() - rpm / 2) < 1e-6, "secondary 2:1: " + secondary.rpm());
            // 40 N·m at the secondary = 20 N·m at the engine.
            helper.assertTrue(Math.abs(controller.engine().shaftTorqueNm() - 20) < 1.5, "engine load " + controller.engine().shaftTorqueNm());
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 400)
    public static void manualClutchDisconnectsAndReconnects(GameTestHelper helper) {
        EngineControllerBlockEntity controller = runningEngine(helper);
        helper.setBlock(NEXT_TO_PORT, axis(ModBlocks.HIGH_SPEED_CLUTCH.get(), Direction.Axis.Z));
        CreativeDynamometerBlockEntity dyno = dyno(helper, BEYOND, 0);
        helper.runAfterDelay(2, () -> start(helper, controller, 1.0));
        helper.runAfterDelay(100, () -> dyno.setBrakeNm(20));
        helper.runAfterDelay(200, () -> {
            helper.assertTrue(dyno.rpm() > 1000 && Math.abs(dyno.rpm() - controller.engine().rpm()) < 1e-6, "engaged: coupled; dyno " + dyno.rpm() + " engine " + controller.engine().rpm() + " " + controller.engine().state() + " " + controller.engine().notice());
            BlockState state = helper.getBlockState(NEXT_TO_PORT);
            helper.setBlock(NEXT_TO_PORT, state.setValue(HighSpeedClutchBlock.ENGAGED, false));
        });
        helper.runAfterDelay(240, () -> {
            helper.assertTrue(Math.abs(controller.engine().shaftTorqueNm()) < 1e-6, "disengaged: engine unloaded");
            helper.assertTrue(dyno.rpm() < controller.engine().rpm() - 100, "disengaged: dynamometer slows on its own");
            BlockState state = helper.getBlockState(NEXT_TO_PORT);
            helper.setBlock(NEXT_TO_PORT, state.setValue(HighSpeedClutchBlock.ENGAGED, true));
        });
        helper.runAfterDelay(245, () -> {
            helper.assertTrue(Math.abs(dyno.rpm() - controller.engine().rpm()) < 1e-6, "re-engaged: coupled again");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 600)
    public static void automaticClutchTripsAboveThresholdAndReengagesBelowIt(GameTestHelper helper) {
        EngineControllerBlockEntity controller = runningEngine(helper);
        helper.setBlock(NEXT_TO_PORT, axis(ModBlocks.HIGH_SPEED_AUTOMATIC_CLUTCH.get(), Direction.Axis.Z));
        AutomaticClutchBlockEntity clutch = helper.getBlockEntity(NEXT_TO_PORT);
        for (int i = 0; i < 6; i++) {
            clutch.cycleThreshold(true); // 6000 → 3000 IE-RPM
        }
        helper.assertTrue(clutch.thresholdRpm() == 3000, "threshold " + clutch.thresholdRpm());
        CreativeDynamometerBlockEntity dyno = dyno(helper, BEYOND, 10);
        helper.runAfterDelay(2, () -> start(helper, controller, 1.0));
        helper.runAfterDelay(300, () -> {
            helper.assertTrue(controller.engine().rpm() > 3000, "engine should be above the threshold: " + controller.engine().rpm());
            helper.assertFalse(helper.getBlockState(NEXT_TO_PORT).getValue(HighSpeedClutchBlock.ENGAGED), "clutch should have tripped");
            helper.assertTrue(dyno.rpm() <= 3100, "output side must not follow the engine: " + dyno.rpm());
            controller.engine().setThrottle(0);
        });
        helper.runAfterDelay(560, () -> {
            helper.assertTrue(controller.engine().rpm() < 2700, "engine should be back near idle: " + controller.engine().rpm());
            helper.assertTrue(helper.getBlockState(NEXT_TO_PORT).getValue(HighSpeedClutchBlock.ENGAGED), "clutch should re-engage");
            helper.succeed();
        });
    }
}
