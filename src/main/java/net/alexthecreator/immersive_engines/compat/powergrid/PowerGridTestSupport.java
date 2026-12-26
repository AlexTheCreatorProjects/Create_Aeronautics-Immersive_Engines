package net.alexthecreator.immersive_engines.compat.powergrid;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.patryk3211.powergrid.electricity.creative.CreativeSourceBlockEntity;
import org.patryk3211.powergrid.electricity.wire.BlockWireEndpoint;
import org.patryk3211.powergrid.electricity.wire.WireItem;
import java.util.Set;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import org.patryk3211.powergrid.electricity.base.ElectricBehaviour;
import org.patryk3211.powergrid.electricity.light.fixture.AbstractLightFixtureBlockEntity;
import org.patryk3211.powergrid.electricity.light.fixture.LightFixtureBlockEntity;
import org.patryk3211.powergrid.electricity.resistor.ResistorBlockEntity;

/**
 * GameTest helpers that need Power Grid classes. Call only when {@link PowerGridCompat#isLoaded()} (the GameTest class
 * itself must not reference Power Grid types, or it could not load without Power Grid).
 */
public final class PowerGridTestSupport {
    private PowerGridTestSupport() {
    }

    /** Places Power Grid's Creative Voltage Source (terminal 0 = +, 1 = −) and sets its voltage. */
    public static void placeCreativeVoltageSource(ServerLevel level, BlockPos pos, float volts) {
        Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(PowerGridCompat.MOD_ID, "creative_voltage_source"));
        level.setBlockAndUpdate(pos, block.defaultBlockState());
        if (!(level.getBlockEntity(pos) instanceof CreativeSourceBlockEntity source)) {
            throw new IllegalStateException("no creative source block entity at " + pos);
        }
        source.setValue(volts);
    }

    public static void setVoltage(ServerLevel level, BlockPos pos, float volts) {
        if (level.getBlockEntity(pos) instanceof CreativeSourceBlockEntity source) {
            source.setValue(volts);
        }
    }

    /** Runs a copper wire between two block terminals the way the wire item does (no player: nothing is consumed). */
    public static boolean wire(ServerLevel level, BlockPos a, int terminalA, BlockPos b, int terminalB) {
        return wire(level, a, terminalA, b, terminalB, "wire");
    }

    /** As above with another Power Grid wire item, e.g. "iron_wire" (heavy, 160 A). */
    public static boolean wire(ServerLevel level, BlockPos a, int terminalA, BlockPos b, int terminalB, String wireItem) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(PowerGridCompat.MOD_ID, wireItem)), 64);
        InteractionResult result = WireItem.connect(level, stack, null,
                new BlockWireEndpoint(a, terminalA), new BlockWireEndpoint(b, terminalB)).getResult();
        return result.consumesAction();
    }

    /** Relay state of a wireable port, or null if the block entity is not one. */
    public static Boolean relayClosed(ServerLevel level, BlockPos port) {
        return level.getBlockEntity(port) instanceof ElectricEnginePortBlockEntity electric ? electric.isRelayClosed() : null;
    }

    public static boolean isWireablePort(ServerLevel level, BlockPos port) {
        return level.getBlockEntity(port) instanceof ElectricEnginePortBlockEntity;
    }

    /** Whether the port at {@code port} currently offers terminal {@code index} (formed, energy mode). */
    public static boolean hasTerminal(ServerLevel level, BlockPos port, int index) {
        return level.getBlockEntity(port) instanceof ElectricEnginePortBlockEntity electric
                && electric.terminal(level.getBlockState(port), index) != null;
    }

    /** Number of wire endpoints attached to the port's terminals. */
    public static int connectionCount(ServerLevel level, BlockPos port) {
        if (level.getBlockEntity(port) instanceof ElectricEnginePortBlockEntity electric) {
            var behaviour = electric.getBehaviour(ElectricBehaviour.TYPE);
            return behaviour == null ? 0 : behaviour.getConnections().values().stream().mapToInt(Set::size).sum();
        }
        return 0;
    }

    public static float temperature(ServerLevel level, BlockPos port) {
        return level.getBlockEntity(port) instanceof ElectricEnginePortBlockEntity electric ? electric.temperature() : Float.NaN;
    }

    // ---------------------------------------------------------------- alternator

    /** Places Power Grid's Creative Resistor (terminals 0 / 1) with the given resistance. */
    public static void placeCreativeResistor(ServerLevel level, BlockPos pos, double ohms) {
        Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(PowerGridCompat.MOD_ID, "creative_resistor"));
        level.setBlockAndUpdate(pos, block.defaultBlockState());
        if (!(level.getBlockEntity(pos) instanceof ResistorBlockEntity resistor)) {
            throw new IllegalStateException("no resistor block entity at " + pos);
        }
        resistor.setValue(ohms);
    }

    /**
     * Alternator readings: {rpm, output current A, terminal voltage V, load W, mechanical W, load torque N·m,
     * conducting 1/0}, or null if there is no alternator.
     */
    public static double[] alternator(ServerLevel level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof AlternatorBlockEntity alternator)) {
            return null;
        }
        return new double[]{alternator.rpm(), alternator.outputCurrent(), alternator.terminalVoltage(),
                alternator.powers().loadW(), alternator.powers().mechanicalW(), alternator.loadTorqueNm(),
                alternator.isConducting() ? 1 : 0};
    }

    /** Places Power Grid's Light Fixture and screws in a bulb item (e.g. "light_bulb", "lv_light_bulb"). */
    public static void placeLightFixture(ServerLevel level, BlockPos pos, String bulbItem) {
        Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(PowerGridCompat.MOD_ID, "light_fixture"));
        level.setBlockAndUpdate(pos, block.defaultBlockState());
        if (!(level.getBlockEntity(pos) instanceof AbstractLightFixtureBlockEntity fixture)) {
            throw new IllegalStateException("no light fixture block entity at " + pos);
        }
        var player = FakePlayerFactory.getMinecraft(level);
        ItemStack bulb = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(PowerGridCompat.MOD_ID, bulbItem)));
        player.setItemInHand(InteractionHand.MAIN_HAND, bulb);
        fixture.replaceBulb(player, InteractionHand.MAIN_HAND, bulb);
    }

    /** Current through a light fixture's filament (A), or NaN. */
    public static double filamentCurrent(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof LightFixtureBlockEntity fixture
                && fixture.getFilament() != null) {
            return fixture.getFilament().current();
        }
        return Double.NaN;
    }
}
