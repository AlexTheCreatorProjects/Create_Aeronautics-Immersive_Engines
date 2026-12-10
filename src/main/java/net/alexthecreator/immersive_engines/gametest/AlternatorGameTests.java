package net.alexthecreator.immersive_engines.gametest;

import com.mojang.logging.LogUtils;
import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.IEBlocks;
import net.alexthecreator.immersive_engines.block.custom.AlternatorBlock;
import net.alexthecreator.immersive_engines.block.custom.EnginePortBlock;
import net.alexthecreator.immersive_engines.block.custom.EnginePortMode;
import net.alexthecreator.immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.immersive_engines.compat.powergrid.PowerGridCompat;
import net.alexthecreator.immersive_engines.compat.powergrid.PowerGridTestSupport;
import net.alexthecreator.immersive_engines.fluid.IEFluids;
import net.alexthecreator.immersive_engines.simulation.electric.AlternatorModel;
import net.alexthecreator.immersive_engines.simulation.engine.EngineNotice;
import net.alexthecreator.immersive_engines.simulation.engine.EngineUnits;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;

/**
 * Alternator (Create: Power Grid only): an engine drives it through the high-speed drivetrain into a real Power Grid
 * Creative Voltage Source at 12.6 V acting as a battery. Power Grid types are only touched through {@code PowerGridTestSupport}; without Power Grid every
 * test logs "skipped" and passes (the alternator is not even registered then).
 *
 * <p>Layout as in NetworkGameTests: right port (1,1,2) → gearbox (0,1,2) → shaft along Z (0,1,3) → alternator
 * (0,1,4) facing SOUTH (shaft in at its north/back face, terminals on its south face).
 */
@GameTestHolder(ImmersiveEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class AlternatorGameTests {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String TEMPLATE = "empty_5x5x9";
    private static final BlockPos RIGHT_PORT = new BlockPos(1, 1, 2);
    private static final BlockPos GEARBOX = new BlockPos(0, 1, 2);
    private static final BlockPos SHAFT = new BlockPos(0, 1, 3);
    private static final BlockPos ALTERNATOR = new BlockPos(0, 1, 4);
    private static final BlockPos LOAD = new BlockPos(0, 1, 7);
    private static final double BATTERY_V = 12.6;

    private static boolean skip(GameTestHelper helper, String test) {
        if (PowerGridCompat.isLoaded()) {
            return false;
        }
        LOGGER.info("{} skipped: Create: Power Grid not installed", test);
        helper.succeed();
        return true;
    }

    private static void placeAlternator(GameTestHelper helper) {
        helper.setBlock(ALTERNATOR, IEBlocks.ALTERNATOR.get().defaultBlockState().setValue(AlternatorBlock.FACING, Direction.SOUTH));
    }

    private static EngineControllerBlockEntity engineDrivingAlternator(GameTestHelper helper) {
        EngineControllerBlockEntity controller = EngineGameTests.buildAndForm(helper, h -> h.setBlock(RIGHT_PORT,
                IEBlocks.ENGINE_PORT.get().defaultBlockState().setValue(EnginePortBlock.MODE, EnginePortMode.POWER_OUTPUT)));
        EngineGameTests.fillFuel(helper, new FluidStack(IEFluids.GASOLINE.get(), 4000));
        EngineGameTests.charge(helper, 20_000);
        helper.setBlock(GEARBOX, IEBlocks.HIGH_SPEED_GEARBOX.get());
        helper.setBlock(SHAFT, IEBlocks.HIGH_SPEED_SHAFT.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        placeAlternator(helper);
        return controller;
    }

    private static void wire(GameTestHelper helper, BlockPos to) {
        wire(helper, to, "wire");
    }

    private static void wire(GameTestHelper helper, BlockPos to, String wireItem) {
        var level = helper.getLevel();
        helper.assertTrue(PowerGridTestSupport.wire(level, helper.absolutePos(to), 0, helper.absolutePos(ALTERNATOR), 0, wireItem), "could not wire +");
        helper.assertTrue(PowerGridTestSupport.wire(level, helper.absolutePos(to), 1, helper.absolutePos(ALTERNATOR), 1, wireItem), "could not wire -");
    }

    private static double[] readings(GameTestHelper helper) {
        double[] r = PowerGridTestSupport.alternator(helper.getLevel(), helper.absolutePos(ALTERNATOR));
        helper.assertTrue(r != null, "no alternator block entity");
        return r;
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 400)
    public static void engineDrivenAlternatorChargesABatteryAndTheLoadBrakesTheEngine(GameTestHelper helper) {
        if (skip(helper, "engineDrivenAlternatorChargesABatteryAndTheLoadBrakesTheEngine")) {
            return;
        }
        EngineControllerBlockEntity controller = engineDrivingAlternator(helper);
        // A 12.6 V creative voltage source stands in for a battery being charged (it sinks current like one).
        PowerGridTestSupport.placeCreativeVoltageSource(helper.getLevel(), helper.absolutePos(LOAD), (float) BATTERY_V);
        wire(helper, LOAD);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(controller.start() == EngineNotice.NONE, "start refused: " + controller.engine().notice());
            controller.engine().setThrottle(0.5);
        });
        helper.runAfterDelay(300, () -> {
            double[] r = readings(helper);
            double rpm = r[0];
            double amps = r[1];
            double volts = r[2];
            double loadW = r[3];
            double mechanicalW = r[4];
            double torque = r[5];
            String all = String.format(java.util.Locale.ROOT, "rpm %.0f, %.2f V, %.2f A, load %.1f W, shaft %.1f W / %.3f N·m",
                    rpm, volts, amps, loadW, mechanicalW, torque);
            LOGGER.info("Alternator charging a 12.6 V battery: {}; engine {} RPM, shaft torque {} N·m", all,
                    Math.round(controller.engine().rpm()), String.format(java.util.Locale.ROOT, "%.3f", controller.engine().shaftTorqueNm()));
            helper.assertTrue(rpm > AlternatorModel.REGULATION_RPM, "alternator too slow: " + all);
            // (14 − 12.6) V over the internal resistance (+ a few mΩ of wire): ≈ 30–42 A, ≈ 400–550 W into the battery.
            helper.assertTrue(r[6] == 1, "rectifier should conduct: " + all);
            helper.assertTrue(amps > 20 && amps < 45, "charging current: " + all);
            helper.assertTrue(volts > BATTERY_V && volts < AlternatorModel.NOMINAL_VOLTAGE, "terminal voltage: " + all);
            helper.assertTrue(Math.abs(loadW - volts * amps) < 0.02 * loadW + 1, "load power = V·I: " + all);
            // Energy: the shaft gives exactly E·I/η, and the engine really carries that torque.
            helper.assertTrue(Math.abs(torque * EngineUnits.rpmToRadPerSec(r[0]) - mechanicalW) < 0.05 * mechanicalW + 1,
                    "torque × ω ≠ mechanical power: " + all);
            double engineTorque = controller.engine().shaftTorqueNm();
            helper.assertTrue(Math.abs(engineTorque - (torque + AlternatorModel.FRICTION_NM)) < 0.3,
                    "engine shaft torque " + engineTorque + " vs alternator " + all);
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void standingAlternatorBlocksReverseCurrentFromABattery(GameTestHelper helper) {
        if (skip(helper, "standingAlternatorBlocksReverseCurrentFromABattery")) {
            return;
        }
        placeAlternator(helper);
        PowerGridTestSupport.placeCreativeVoltageSource(helper.getLevel(), helper.absolutePos(LOAD), 12.6F);
        wire(helper, LOAD);
        helper.runAfterDelay(60, () -> {
            double[] r = readings(helper);
            helper.assertTrue(r[0] == 0, "alternator was turned by the battery: " + r[0] + " RPM");
            helper.assertTrue(r[6] == 0, "rectifier conducting while standing");
            helper.assertTrue(Math.abs(r[1]) < 1e-3, "current flowed: " + r[1]);
            helper.assertTrue(Math.abs(r[2] - 12.6) < 0.2, "terminal voltage should be the battery's: " + r[2]);
            helper.succeed();
        });
    }

    /**
     * A dead short pulls the idling engine below its idle speed (the load reaches the crank). One alternator cannot
     * stall the I4: at most ≈ 2 kW of shaft power against several kW at idle (60–70 kW at full load); several
     * alternators or a weaker engine can.
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 600)
    public static void shortCircuitedAlternatorDragsAnIdlingEngineDown(GameTestHelper helper) {
        if (skip(helper, "shortCircuitedAlternatorDragsAnIdlingEngineDown")) {
            return;
        }
        EngineControllerBlockEntity controller = engineDrivingAlternator(helper);
        // 0 V source = a dead short across the terminals (≈ 120 A at idle).
        PowerGridTestSupport.placeCreativeVoltageSource(helper.getLevel(), helper.absolutePos(LOAD), 0F);
        wire(helper, LOAD, "iron_wire"); // copper (80 A) burns through on a short; iron carries 160 A
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(controller.start() == EngineNotice.NONE, "start refused: " + controller.engine().notice());
            controller.engine().setThrottle(0.0);
        });
        helper.runAfterDelay(300, () -> {
            double[] r = readings(helper);
            double idle = controller.engine().definition().idleRpm();
            double rpm = controller.engine().rpm();
            LOGGER.info("Short circuit at idle: engine {} RPM (idle {}), alternator {}", Math.round(rpm), idle, java.util.Arrays.toString(r));
            helper.assertTrue(r[1] > 80, "short-circuit current too low: " + java.util.Arrays.toString(r));
            helper.assertTrue(rpm < idle - 20, "engine not pulled below idle: " + rpm);
            helper.assertTrue(Math.abs(controller.engine().shaftTorqueNm() - (r[5] + AlternatorModel.FRICTION_NM)) < 0.5,
                    "engine torque " + controller.engine().shaftTorqueNm() + " vs alternator " + r[5]);
            helper.succeed();
        });
    }

    /** User report (Prerelease4): a light bulb on the alternator read 0 A. Normal (120 V) bulb on the 14 V alternator. */
    @GameTest(template = TEMPLATE, timeoutTicks = 400)
    public static void alternatorLightsALightBulb(GameTestHelper helper) {
        if (skip(helper, "alternatorLightsALightBulb")) {
            return;
        }
        EngineControllerBlockEntity controller = engineDrivingAlternator(helper);
        PowerGridTestSupport.placeLightFixture(helper.getLevel(), helper.absolutePos(LOAD), "light_bulb");
        wire(helper, LOAD);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(controller.start() == EngineNotice.NONE, "start refused: " + controller.engine().notice());
            controller.engine().setThrottle(0.5);
        });
        helper.runAfterDelay(300, () -> {
            double[] r = readings(helper);
            double filament = PowerGridTestSupport.filamentCurrent(helper.getLevel(), helper.absolutePos(LOAD));
            LOGGER.info("Light bulb on the alternator: alternator {}, filament current {} A", java.util.Arrays.toString(r), filament);
            helper.assertTrue(r[0] > AlternatorModel.REGULATION_RPM, "alternator not driven: " + java.util.Arrays.toString(r));
            helper.assertTrue(r[1] > 0.01, "no current into the bulb: alternator " + java.util.Arrays.toString(r) + ", filament " + filament);
            helper.succeed();
        });
    }
}
