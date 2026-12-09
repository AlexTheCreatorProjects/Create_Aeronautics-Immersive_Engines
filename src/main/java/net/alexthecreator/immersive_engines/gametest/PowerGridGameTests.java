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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;

/**
 * Prerelease3: Create: Power Grid's own Device Connector on our Engine Port, using the real Power Grid block (looked up
 * by id, no compile dependency). Without Power Grid (-Pie_powergrid_runtime=false) each test logs "skipped" and passes
 * so the suite stays green; the plain-FE path is covered by the existing engine/network tests.
 *
 * <p>Electrical flow through wires is not covered: wires are made by item use on terminals and Power Grid's circuit
 * API is not referenced here — that part is a manual in-game check.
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

    @GameTest(template = TEMPLATE)
    public static void deviceConnectorAttachesToAnEnergyPortAndFeedsTheStarterBuffer(GameTestHelper helper) {
        if (skip(helper, "deviceConnectorAttachesToAnEnergyPortAndFeedsTheStarterBuffer")) {
            return;
        }
        EngineControllerBlockEntity controller = EngineGameTests.buildAndForm(helper, h -> h.setBlock(PORT, port(EnginePortMode.ENERGY_INPUT)));
        helper.assertTrue(controller.isFormed(), "engine did not form");

        // Default config (allowPlainFe = false): a non-connector neighbour (stands in for an FE cable) gets nothing.
        helper.setBlock(OUTSIDE, Blocks.STONE);
        helper.assertTrue(energyFromOutside(helper) == null, "plain FE neighbour must not get the starter buffer");
        helper.setBlock(OUTSIDE, Blocks.AIR); // a connector is placed into empty space

        BlockState connector = connector(Direction.WEST);
        helper.assertTrue(connector.canSurvive(helper.getLevel(), helper.absolutePos(OUTSIDE)),
                "Device Connector cannot stand on the energy port's outer face");
        helper.setBlock(OUTSIDE, connector);
        IEnergyStorage energy = energyFromOutside(helper);
        helper.assertTrue(energy != null && energy.canReceive(), "port offers no receiving FE storage to the connector");
        // The connector's bridge pushes with receiveEnergy on this same capability; it must land in the starter buffer.
        helper.assertTrue(energy.receiveEnergy(500, false) == 500, "energy not accepted");
        helper.assertTrue(controller.energyStorage().getEnergyStored() == 500, "energy did not reach the starter buffer");
        helper.assertTrue(energy.extractEnergy(500, false) == 0, "starter buffer must not give energy back");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void deviceConnectorDropsWhenThePortLeavesEnergyMode(GameTestHelper helper) {
        if (skip(helper, "deviceConnectorDropsWhenThePortLeavesEnergyMode")) {
            return;
        }
        EngineGameTests.buildAndForm(helper, h -> h.setBlock(PORT, port(EnginePortMode.ENERGY_INPUT)));
        helper.setBlock(OUTSIDE, connector(Direction.WEST));
        helper.assertTrue(PowerGridCompat.isDeviceConnector(helper.getBlockState(OUTSIDE)), "connector not placed");

        // Like the player's right-click on the port: a mode change with block updates.
        BlockState fuelMode = helper.getBlockState(PORT).setValue(EnginePortBlock.MODE, EnginePortMode.FUEL_INPUT);
        helper.getLevel().setBlock(helper.absolutePos(PORT), fuelMode, Block.UPDATE_ALL);
        Block connectorBlock = BuiltInRegistries.BLOCK.get(PowerGridCompat.DEVICE_CONNECTOR);
        helper.succeedWhen(() -> helper.assertBlockNotPresent(connectorBlock, OUTSIDE));
    }

    @GameTest(template = TEMPLATE)
    public static void deviceConnectorCannotAttachToOtherPortModesOrAnUnformedPort(GameTestHelper helper) {
        if (skip(helper, "deviceConnectorCannotAttachToOtherPortModesOrAnUnformedPort")) {
            return;
        }
        BlockState connector = connector(Direction.WEST);
        EngineGameTests.buildAndForm(helper, h -> h.setBlock(PORT, port(EnginePortMode.POWER_OUTPUT)));
        helper.assertFalse(connector.canSurvive(helper.getLevel(), helper.absolutePos(OUTSIDE)), "attached to a power-output port");

        helper.setBlock(PORT, port(EnginePortMode.ENERGY_INPUT)); // replacing the block unforms the engine
        helper.assertFalse(connector.canSurvive(helper.getLevel(), helper.absolutePos(OUTSIDE)), "attached to an unformed port");
        helper.succeed();
    }

    // ---------------------------------------------------------------- direct wiring (Prerelease3.1)

    private static final BlockPos SOURCE = new BlockPos(4, 1, 5);

    /** Formed engine with an energy port, a Creative Voltage Source at {@code volts}, + to + and − to − wired. */
    private static EngineControllerBlockEntity wiredEngine(GameTestHelper helper, float volts) {
        EngineControllerBlockEntity controller = EngineGameTests.buildAndForm(helper, h -> h.setBlock(PORT, port(EnginePortMode.ENERGY_INPUT)));
        var level = helper.getLevel();
        helper.assertTrue(net.alexthecreator.immersive_engines.compat.powergrid.PowerGridTestSupport.isWireablePort(level, helper.absolutePos(PORT)),
                "engine port is not the wireable Power Grid variant");
        helper.assertTrue(net.alexthecreator.immersive_engines.compat.powergrid.PowerGridTestSupport.hasTerminal(level, helper.absolutePos(PORT), 0)
                && net.alexthecreator.immersive_engines.compat.powergrid.PowerGridTestSupport.hasTerminal(level, helper.absolutePos(PORT), 1),
                "energy port offers no terminals");
        net.alexthecreator.immersive_engines.compat.powergrid.PowerGridTestSupport.placeCreativeVoltageSource(level, helper.absolutePos(SOURCE), volts);
        helper.assertTrue(net.alexthecreator.immersive_engines.compat.powergrid.PowerGridTestSupport.wire(level, helper.absolutePos(SOURCE), 0, helper.absolutePos(PORT), 0),
                "could not wire + terminal");
        helper.assertTrue(net.alexthecreator.immersive_engines.compat.powergrid.PowerGridTestSupport.wire(level, helper.absolutePos(SOURCE), 1, helper.absolutePos(PORT), 1),
                "could not wire - terminal");
        return controller;
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void directlyWiredPortAt12VoltsChargesTheStarterBuffer(GameTestHelper helper) {
        if (skip(helper, "directlyWiredPortAt12VoltsChargesTheStarterBuffer")) {
            return;
        }
        EngineControllerBlockEntity controller = wiredEngine(helper, 12);
        helper.succeedWhen(() -> {
            int stored = controller.energyStorage().getEnergyStored();
            helper.assertTrue(stored >= 10_000, "starter buffer only at " + stored + " FE");
            float t = net.alexthecreator.immersive_engines.compat.powergrid.PowerGridTestSupport.temperature(helper.getLevel(), helper.absolutePos(PORT));
            helper.assertTrue(Float.isNaN(t) || t < 100, "port too hot at rated voltage: " + t);
        });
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
                    .relayClosed(helper.getLevel(), helper.absolutePos(PORT))), "relay closed at 6 V");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public static void directlyWiredPortOverheatsAtFarTooHighVoltage(GameTestHelper helper) {
        if (skip(helper, "directlyWiredPortOverheatsAtFarTooHighVoltage")) {
            return;
        }
        wiredEngine(helper, 1000);
        helper.succeedWhen(() -> helper.assertBlockNotPresent(IEBlocks.ENGINE_PORT.get(), PORT));
    }
}
