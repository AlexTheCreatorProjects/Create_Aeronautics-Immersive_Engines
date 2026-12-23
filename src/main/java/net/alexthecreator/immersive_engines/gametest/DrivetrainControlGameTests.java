package net.alexthecreator.immersive_engines.gametest;

import com.simibubi.create.AllBlocks;
import net.alexthecreator.immersive_engines.simulation.gearbox.ClutchCoupling;
import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.IEBlocks;
import net.alexthecreator.immersive_engines.block.custom.EnginePortBlock;
import net.alexthecreator.immersive_engines.block.custom.EnginePortKind;
import net.alexthecreator.immersive_engines.block.entity.EnginePortBlockEntity;
import net.alexthecreator.immersive_engines.block.custom.EnginePortMode;
import net.alexthecreator.immersive_engines.block.entity.CreativeDynamometerBlockEntity;
import net.alexthecreator.immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.immersive_engines.block.entity.GearboxControllerBlockEntity;
import net.alexthecreator.immersive_engines.compat.computercraft.ComputerCraftCompat;
import net.alexthecreator.immersive_engines.simulation.engine.EngineNotice;
import net.alexthecreator.immersive_engines.simulation.engine.EngineState;
import net.alexthecreator.immersive_engines.fluid.IEFluids;
import net.alexthecreator.immersive_engines.simulation.gearbox.GearboxKind;
import net.alexthecreator.immersive_engines.simulation.gearbox.GearboxMath;
import net.alexthecreator.immersive_engines.multiblock.MultiblockFormation;
import net.alexthecreator.immersive_engines.multiblock.MultiblockMember;
import net.alexthecreator.immersive_engines.multiblock.StructureOrientation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Stage 7 in-world tests: gearboxes in a drivetrain, redstone control/output ports, recipe conditions, fuel tag and
 * the optional ComputerCraft peripheral. Engine as in {@link EngineGameTests} (controller (2,1,1) facing north; its
 * left port slot (3,1,2) faces east, its right port slot (1,1,2) faces west).
 */
@GameTestHolder(ImmersiveEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class DrivetrainControlGameTests {
    private static final String WIDE = "empty_11x5x9";
    private static final BlockPos RIGHT_PORT = new BlockPos(1, 1, 2);
    private static final BlockPos LEFT_PORT = new BlockPos(3, 1, 2);
    private static final BlockPos OUTSIDE_RIGHT_PORT = new BlockPos(0, 1, 2);
    private static final BlockPos OUTSIDE_LEFT_PORT = new BlockPos(4, 1, 2);
    private static final Direction GEARBOX_FACING = Direction.SOUTH;

    private static BlockState port(EnginePortMode mode) {
        return IEBlocks.ENGINE_PORT.get().defaultBlockState().setValue(EnginePortBlock.MODE, mode);
    }

    private static EngineControllerBlockEntity fueledEngine(GameTestHelper helper, java.util.function.Consumer<GameTestHelper> ports) {
        EngineControllerBlockEntity controller = EngineGameTests.buildAndForm(helper, ports);
        EngineGameTests.fillFuel(helper, new FluidStack(TestFuels.gasoline(), 4000));
        EngineGameTests.charge(helper, 20_000);
        return controller;
    }

    /** Builds and forms a gearbox whose controller is at {@code controller} facing south (input west, output east). */
    private static GearboxControllerBlockEntity buildGearbox(GameTestHelper helper, BlockPos controller, GearboxKind kind) {
        var block = kind == GearboxKind.MECHANICAL ? IEBlocks.MECHANICAL_GEARBOX_CONTROLLER : IEBlocks.ADVANCED_GEARBOX_CONTROLLER;
        var definition = kind == GearboxKind.MECHANICAL
                ? net.alexthecreator.immersive_engines.multiblock.IEMultiblocks.MECHANICAL_GEARBOX
                : net.alexthecreator.immersive_engines.multiblock.IEMultiblocks.ADVANCED_GEARBOX;
        helper.setBlock(controller, block.get().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, GEARBOX_FACING));
        for (MultiblockMember member : definition.members()) {
            BlockState state = member.block() == IEBlocks.ENGINE_PORT.get()
                    ? port(EnginePortMode.FUEL_INPUT) // gearbox ports connect in any mode
                    : member.stateFor(GEARBOX_FACING);
            helper.setBlock(StructureOrientation.toWorld(controller, GEARBOX_FACING, member.offset()), state);
        }
        MultiblockFormation.tryForm(helper.getLevel(), helper.absolutePos(controller), definition);
        return helper.getBlockEntity(controller);
    }

    /** Kind stored in the port block entity at an absolute position. */
    private static EnginePortKind portKind(GameTestHelper helper, BlockPos absolute) {
        return helper.getLevel().getBlockEntity(absolute) instanceof EnginePortBlockEntity port ? port.kind() : null;
    }

    private static CreativeDynamometerBlockEntity dyno(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, IEBlocks.CREATIVE_DYNAMOMETER.get());
        return helper.getBlockEntity(pos);
    }

    /** Engine → left port → shaft (4,1,2) → gearbox input (5,1,2) … output → dynamometer. */
    private static EngineControllerBlockEntity engineIntoGearbox(GameTestHelper helper) {
        EngineControllerBlockEntity engine = fueledEngine(helper, h -> h.setBlock(LEFT_PORT, port(EnginePortMode.POWER_OUTPUT)));
        helper.setBlock(OUTSIDE_LEFT_PORT, IEBlocks.HIGH_SPEED_SHAFT.get().defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        return engine;
    }

    @GameTest(template = WIDE, timeoutTicks = 500)
    public static void mechanicalGearboxReducesToTheTargetAndConservesTheRelation(GameTestHelper helper) {
        EngineControllerBlockEntity engine = engineIntoGearbox(helper);
        GearboxControllerBlockEntity gearbox = buildGearbox(helper, new BlockPos(7, 1, 3), GearboxKind.MECHANICAL);
        helper.assertTrue(gearbox.isFormed(), "gearbox did not form");
        helper.assertTrue(gearbox.inputPos().equals(helper.absolutePos(new BlockPos(5, 1, 2))), "input at " + gearbox.inputPos());
        helper.assertTrue(helper.getBlockState(new BlockPos(9, 1, 2)).is(IEBlocks.ENGINE_PORT.get())
                && MultiblockFormation.isFormed(helper.getBlockState(new BlockPos(9, 1, 2))), "output port not formed at (9,1,2)");
        CreativeDynamometerBlockEntity dyno = dyno(helper, new BlockPos(10, 1, 2));
        dyno.setBrakeNm(15); // a load: after a downshift the output freewheels and must slow down by itself
        gearbox.setTargetRpm(1000);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(engine.start() == EngineNotice.NONE, "start refused: " + engine.engine().notice());
            engine.engine().setThrottle(0.4);
        });
        // From tick 350, at the first tick the output has caught up (right after a shift it trails the new ratio briefly).
        helper.runAfterDelay(350, () -> helper.succeedWhen(() -> {
            helper.assertTrue(engine.engine().state() == EngineState.RUNNING, "state " + engine.engine().state());
            double ratio = gearbox.ratio();
            helper.assertTrue(ratio < 1.0, "expected a reduction, ratio " + ratio);
            helper.assertTrue(Math.abs(gearbox.inputRpm() - engine.engine().rpm()) < 1e-6, "input not at engine speed");
            helper.assertTrue(gearbox.clutchState() == ClutchCoupling.State.LOCKED, "clutch " + gearbox.clutchState() + ": ratio " + ratio
                    + ", input " + gearbox.inputRpm() + ", output " + gearbox.outputRpm() + ", dyno " + dyno.rpm()
                    + ", torque " + gearbox.clutchTorqueOutNm() + ", engine " + engine.engine().rpm());
            helper.assertTrue(Math.abs(dyno.rpm() - ratio * engine.engine().rpm()) < 0.01 * dyno.rpm() + 5,
                    "output " + dyno.rpm() + " != ratio × engine " + ratio * engine.engine().rpm());
            helper.assertTrue(Math.abs(dyno.rpm() - 1000) < 150, "output far from the 1000 RPM target: " + dyno.rpm());
            helper.assertTrue(gearbox.lossW() > 0, "a meshing gearbox must lose some power");
        }));
    }

    @GameTest(template = WIDE, timeoutTicks = 500)
    public static void advancedGearboxTracksTheTargetClosely(GameTestHelper helper) {
        EngineControllerBlockEntity engine = engineIntoGearbox(helper);
        GearboxControllerBlockEntity gearbox = buildGearbox(helper, new BlockPos(6, 1, 3), GearboxKind.ADVANCED);
        helper.assertTrue(gearbox.isFormed(), "CVT did not form");
        CreativeDynamometerBlockEntity dyno = dyno(helper, new BlockPos(8, 1, 2));
        dyno.setBrakeNm(15);
        gearbox.setTargetRpm(1500);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(engine.start() == EngineNotice.NONE, "start refused: " + engine.engine().notice());
            engine.engine().setThrottle(0.4);
        });
        helper.runAfterDelay(400, () -> {
            helper.assertTrue(Math.abs(dyno.rpm() - gearbox.ratio() * engine.engine().rpm()) < 0.01 * dyno.rpm() + 5, "output != ratio × input");
            helper.assertTrue(Math.abs(dyno.rpm() - 1500) < 1500 * 0.03, "CVT output not within 3 % of 1500: " + dyno.rpm());
            helper.succeed();
        });
    }

    @GameTest(template = WIDE, timeoutTicks = 500)
    public static void advancedGearboxDoesNotOvershootWhenTheEngineRevsUp(GameTestHelper helper) {
        // At idle the CVT already moves to a high ratio (target / idle); a sudden full throttle must not push the output
        // far past the target (user report: CVT jumped ~2000 RPM over the setting and damaged a propeller).
        EngineControllerBlockEntity engine = engineIntoGearbox(helper);
        GearboxControllerBlockEntity gearbox = buildGearbox(helper, new BlockPos(6, 1, 3), GearboxKind.ADVANCED);
        CreativeDynamometerBlockEntity dyno = dyno(helper, new BlockPos(8, 1, 2));
        dyno.setBrakeNm(10);
        gearbox.setTargetRpm(2500); // reachable at full throttle (limiter ≈ 6400 RPM × CVT min 0.25 = 1600 is the floor)
        double[] max = {0};
        helper.onEachTick(() -> max[0] = Math.max(max[0], dyno.rpm()));
        helper.runAfterDelay(2, () -> helper.assertTrue(engine.start() == EngineNotice.NONE, "start refused"));
        helper.runAfterDelay(150, () -> engine.engine().setThrottle(1.0));
        helper.runAfterDelay(450, () -> {
            helper.assertTrue(max[0] <= GearboxMath.OVERSPEED_GUARD * 2500 + 50, "output peaked at " + max[0]);
            helper.assertTrue(Math.abs(dyno.rpm() - 2500) < 2500 * 0.05, "settles near the target: " + dyno.rpm());
            helper.succeed();
        });
    }

    @GameTest(template = WIDE, timeoutTicks = 500)
    public static void advancedGearboxHoldsATargetBelowItsRatioRange(GameTestHelper helper) {
        // User report 7.2: target 1000 at full throttle is below the CVT range (≈ 5000+ RPM × 0.25), and the output swung
        // between ≈ 1100 and 1300. The clutch now governs: it slips to hold the target.
        EngineControllerBlockEntity engine = engineIntoGearbox(helper);
        GearboxControllerBlockEntity gearbox = buildGearbox(helper, new BlockPos(6, 1, 3), GearboxKind.ADVANCED);
        CreativeDynamometerBlockEntity dyno = dyno(helper, new BlockPos(8, 1, 2));
        dyno.setBrakeNm(10);
        gearbox.setTargetRpm(1000);
        double[] range = {0, Double.MAX_VALUE, 0}; // overall max, settled min, settled max
        helper.onEachTick(() -> {
            range[0] = Math.max(range[0], dyno.rpm());
            if (helper.getTick() >= 300) {
                range[1] = Math.min(range[1], dyno.rpm());
                range[2] = Math.max(range[2], dyno.rpm());
            }
        });
        helper.runAfterDelay(2, () -> helper.assertTrue(engine.start() == EngineNotice.NONE, "start refused"));
        helper.runAfterDelay(150, () -> engine.engine().setThrottle(1.0));
        helper.runAfterDelay(450, () -> {
            helper.assertTrue(engine.engine().rpm() * GearboxMath.CVT_MIN_RATIO > 1100,
                    "test premise: the ratio range alone would overdrive (engine " + engine.engine().rpm() + ")");
            helper.assertTrue(range[0] <= 1000 * 1.05, "output peaked at " + range[0]);
            helper.assertTrue(range[1] >= 950 && range[2] <= 1050, "not held at 1000: " + range[1] + " .. " + range[2]);
            helper.succeed();
        });
    }

    @GameTest(template = WIDE, timeoutTicks = 200)
    public static void breakingAGearboxCasingUnformsTheGearboxAndRestoresAndesiteCasings(GameTestHelper helper) {
        engineIntoGearbox(helper);
        GearboxControllerBlockEntity gearbox = buildGearbox(helper, new BlockPos(7, 1, 3), GearboxKind.MECHANICAL);
        helper.assertTrue(helper.getBlockState(new BlockPos(7, 2, 2)).is(IEBlocks.MULTIBLOCK_PART.get()), "casing not turned into a part on formation");
        helper.assertTrue(portKind(helper, gearbox.inputPos()) == EnginePortKind.GEARBOX_INPUT, "input port kind " + portKind(helper, gearbox.inputPos()));
        helper.assertTrue(portKind(helper, gearbox.outputPos()) == EnginePortKind.GEARBOX_OUTPUT, "output port kind " + portKind(helper, gearbox.outputPos()));
        helper.assertTrue(helper.getLevel().getBlockState(gearbox.outputPos()).getValue(EnginePortBlock.GEARBOX),
                "formed gearbox port without the gearbox flag (casings would not join it)");
        helper.runAfterDelay(5, () -> helper.destroyBlock(new BlockPos(7, 2, 2)));
        helper.runAfterDelay(8, () -> { // a part reports its removal: no periodic check needed
            helper.assertFalse(gearbox.isFormed(), "gearbox still formed after losing a casing");
            helper.assertFalse(MultiblockFormation.isFormed(helper.getBlockState(new BlockPos(9, 1, 2))), "output port still formed");
            helper.assertTrue(portKind(helper, gearbox.outputPos()) == EnginePortKind.ENGINE, "released port kind not reset");
            helper.assertFalse(helper.getLevel().getBlockState(gearbox.outputPos()).getValue(EnginePortBlock.GEARBOX), "released port keeps the gearbox flag");
            helper.assertTrue(helper.getBlockState(new BlockPos(7, 0, 2)).is(AllBlocks.ANDESITE_CASING.get()),
                    "released casing not turned back into Andesite Casing: " + helper.getBlockState(new BlockPos(7, 0, 2)));
            helper.succeed();
        });
    }

    @GameTest(template = WIDE, timeoutTicks = 100)
    public static void portModeOnlySwitchesOnAnAssembledEngine(GameTestHelper helper) {
        GearboxControllerBlockEntity gearbox = buildGearbox(helper, new BlockPos(7, 1, 3), GearboxKind.MECHANICAL);
        helper.setBlock(new BlockPos(10, 1, 7), port(EnginePortMode.POWER_OUTPUT));
        var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        helper.useBlock(new BlockPos(10, 1, 7), player);
        helper.assertTrue(helper.getBlockState(new BlockPos(10, 1, 7)).getValue(EnginePortBlock.MODE) == EnginePortMode.POWER_OUTPUT,
                "loose port changed mode");
        helper.useBlock(new BlockPos(9, 1, 2), player);
        helper.assertTrue(helper.getBlockState(new BlockPos(9, 1, 2)).getValue(EnginePortBlock.MODE) == EnginePortMode.FUEL_INPUT,
                "gearbox port changed mode");
        helper.assertTrue(gearbox.isFormed(), "gearbox unformed by the click");
        EngineControllerBlockEntity engine = EngineGameTests.buildAndForm(helper, h -> h.setBlock(LEFT_PORT, port(EnginePortMode.POWER_OUTPUT)));
        helper.assertTrue(engine.isFormed(), "engine did not form");
        // 12.7.1: right-click opens the mode screen; its buttons apply the mode through applyMode (server checks)
        helper.useBlock(LEFT_PORT, player);
        helper.assertTrue(helper.getBlockState(LEFT_PORT).getValue(EnginePortBlock.MODE) == EnginePortMode.POWER_OUTPUT,
                "a plain right-click changed the mode");
        helper.assertFalse(EnginePortBlock.applyMode(helper.getLevel(), helper.absolutePos(new BlockPos(10, 1, 7)), player, EnginePortMode.FUEL_INPUT),
                "loose port accepted a mode");
        helper.assertFalse(EnginePortBlock.applyMode(helper.getLevel(), helper.absolutePos(new BlockPos(9, 1, 2)), player, EnginePortMode.POWER_OUTPUT),
                "gearbox port accepted a mode");
        helper.assertTrue(EnginePortBlock.applyMode(helper.getLevel(), helper.absolutePos(LEFT_PORT), player, EnginePortMode.FUEL_INPUT)
                && helper.getBlockState(LEFT_PORT).getValue(EnginePortBlock.MODE) == EnginePortMode.FUEL_INPUT,
                "assembled engine port did not change mode");
        helper.succeed();
    }

    @GameTest(template = WIDE, timeoutTicks = 900)
    public static void clutchStaysOpenAtIdleAndFreewheelsWhenTheEngineStops(GameTestHelper helper) {
        EngineControllerBlockEntity engine = engineIntoGearbox(helper);
        GearboxControllerBlockEntity gearbox = buildGearbox(helper, new BlockPos(7, 1, 3), GearboxKind.MECHANICAL);
        CreativeDynamometerBlockEntity dyno = dyno(helper, new BlockPos(10, 1, 2));
        gearbox.setTargetRpm(3000);
        helper.runAfterDelay(2, () -> helper.assertTrue(engine.start() == EngineNotice.NONE, "start refused"));
        helper.runAfterDelay(120, () -> {
            helper.assertTrue(engine.engine().state() == EngineState.RUNNING, "not running at idle");
            helper.assertTrue(gearbox.clutchState() == ClutchCoupling.State.OPEN, "clutch engaged at idle");
            helper.assertTrue(dyno.rpm() == 0, "output driven at idle: " + dyno.rpm());
            engine.engine().setThrottle(0.6);
        });
        helper.runAfterDelay(400, () -> {
            helper.assertTrue(engine.engine().state() == EngineState.RUNNING, "engine stalled taking up the load");
            helper.assertTrue(dyno.rpm() > 1000, "output not driven: " + dyno.rpm());
            engine.engine().requestStop();
        });
        helper.runAfterDelay(760, () -> { // the I4 alone coasts down in ≈ 12 s
            helper.assertTrue(engine.engine().state() == EngineState.STOPPED, "engine kept turning by the output: " + engine.engine().rpm());
            helper.assertTrue(dyno.rpm() > 100, "output should freewheel on: " + dyno.rpm());
            helper.assertTrue(gearbox.clutchState() == ClutchCoupling.State.OPEN, "clutch " + gearbox.clutchState());
            helper.succeed();
        });
    }

    @GameTest(timeoutTicks = 300, template = "empty_5x5x9")
    public static void redstoneStartStopIsEdgeTriggered(GameTestHelper helper) {
        EngineControllerBlockEntity engine = fueledEngine(helper, h -> h.setBlock(RIGHT_PORT, port(EnginePortMode.REDSTONE_START_STOP)));
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(engine.engine().state() == EngineState.STOPPED, "started without a signal");
            helper.setBlock(OUTSIDE_RIGHT_PORT, Blocks.REDSTONE_BLOCK);
        });
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(engine.engine().state() == EngineState.RUNNING, "rising edge did not start: " + engine.engine().state());
            engine.engine().requestStop(); // a steady signal must not restart it
        });
        helper.runAfterDelay(160, () -> {
            helper.assertTrue(engine.engine().state() != EngineState.RUNNING && engine.engine().state() != EngineState.CRANKING,
                    "steady signal restarted the engine: " + engine.engine().state());
            helper.succeed();
        });
    }

    /** Prerelease12.2: a control port takes redstone from any side, here from below. */
    @GameTest(timeoutTicks = 100, template = "empty_5x5x9")
    public static void redstoneControlPortTakesSignalsFromAnySide(GameTestHelper helper) {
        EngineControllerBlockEntity engine = fueledEngine(helper, h -> h.setBlock(LEFT_PORT, port(EnginePortMode.REDSTONE_THROTTLE)));
        helper.setBlock(LEFT_PORT.below(), Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(engine.isThrottleRedstoneControlled(), "signal from below ignored");
            helper.assertTrue(engine.engine().throttle() == 1.0, "throttle " + engine.engine().throttle());
            helper.succeed();
        });
    }

    @GameTest(timeoutTicks = 100, template = "empty_5x5x9")
    public static void redstoneThrottleOwnsTheThrottle(GameTestHelper helper) {
        EngineControllerBlockEntity engine = fueledEngine(helper, h -> h.setBlock(LEFT_PORT, port(EnginePortMode.REDSTONE_THROTTLE)));
        helper.setBlock(OUTSIDE_LEFT_PORT, Blocks.REDSTONE_BLOCK);
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(engine.engine().throttle() == 1.0, "throttle " + engine.engine().throttle());
            helper.assertTrue(engine.isThrottleRedstoneControlled(), "not redstone controlled");
            helper.assertFalse(engine.setThrottleCommand(0.2), "GUI/computer throttle accepted while redstone owns it");
            helper.setBlock(OUTSIDE_LEFT_PORT, Blocks.AIR);
        });
        helper.runAfterDelay(6, () -> {
            helper.assertTrue(engine.engine().throttle() == 0.0, "throttle did not follow signal 0");
            helper.succeed();
        });
    }

    @GameTest(timeoutTicks = 300, template = "empty_5x5x9")
    public static void redstoneOutputReportsRunning(GameTestHelper helper) {
        EngineControllerBlockEntity engine = fueledEngine(helper, h -> h.setBlock(RIGHT_PORT, port(EnginePortMode.REDSTONE_OUTPUT_RUNNING)));
        helper.runAfterDelay(2, () -> helper.assertTrue(engine.start() == EngineNotice.NONE, "start refused"));
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(engine.engine().state() == EngineState.RUNNING, "not running");
            helper.assertTrue(helper.getBlockState(RIGHT_PORT).getValue(EnginePortBlock.POWER) == 15, "port not powered");
            helper.assertTrue(helper.getLevel().getSignal(helper.absolutePos(RIGHT_PORT), Direction.WEST) == 15,
                    "neighbour west of the port does not see 15");
            helper.assertTrue(engine.isFormed(), "a POWER change must not unform the engine");
            engine.engine().requestStop();
        });
        helper.runAfterDelay(250, () -> {
            helper.assertTrue(helper.getBlockState(RIGHT_PORT).getValue(EnginePortBlock.POWER) == 0, "still powered after stopping");
            helper.succeed();
        });
    }

    @GameTest(template = "empty_5x5x9")
    public static void configuredRecipesAreLoaded(GameTestHelper helper) {
        var recipes = helper.getLevel().getRecipeManager();
        for (String id : new String[]{"drivetrain_analyzer", "mechanical_gearbox_controller", "advanced_gearbox_controller"}) {
            helper.assertTrue(recipes.byKey(ResourceLocation.fromNamespaceAndPath(ImmersiveEngines.MOD_ID, id)).isPresent(),
                    "recipe missing (enabled by default): " + id);
        }
        helper.succeed();
    }

    @GameTest(template = "empty_5x5x9")
    public static void anyGasolineTaggedFluidIsAccepted(GameTestHelper helper) {
        EngineGameTests.buildAndForm(helper);
        // the flowing variant is a second fluid in the gasoline tag: accepted because the tank checks the tag, not one fluid
        var gasoline = TestFuels.gasoline();
        helper.assertTrue(gasoline instanceof net.minecraft.world.level.material.FlowingFluid, "test fuel has no flowing variant");
        var flowing = ((net.minecraft.world.level.material.FlowingFluid) gasoline).getFlowing();
        helper.assertTrue(EngineGameTests.fillFuel(helper, new FluidStack(flowing, 300)) == 300,
                "second tagged fluid rejected");
        helper.succeed();
    }

    @GameTest(template = "empty_5x5x9")
    public static void computerCraftPeripheralsWhenPresent(GameTestHelper helper) {
        if (!ModList.get().isLoaded(ComputerCraftCompat.MOD_ID)) {
            helper.succeed(); // optional integration absent: nothing to test, the mod must simply load
            return;
        }
        EngineGameTests.buildAndForm(helper);
        String type = ComputerCraftCompat.peripheralType(helper.getLevel(), helper.absolutePos(EngineGameTests.CONTROLLER));
        helper.assertTrue("ie_engine".equals(type), "engine peripheral: " + type);
        // Stage 11.2: propellers and clutches (placed above the engine, away from it).
        String[][] expected = {{"0", "ie_clutch"}, {"2", "ie_automatic_clutch"}, {"4", "ie_propeller"}};
        helper.setBlock(new BlockPos(0, 4, 0), IEBlocks.HIGH_SPEED_CLUTCH.get());
        helper.setBlock(new BlockPos(2, 4, 0), IEBlocks.HIGH_SPEED_AUTOMATIC_CLUTCH.get());
        helper.setBlock(new BlockPos(4, 4, 0), IEBlocks.HIGH_SPEED_LARGE_PROPELLER.get());
        for (String[] e : expected) {
            String t = ComputerCraftCompat.peripheralType(helper.getLevel(), helper.absolutePos(new BlockPos(Integer.parseInt(e[0]), 4, 0)));
            helper.assertTrue(e[1].equals(t), e[1] + " peripheral: " + t);
        }
        helper.succeed();
    }

    // ---------------------------------------------------------------- gearbox chains (user report 2026-12-06)

    /** Largest tick-to-tick change of {@code rpm} over the sample window, RPM. */
    private static final class Swing {
        double previous = Double.NaN;
        double max;
        double min = Double.MAX_VALUE;
        double maxValue;

        void sample(double rpm) {
            if (!Double.isNaN(previous)) {
                max = Math.max(max, Math.abs(rpm - previous));
            }
            previous = rpm;
            min = Math.min(min, rpm);
            maxValue = Math.max(maxValue, rpm);
        }

        @Override
        public String toString() {
            return String.format(java.util.Locale.ROOT, "range %.0f..%.0f, max step %.1f", min, maxValue, max);
        }
    }

    /**
     * Engine → advanced gearbox A → advanced gearbox B (A's output port touches B's input port, so the network between
     * them is only the two gearbox shafts, ≈ 0.07 kg·m²) → dynamometer. Steady running must give steady speeds on
     * every network (no tick-to-tick flicker), with B's output near its 1500 RPM target.
     */
    // Chained gearboxes. User report: "at 1500 rpm input to the giga, every component in the network starts flashing
    // numbers" with two daisy-chained gearboxes.

    @GameTest(template = WIDE, timeoutTicks = 800)
    public static void chainedGearboxesRunSmoothlyIntoADynamometer(GameTestHelper helper) {
        chainedGearboxes(helper, "dynamometer", h -> {
            CreativeDynamometerBlockEntity dyno = dyno(h, new BlockPos(10, 1, 2));
            dyno.setBrakeNm(20);
            return dyno::rpm;
        });
    }

    @GameTest(template = WIDE, timeoutTicks = 800)
    public static void chainedGearboxesRunSmoothlyIntoALargePropeller(GameTestHelper helper) {
        chainedGearboxes(helper, "large propeller", h -> {
            h.setBlock(new BlockPos(10, 1, 2), IEBlocks.HIGH_SPEED_LARGE_PROPELLER.get().defaultBlockState()
                    .setValue(net.alexthecreator.immersive_engines.block.custom.FacingBlock.FACING, Direction.EAST));
            net.alexthecreator.immersive_engines.compat.sable.HighSpeedLargePropellerBlockEntity p = h.getBlockEntity(new BlockPos(10, 1, 2));
            return () -> p.rotor().rpm();
        });
    }

    @GameTest(template = WIDE, timeoutTicks = 800)
    public static void chainedGearboxesRunSmoothlyIntoAGiganticPropellerHub(GameTestHelper helper) {
        chainedGearboxes(helper, "gigantic hub", h -> {
            h.setBlock(new BlockPos(10, 1, 2), IEBlocks.GIGANTIC_PROPELLER_CONTROLLER.get().defaultBlockState()
                    .setValue(net.alexthecreator.immersive_engines.block.custom.FacingBlock.FACING, Direction.EAST));
            net.alexthecreator.immersive_engines.compat.sable.GiganticPropellerBlockEntity p = h.getBlockEntity(new BlockPos(10, 1, 2));
            return () -> p.rotor().rpm();
        });
    }

    private static void chainedGearboxes(GameTestHelper helper, String loadName,
                                         java.util.function.Function<GameTestHelper, java.util.function.DoubleSupplier> load) {
        EngineControllerBlockEntity engine = fueledEngine(helper, h -> h.setBlock(LEFT_PORT, port(EnginePortMode.POWER_OUTPUT)));
        GearboxControllerBlockEntity a = buildGearbox(helper, new BlockPos(5, 1, 3), GearboxKind.ADVANCED);
        GearboxControllerBlockEntity b = buildGearbox(helper, new BlockPos(8, 1, 3), GearboxKind.ADVANCED);
        helper.assertTrue(a.isFormed() && b.isFormed(), "gearboxes formed");
        java.util.function.DoubleSupplier loadRpm = load.apply(helper);
        a.setTargetRpm(3000);
        b.setTargetRpm(1500);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(engine.start() == EngineNotice.NONE, "start refused: " + engine.engine().notice());
        });
        // Slow throttle ramp from idle (0 -> 0.6 over 600 ticks), measured while the engine revs through ≈ 2500-5000 RPM:
        // A's CVT keeps stepping its ratio down, which made the light network between the gearboxes flip by 50-100 RPM every
        // tick before the fix.
        for (int t = 150; t < 750; t++) {
            double throttle = 0.6 * (t - 150) / 600.0;
            helper.runAfterDelay(t, () -> engine.engine().setThrottle(throttle));
        }
        Swing engineSwing = new Swing(), middle = new Swing(), output = new Swing();
        for (int t = 470; t < 670; t++) {
            helper.runAfterDelay(t, () -> {
                engineSwing.sample(engine.engine().rpm());
                middle.sample(a.outputRpm());
                output.sample(loadRpm.getAsDouble());
            });
        }
        helper.runAfterDelay(670, () -> {
            String info = loadName + ": engine " + engineSwing + "; middle " + middle + "; output " + output
                    + "; A " + a.clutchState() + " r=" + a.ratio() + ", B " + b.clutchState() + " r=" + b.ratio();
            ImmersiveEngines.LOGGER.info("Gearbox chain: {}", info);
            helper.assertTrue(engine.engine().state() == EngineState.RUNNING, "engine " + engine.engine().state());
            helper.assertTrue(middle.max < 25 && output.max < 25 && engineSwing.max < 25, "flicker: " + info);
            helper.assertTrue(Math.abs(loadRpm.getAsDouble() - 1500) < 150, "output far from 1500: " + info);
            helper.succeed();
        });
    }

    /**
     * A gearbox with nothing on its output: the output shaft follows ratio × input, and once the engine stops it coasts
     * to rest by itself (it used to keep its last speed forever: no drag on a free output).
     */
    @GameTest(template = WIDE, timeoutTicks = 900)
    public static void gearboxOutputWithoutLoadFollowsTheInput(GameTestHelper helper) {
        EngineControllerBlockEntity engine = engineIntoGearbox(helper);
        GearboxControllerBlockEntity gearbox = buildGearbox(helper, new BlockPos(6, 1, 3), GearboxKind.ADVANCED);
        helper.assertTrue(gearbox.inputPos().equals(helper.absolutePos(new BlockPos(5, 1, 2))), "input next to the shaft");
        gearbox.setTargetRpm(2000);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(engine.start() == EngineNotice.NONE, "start refused: " + engine.engine().notice());
            engine.engine().setThrottle(0.3);
        });
        Swing output = new Swing();
        for (int t = 350; t < 400; t++) {
            helper.runAfterDelay(t, () -> output.sample(gearbox.outputRpm()));
        }
        helper.runAfterDelay(400, () -> {
            String info = "input " + Math.round(gearbox.inputRpm()) + ", ratio " + gearbox.ratio() + ", output " + output
                    + ", clutch " + gearbox.clutchState();
            ImmersiveEngines.LOGGER.info("Gearbox without load: {}", info);
            helper.assertTrue(gearbox.outputRpm() > 1000, "output not turning: " + info);
            helper.assertTrue(Math.abs(gearbox.outputRpm() - Math.min(2000, gearbox.ratio() * gearbox.inputRpm())) < 100, info);
            helper.assertTrue(output.max < 25, "flicker: " + info);
            helper.succeed();
        });
    }

}
