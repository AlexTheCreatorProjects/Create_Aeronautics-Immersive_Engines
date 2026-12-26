package net.alexthecreator.immersive_engines.gametest;

import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.IEBlocks;
import net.alexthecreator.immersive_engines.block.custom.ClutchControlMode;
import net.alexthecreator.immersive_engines.block.custom.EnginePortBlock;
import net.alexthecreator.immersive_engines.block.custom.EnginePortMode;
import net.alexthecreator.immersive_engines.block.custom.HighSpeedClutchBlock;
import net.alexthecreator.immersive_engines.block.entity.AutomaticClutchBlockEntity;
import net.alexthecreator.immersive_engines.block.entity.CreativeDynamometerBlockEntity;
import net.alexthecreator.immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.immersive_engines.simulation.engine.EngineNotice;
import net.alexthecreator.immersive_engines.simulation.engine.EngineState;
import net.alexthecreator.immersive_engines.fluid.IEFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import com.simibubi.create.content.fluids.FluidPropagator;
import net.alexthecreator.immersive_engines.compat.powergrid.PowerGridCompat;
import net.alexthecreator.immersive_engines.config.IEConfig;

/**
 * In-world high-speed network tests. The I4 is built like in {@link EngineGameTests}: controller at (2,1,1) facing
 * north, engine extends south (+z), the engine's right side is west (x=1), its left side east (x=3).
 * Port slot local (right=1, back=1) is world (1,1,2); its outer face points west to (0,1,2). The template is 5 wide,
 * so drivetrains leave the port through a gearbox at (0,1,2) and run south along x=0.
 */
@GameTestHolder(ImmersiveEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class NetworkGameTests {
    private static final String TEMPLATE = "empty_5x5x9";
    private static final BlockPos RIGHT_PORT = new BlockPos(1, 1, 2);
    private static final BlockPos LEFT_PORT = new BlockPos(3, 1, 2);
    private static final BlockPos OUTSIDE_RIGHT_PORT = new BlockPos(0, 1, 2);
    private static final BlockPos OUTSIDE_LEFT_PORT = new BlockPos(4, 1, 2);
    private static final BlockPos ALONG_1 = new BlockPos(0, 1, 3);
    private static final BlockPos ALONG_2 = new BlockPos(0, 1, 4);

    private static BlockState port(EnginePortMode mode) {
        return IEBlocks.ENGINE_PORT.get().defaultBlockState().setValue(EnginePortBlock.MODE, mode);
    }

    private static EngineControllerBlockEntity engineWithPort(GameTestHelper helper, EnginePortMode mode) {
        EngineControllerBlockEntity controller = EngineGameTests.buildAndForm(helper, h -> h.setBlock(RIGHT_PORT, port(mode)));
        EngineGameTests.fillFuel(helper, new FluidStack(TestFuels.gasoline(), 4000));
        EngineGameTests.charge(helper, 20_000);
        return controller;
    }

    private static void start(GameTestHelper helper, EngineControllerBlockEntity controller, double throttle) {
        helper.assertTrue(controller.start() == EngineNotice.NONE, "start refused: " + controller.engine().notice());
        controller.engine().setThrottle(throttle);
    }

    private static CreativeDynamometerBlockEntity dyno(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, IEBlocks.CREATIVE_DYNAMOMETER.get());
        return helper.getBlockEntity(pos);
    }

    private static BlockState axis(Block block, Direction.Axis axis) {
        return block.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 400)
    public static void outputPortDrivesThroughGearboxAndShaftAndBreakingTheShaftDisconnects(GameTestHelper helper) {
        EngineControllerBlockEntity controller = engineWithPort(helper, EnginePortMode.POWER_OUTPUT);
        helper.setBlock(OUTSIDE_RIGHT_PORT, IEBlocks.HIGH_SPEED_GEARBOX.get());
        helper.setBlock(ALONG_1, axis(IEBlocks.HIGH_SPEED_SHAFT.get(), Direction.Axis.Z));
        CreativeDynamometerBlockEntity dyno = dyno(helper, ALONG_2);
        helper.runAfterDelay(2, () -> start(helper, controller, 1.0));
        helper.runAfterDelay(100, () -> dyno.setBrakeNm(60)); // after start-up: the starter cannot crank against a brake
        helper.runAfterDelay(250, () -> {
            helper.assertTrue(controller.engine().state() == EngineState.RUNNING, "state " + controller.engine().state());
            helper.assertTrue(dyno.rpm() > 1000, "dynamometer not driven: " + dyno.rpm());
            helper.assertTrue(Math.abs(dyno.rpm() - controller.engine().rpm()) < 1e-6, "gearbox and shaft are 1:1");
            helper.assertTrue(Math.abs(controller.engine().shaftTorqueNm() - 60) < 2, "engine sees the 60 N·m load: " + controller.engine().shaftTorqueNm());
            helper.destroyBlock(ALONG_1);
        });
        helper.runAfterDelay(260, () -> {
            helper.assertTrue(Math.abs(controller.engine().shaftTorqueNm()) < 1e-6, "engine still loaded after the shaft broke");
            helper.assertTrue(dyno.rpm() < controller.engine().rpm(), "dynamometer still coupled");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public static void shaftDoesNotConnectThroughItsSide(GameTestHelper helper) {
        EngineControllerBlockEntity controller = engineWithPort(helper, EnginePortMode.POWER_OUTPUT);
        helper.setBlock(OUTSIDE_RIGHT_PORT, IEBlocks.HIGH_SPEED_GEARBOX.get());
        helper.setBlock(ALONG_1, axis(IEBlocks.HIGH_SPEED_SHAFT.get(), Direction.Axis.X)); // wrong axis
        CreativeDynamometerBlockEntity dyno = dyno(helper, ALONG_2);
        helper.runAfterDelay(2, () -> start(helper, controller, 0.3));
        helper.runAfterDelay(150, () -> {
            helper.assertTrue(controller.engine().rpm() > 600, "engine should run");
            helper.assertTrue(dyno.rpm() == 0, "side-on shaft must not transmit: " + dyno.rpm());
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public static void casingAndNonOutputPortDoNotTransmit(GameTestHelper helper) {
        // Right slot: a port in FUEL_INPUT mode; left slot: plain casing. Neither drives a dynamometer.
        EngineControllerBlockEntity controller = engineWithPort(helper, EnginePortMode.FUEL_INPUT);
        CreativeDynamometerBlockEntity right = dyno(helper, OUTSIDE_RIGHT_PORT);
        CreativeDynamometerBlockEntity left = dyno(helper, OUTSIDE_LEFT_PORT);
        helper.runAfterDelay(2, () -> start(helper, controller, 0.3));
        helper.runAfterDelay(150, () -> {
            helper.assertTrue(controller.engine().rpm() > 600, "engine should run");
            helper.assertTrue(right.rpm() == 0 && left.rpm() == 0, "no output expected: " + right.rpm() + " / " + left.rpm());
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE)
    public static void createPipesConnectToAFuelPortAndFillTheTank(GameTestHelper helper) {
        // User report: pumping into a fuel port did nothing. Create pipes only connect to positions with a
        // block entity; the port now has one.
        EngineControllerBlockEntity controller = engineWithPort(helper, EnginePortMode.FUEL_INPUT);
        BlockPos port = helper.absolutePos(RIGHT_PORT);
        helper.assertTrue(helper.getLevel().getBlockEntity(port) != null, "port has no block entity");
        helper.assertTrue(FluidPropagator.hasFluidCapability(helper.getLevel(), port, Direction.WEST),
                "Create does not see the port as a fluid target");
        IFluidHandler handler = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, port, Direction.WEST);
        helper.assertTrue(handler != null, "no fluid handler on the port");
        int before = controller.fuelMb();
        int filled = handler.fill(new FluidStack(TestFuels.gasoline(), 500), IFluidHandler.FluidAction.EXECUTE);
        helper.assertTrue(filled == 500 && controller.fuelMb() == before + 500, "filled " + filled + ", tank " + before + " -> " + controller.fuelMb());
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void portIsNotAcceptedUnderTheCylinders(GameTestHelper helper) {
        // (2,1,2) is the lower Engine Casing directly under the first cylinder: not a port slot.
        EngineControllerBlockEntity controller = EngineGameTests.buildAndForm(helper,
                h -> h.setBlock(new BlockPos(2, 1, 2), port(EnginePortMode.POWER_OUTPUT)));
        helper.assertFalse(controller.isFormed(), "an Engine Port under the cylinders must not form the engine");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public static void twoOutputPortsAreTheSameCrankshaft(GameTestHelper helper) {
        EngineControllerBlockEntity controller = EngineGameTests.buildAndForm(helper, h -> {
            h.setBlock(RIGHT_PORT, port(EnginePortMode.POWER_OUTPUT));
            h.setBlock(LEFT_PORT, port(EnginePortMode.POWER_OUTPUT));
        });
        EngineGameTests.fillFuel(helper, new FluidStack(TestFuels.gasoline(), 4000));
        EngineGameTests.charge(helper, 20_000);
        CreativeDynamometerBlockEntity right = dyno(helper, OUTSIDE_RIGHT_PORT);
        CreativeDynamometerBlockEntity left = dyno(helper, OUTSIDE_LEFT_PORT);
        helper.runAfterDelay(2, () -> start(helper, controller, 0.5));
        helper.runAfterDelay(100, () -> {
            right.setBrakeNm(20);
            left.setBrakeNm(20);
        });
        helper.runAfterDelay(250, () -> {
            double rpm = controller.engine().rpm();
            helper.assertTrue(rpm > 1000, "engine rpm " + rpm);
            helper.assertTrue(Math.abs(right.rpm() - rpm) < 1e-6 && Math.abs(left.rpm() - rpm) < 1e-6, "both ports 1:1");
            helper.assertTrue(Math.abs(controller.engine().shaftTorqueNm() - 40) < 2, "both loads add up: " + controller.engine().shaftTorqueNm());
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE)
    public static void fuelAndEnergyInputPortsFeedTheEngine(GameTestHelper helper) {
        EngineControllerBlockEntity controller = EngineGameTests.buildAndForm(helper, h -> {
            h.setBlock(RIGHT_PORT, port(EnginePortMode.FUEL_INPUT));
            h.setBlock(LEFT_PORT, port(EnginePortMode.ENERGY_INPUT));
        });
        IFluidHandler fuel = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(RIGHT_PORT), Direction.WEST);
        helper.assertTrue(fuel != null, "fuel port exposes no fluid handler");
        helper.assertTrue(fuel.fill(new FluidStack(TestFuels.gasoline(), 500), IFluidHandler.FluidAction.EXECUTE) == 500, "fuel not accepted");
        IEnergyStorage energy = helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, helper.absolutePos(LEFT_PORT), Direction.EAST);
        boolean plainFeAllowed = !PowerGridCompat.isLoaded()
                || IEConfig.powerGridAllowsPlainFe();
        if (plainFeAllowed) {
            helper.assertTrue(energy != null, "energy port exposes no energy storage");
            helper.assertTrue(energy.receiveEnergy(800, false) == 800, "energy not accepted");
            helper.assertTrue(controller.energyStorage().getEnergyStored() == 800, "energy did not reach the controller");
        } else {
            // Create: Power Grid installed (default config): the port takes electricity by wire only (PowerGridGameTests).
            helper.assertTrue(energy == null, "plain FE reached the starter buffer although Power Grid is installed");
        }
        helper.assertTrue(helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, helper.absolutePos(RIGHT_PORT), Direction.WEST) == null,
                "a fuel port must not accept energy");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 400)
    public static void manualClutchDisconnectsAndReconnects(GameTestHelper helper) {
        EngineControllerBlockEntity controller = engineWithPort(helper, EnginePortMode.POWER_OUTPUT);
        helper.setBlock(OUTSIDE_RIGHT_PORT, IEBlocks.HIGH_SPEED_GEARBOX.get());
        helper.setBlock(ALONG_1, axis(IEBlocks.HIGH_SPEED_CLUTCH.get(), Direction.Axis.Z));
        CreativeDynamometerBlockEntity dyno = dyno(helper, ALONG_2);
        helper.runAfterDelay(2, () -> start(helper, controller, 1.0));
        helper.runAfterDelay(100, () -> dyno.setBrakeNm(20));
        helper.runAfterDelay(200, () -> {
            helper.assertTrue(dyno.rpm() > 1000 && Math.abs(dyno.rpm() - controller.engine().rpm()) < 1e-6,
                    "engaged: coupled; dyno " + dyno.rpm() + " engine " + controller.engine().rpm());
            BlockState state = helper.getBlockState(ALONG_1);
            helper.setBlock(ALONG_1, state.setValue(HighSpeedClutchBlock.ENGAGED, false));
        });
        helper.runAfterDelay(240, () -> {
            helper.assertTrue(Math.abs(controller.engine().shaftTorqueNm()) < 1e-6, "disengaged: engine unloaded");
            helper.assertTrue(dyno.rpm() < controller.engine().rpm() - 100, "disengaged: dynamometer slows on its own");
            BlockState state = helper.getBlockState(ALONG_1);
            helper.setBlock(ALONG_1, state.setValue(HighSpeedClutchBlock.ENGAGED, true));
        });
        helper.runAfterDelay(245, () -> {
            helper.assertTrue(Math.abs(dyno.rpm() - controller.engine().rpm()) < 1e-6, "re-engaged: coupled again");
            helper.succeed();
        });
    }

    /** Redstone mode: any signal disengages, no signal engages; manual mode ignores the signal. */
    @GameTest(template = TEMPLATE)
    public static void redstoneClutchFollowsSignal(GameTestHelper helper) {
        BlockPos power = ALONG_1.east();
        helper.setBlock(ALONG_1, axis(IEBlocks.HIGH_SPEED_CLUTCH.get(), Direction.Axis.Z)
                .setValue(HighSpeedClutchBlock.MODE, ClutchControlMode.REDSTONE));
        helper.setBlock(power, Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(2, () -> {
            helper.assertFalse(helper.getBlockState(ALONG_1).getValue(HighSpeedClutchBlock.ENGAGED), "powered: should be disengaged");
            helper.setBlock(power, Blocks.AIR);
        });
        helper.runAfterDelay(4, () -> {
            helper.assertTrue(helper.getBlockState(ALONG_1).getValue(HighSpeedClutchBlock.ENGAGED), "unpowered: should be engaged");
            helper.setBlock(ALONG_1, helper.getBlockState(ALONG_1).setValue(HighSpeedClutchBlock.MODE, ClutchControlMode.MANUAL));
            helper.setBlock(power, Blocks.REDSTONE_BLOCK);
        });
        helper.runAfterDelay(6, () -> {
            helper.assertTrue(helper.getBlockState(ALONG_1).getValue(HighSpeedClutchBlock.ENGAGED), "manual mode must ignore redstone");
            helper.succeed();
        });
    }

    /**
     * Two engines side by side (template 11 wide): A (controller (2,1,1)) left port (3,1,2) → shafts x=4..6 → B's right
     * port (7,1,2); B (controller (8,1,1), off) left port (9,1,2) → dynamometer (10,1,2). The brake behind the switched-off
     * engine B must load engine A through B's crankshaft, plus B's own drag.
     */
    @GameTest(template = "empty_11x5x9", timeoutTicks = 400)
    public static void loadBehindAStoppedEngineLoadsTheDrivingEngine(GameTestHelper helper) {
        EngineControllerBlockEntity a = EngineGameTests.buildAndForm(helper, EngineGameTests.CONTROLLER,
                h -> h.setBlock(new BlockPos(3, 1, 2), port(EnginePortMode.POWER_OUTPUT)));
        EngineControllerBlockEntity b = EngineGameTests.buildAndForm(helper, new BlockPos(8, 1, 1), h -> {
            h.setBlock(new BlockPos(7, 1, 2), port(EnginePortMode.POWER_OUTPUT));
            h.setBlock(new BlockPos(9, 1, 2), port(EnginePortMode.POWER_OUTPUT));
        });
        helper.setBlock(new BlockPos(4, 1, 2), axis(IEBlocks.HIGH_SPEED_SHAFT.get(), Direction.Axis.X));
        helper.setBlock(new BlockPos(6, 1, 2), axis(IEBlocks.HIGH_SPEED_SHAFT.get(), Direction.Axis.X));
        CreativeDynamometerBlockEntity dyno = dyno(helper, new BlockPos(10, 1, 2));
        EngineGameTests.fillFuel(helper, new FluidStack(TestFuels.gasoline(), 4000));
        EngineGameTests.charge(helper, 20_000);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(a.isFormed() && b.isFormed(), "both engines must be formed");
            start(helper, a, 1.0); // gap at x=5: A starts alone (a starter cannot crank a second stopped engine)
        });
        helper.runAfterDelay(150, () -> helper.setBlock(new BlockPos(5, 1, 2), axis(IEBlocks.HIGH_SPEED_SHAFT.get(), Direction.Axis.X)));
        helper.runAfterDelay(200, () -> dyno.setBrakeNm(40));
        helper.runAfterDelay(330, () -> {
            double rpm = a.engine().rpm();
            helper.assertTrue(a.engine().state() == EngineState.RUNNING, "A state " + a.engine().state() + " " + a.engine().notice());
            helper.assertTrue(Math.abs(b.engine().rpm() - rpm) < 1e-6, "B turns with A: " + b.engine().rpm() + " vs " + rpm);
            helper.assertTrue(Math.abs(dyno.rpm() - rpm) < 1e-6, "dynamometer behind B turns with A: " + dyno.rpm() + " vs " + rpm);
            helper.assertTrue(a.engine().shaftTorqueNm() > 40 + 5, "A carries the brake plus B's drag: " + a.engine().shaftTorqueNm());
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 400)
    public static void engagingAManualClutchNextToATrippedAutomaticClutchDoesNotReconnectIt(GameTestHelper helper) {
        // Regression (user report): toggling the neighbouring clutch dropped the cached networks, the automatic clutch
        // read 0 RPM on both sides in that tick and briefly re-engaged, kicking the load to ~3000 RPM.
        EngineControllerBlockEntity controller = engineWithPort(helper, EnginePortMode.POWER_OUTPUT);
        helper.setBlock(OUTSIDE_RIGHT_PORT, IEBlocks.HIGH_SPEED_GEARBOX.get());
        helper.setBlock(ALONG_1, axis(IEBlocks.HIGH_SPEED_AUTOMATIC_CLUTCH.get(), Direction.Axis.Z));
        AutomaticClutchBlockEntity auto = helper.getBlockEntity(ALONG_1);
        auto.setThresholdRpm(2000);
        auto.setReconnectRpm(1900);
        helper.setBlock(ALONG_2, axis(IEBlocks.HIGH_SPEED_CLUTCH.get(), Direction.Axis.Z).setValue(HighSpeedClutchBlock.ENGAGED, false));
        CreativeDynamometerBlockEntity dyno = dyno(helper, new BlockPos(0, 1, 5));
        helper.runAfterDelay(2, () -> start(helper, controller, 1.0));
        helper.runAfterDelay(250, () -> {
            helper.assertTrue(controller.engine().rpm() > 2000, "engine rpm " + controller.engine().rpm());
            helper.assertFalse(helper.getBlockState(ALONG_1).getValue(HighSpeedClutchBlock.ENGAGED), "automatic clutch should be open");
            helper.setBlock(ALONG_2, helper.getBlockState(ALONG_2).setValue(HighSpeedClutchBlock.ENGAGED, true));
        });
        for (int t = 251; t <= 290; t++) {
            int tick = t;
            helper.runAfterDelay(t, () -> {
                helper.assertFalse(helper.getBlockState(ALONG_1).getValue(HighSpeedClutchBlock.ENGAGED), "re-engaged at tick " + tick);
                helper.assertTrue(dyno.rpm() == 0, "load was kicked to " + dyno.rpm() + " at tick " + tick);
            });
        }
        helper.runAfterDelay(291, helper::succeed);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 600)
    public static void automaticClutchTripsAboveThresholdAndReengagesBelowIt(GameTestHelper helper) {
        EngineControllerBlockEntity controller = engineWithPort(helper, EnginePortMode.POWER_OUTPUT);
        helper.setBlock(OUTSIDE_RIGHT_PORT, IEBlocks.HIGH_SPEED_GEARBOX.get());
        helper.setBlock(ALONG_1, axis(IEBlocks.HIGH_SPEED_AUTOMATIC_CLUTCH.get(), Direction.Axis.Z));
        AutomaticClutchBlockEntity clutch = helper.getBlockEntity(ALONG_1);
        clutch.setThresholdRpm(3000);
        clutch.setReconnectRpm(2700);
        CreativeDynamometerBlockEntity dyno = dyno(helper, ALONG_2);
        helper.runAfterDelay(2, () -> start(helper, controller, 1.0));
        helper.runAfterDelay(100, () -> dyno.setBrakeNm(10));
        helper.runAfterDelay(300, () -> {
            helper.assertTrue(controller.engine().rpm() > 3000, "engine should be above the threshold: " + controller.engine().rpm());
            helper.assertFalse(helper.getBlockState(ALONG_1).getValue(HighSpeedClutchBlock.ENGAGED), "clutch should have tripped");
            helper.assertTrue(dyno.rpm() <= 3100, "output side must not follow the engine: " + dyno.rpm());
            controller.engine().setThrottle(0);
        });
        helper.runAfterDelay(560, () -> {
            helper.assertTrue(controller.engine().rpm() < 2700, "engine should be back near idle: " + controller.engine().rpm());
            helper.assertTrue(helper.getBlockState(ALONG_1).getValue(HighSpeedClutchBlock.ENGAGED), "clutch should re-engage");
            helper.succeed();
        });
    }
}
