package net.alexthecreator.immersive_engines.gametest;

import com.mojang.logging.LogUtils;
import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.IEBlocks;
import net.alexthecreator.immersive_engines.block.custom.EnginePortBlock;
import net.alexthecreator.immersive_engines.block.custom.EnginePortMode;
import net.alexthecreator.immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.immersive_engines.compat.powergrid.PowerGridCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;

/**
 * Create: Power Grid on the Engine Port (Prerelease3 / 3.1 / 3.2), with real Power Grid blocks: Device Connector looked
 * up by id; Creative Voltage Source and copper wires through compat/powergrid/PowerGridTestSupport (this class must not
 * reference Power Grid types). Without Power Grid (-Pie_powergrid_runtime=false) each test logs "skipped" and passes;
 * the plain-FE path is covered by the existing engine/network tests.
 */
@GameTestHolder(ImmersiveEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class PowerGridGameTests {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String TEMPLATE = "empty_5x5x9";
    /** Same slots as NetworkGameTests: the left port's outer face points EAST into empty space. */
    private static final BlockPos PORT = new BlockPos(3, 1, 2);
    private static final BlockPos OUTSIDE = new BlockPos(4, 1, 2);

    private static boolean skip(GameTestHelper helper, String test) {
        if (PowerGridCompat.isLoaded()) {
            return false;
        }
        LOGGER.info("{} skipped: Create: Power Grid not installed", test);
        helper.succeed();
        return true;
    }

    private static BlockState port(EnginePortMode mode) {
        return IEBlocks.ENGINE_PORT.get().defaultBlockState().setValue(EnginePortBlock.MODE, mode);
    }

    /** Power Grid's Device Connector placed against {@code towards} (its FACING points at the supporting block). */
    private static BlockState connector(Direction towards) {
        Block block = BuiltInRegistries.BLOCK.get(PowerGridCompat.DEVICE_CONNECTOR);
        BlockState state = block.defaultBlockState();
        if (!(state.getBlock().getStateDefinition().getProperty("facing") instanceof DirectionProperty facing)) {
            throw new IllegalStateException("device connector has no facing property: " + state);
        }
        return state.setValue(facing, towards);
    }

    private static IEnergyStorage energyFromOutside(GameTestHelper helper) {
        return helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, helper.absolutePos(PORT), Direction.EAST);
    }

    private static final BlockPos SOURCE = new BlockPos(4, 1, 5);

    private static net.minecraft.server.level.ServerLevel level(GameTestHelper helper) {
        return helper.getLevel();
    }

    // ---------------------------------------------------------------- plain FE / Device Connector (default config)

    @GameTest(template = TEMPLATE)
    public static void plainFeAndTheDeviceConnectorAreRefusedByDefault(GameTestHelper helper) {
        if (skip(helper, "plainFeAndTheDeviceConnectorAreRefusedByDefault")) {
            return;
        }
        EngineGameTests.buildAndForm(helper, h -> h.setBlock(PORT, port(EnginePortMode.ENERGY_INPUT)));
        helper.assertTrue(energyFromOutside(helper) == null, "plain FE must not reach the starter buffer with Power Grid");
        helper.assertFalse(connector(Direction.WEST).canSurvive(level(helper), helper.absolutePos(OUTSIDE)),
                "Device Connector must not attach (it would bypass the 12 V circuit)");
        helper.succeed();
    }

    // ---------------------------------------------------------------- direct wiring (Prerelease3.1 / 3.2)

    /** Formed engine with an energy port, a Creative Voltage Source at {@code volts}, + to + and − to − wired. */
    private static EngineControllerBlockEntity wiredEngine(GameTestHelper helper, float volts) {
        EngineControllerBlockEntity controller = EngineGameTests.buildAndForm(helper, h -> h.setBlock(PORT, port(EnginePortMode.ENERGY_INPUT)));
        var level = level(helper);
        var port = helper.absolutePos(PORT);
        var source = helper.absolutePos(SOURCE);
        helper.assertTrue(net.alexthecreator.immersive_engines.compat.powergrid.PowerGridTestSupport.isWireablePort(level, port),
                "engine port is not the wireable Power Grid variant");
        helper.assertTrue(net.alexthecreator.immersive_engines.compat.powergrid.PowerGridTestSupport.hasTerminal(level, port, 0)
                && net.alexthecreator.immersive_engines.compat.powergrid.PowerGridTestSupport.hasTerminal(level, port, 1),
                "energy port offers no terminals");
        net.alexthecreator.immersive_engines.compat.powergrid.PowerGridTestSupport.placeCreativeVoltageSource(level, source, volts);
        helper.assertTrue(net.alexthecreator.immersive_engines.compat.powergrid.PowerGridTestSupport.wire(level, source, 0, port, 0), "could not wire + terminal");
        helper.assertTrue(net.alexthecreator.immersive_engines.compat.powergrid.PowerGridTestSupport.wire(level, source, 1, port, 1), "could not wire - terminal");
        return controller;
    }

    private static float temperature(GameTestHelper helper) {
        return net.alexthecreator.immersive_engines.compat.powergrid.PowerGridTestSupport.temperature(level(helper), helper.absolutePos(PORT));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public static void directlyWiredPortAt12VoltsChargesAtTheBalancedRate(GameTestHelper helper) {
        if (skip(helper, "directlyWiredPortAt12VoltsChargesAtTheBalancedRate")) {
            return;
        }
        EngineControllerBlockEntity controller = wiredEngine(helper, 12);
        helper.runAfterDelay(200, () -> {
            int stored = controller.energyStorage().getEnergyStored();
            // 7.5 FE/tick at 12 V: ≈ 1500 FE after 200 ticks, minus a few ticks until the wires/relay are up.
            helper.assertTrue(stored >= 1000 && stored <= 1500, "buffer at " + stored + " FE after 200 ticks");
            float t = temperature(helper);
            helper.assertTrue(Float.isNaN(t) || t < 60, "port too hot at rated voltage: " + t);
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void directlyWiredPortChargesJustAbovePullIn(GameTestHelper helper) {
        if (skip(helper, "directlyWiredPortChargesJustAbovePullIn")) {
            return;
        }
        EngineControllerBlockEntity controller = wiredEngine(helper, 9.5F);
        helper.succeedWhen(() -> helper.assertTrue(controller.energyStorage().getEnergyStored() > 100,
                "9.5 V: buffer at " + controller.energyStorage().getEnergyStored()));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void directlyWiredPortIgnoresTooLowVoltage(GameTestHelper helper) {
        if (skip(helper, "directlyWiredPortIgnoresTooLowVoltage")) {
            return;
        }
        EngineControllerBlockEntity controller = wiredEngine(helper, 6);
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(controller.energyStorage().getEnergyStored() == 0, "6 V charged the buffer");
            helper.assertTrue(Boolean.FALSE.equals(net.alexthecreator.immersive_engines.compat.powergrid.PowerGridTestSupport
                    .relayClosed(level(helper), helper.absolutePos(PORT))), "relay closed at 6 V");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 1200)
    public static void chargingAt24VoltsOverheatsAndDestroysThePort(GameTestHelper helper) {
        if (skip(helper, "chargingAt24VoltsOverheatsAndDestroysThePort")) {
            return;
        }
        wiredEngine(helper, 24);
        helper.succeedWhen(() -> helper.assertBlockNotPresent(IEBlocks.ENGINE_PORT.get(), PORT));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 600)
    public static void farTooHighVoltageDestroysAnIdlePortWithAFullBuffer(GameTestHelper helper) {
        if (skip(helper, "farTooHighVoltageDestroysAnIdlePortWithAFullBuffer")) {
            return;
        }
        EngineControllerBlockEntity controller = EngineGameTests.buildAndForm(helper, h -> h.setBlock(PORT, port(EnginePortMode.ENERGY_INPUT)));
        while (controller.energyStorage().receiveEnergy(1000, false) > 0) {
            // fill the buffer directly: the relay stays open, only the coil sees the voltage
        }
        var level = level(helper);
        var port = helper.absolutePos(PORT);
        var source = helper.absolutePos(SOURCE);
        net.alexthecreator.immersive_engines.compat.powergrid.PowerGridTestSupport.placeCreativeVoltageSource(level, source, 200);
        helper.assertTrue(net.alexthecreator.immersive_engines.compat.powergrid.PowerGridTestSupport.wire(level, source, 0, port, 0), "could not wire + terminal");
        helper.assertTrue(net.alexthecreator.immersive_engines.compat.powergrid.PowerGridTestSupport.wire(level, source, 1, port, 1), "could not wire - terminal");
        helper.succeedWhen(() -> helper.assertBlockNotPresent(IEBlocks.ENGINE_PORT.get(), PORT));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public static void kilovoltsDestroyThePortAtOnce(GameTestHelper helper) {
        if (skip(helper, "kilovoltsDestroyThePortAtOnce")) {
            return;
        }
        wiredEngine(helper, 1000);
        helper.succeedWhen(() -> helper.assertBlockNotPresent(IEBlocks.ENGINE_PORT.get(), PORT));
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void wiresAreDroppedWhenThePortLeavesEnergyMode(GameTestHelper helper) {
        if (skip(helper, "wiresAreDroppedWhenThePortLeavesEnergyMode")) {
            return;
        }
        wiredEngine(helper, 12);
        var level = level(helper);
        var port = helper.absolutePos(PORT);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(net.alexthecreator.immersive_engines.compat.powergrid.PowerGridTestSupport.connectionCount(level, port) > 0, "no wires attached");
            // Like the player's right-click on the port: a mode change with block updates.
            level.setBlock(port, level.getBlockState(port).setValue(EnginePortBlock.MODE, EnginePortMode.FUEL_INPUT), Block.UPDATE_ALL);
        });
        helper.runAfterDelay(15, () -> {
            helper.assertTrue(net.alexthecreator.immersive_engines.compat.powergrid.PowerGridTestSupport.connectionCount(level, port) == 0,
                    "wires still attached after leaving energy mode");
            helper.assertFalse(net.alexthecreator.immersive_engines.compat.powergrid.PowerGridTestSupport.hasTerminal(level, port, 0), "terminal still offered");
            helper.succeed();
        });
    }
}
