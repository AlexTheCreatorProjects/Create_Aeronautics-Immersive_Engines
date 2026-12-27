package net.alexthecreator.immersive_engines.simulation.drivetrain;

import net.alexthecreator.immersive_engines.api.drivetrain.AnalyzerInfoProvider;
import net.alexthecreator.immersive_engines.api.drivetrain.DrivetrainComponent;
import net.alexthecreator.immersive_engines.api.drivetrain.DrivetrainNode;
import net.alexthecreator.immersive_engines.api.drivetrain.DrivetrainPort;
import net.alexthecreator.immersive_engines.api.drivetrain.NetworkStatus;
import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.custom.EnginePortBlock;
import net.alexthecreator.immersive_engines.multiblock.MultiblockFormation;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Drivetrain readout for the Drivetrain Analyzer (on demand only: nothing here runs per tick or logs). For parts not
 * attached to any engine/consumer it does one bounded, uncached discovery.
 */
public final class NetworkDiagnostics {
    public static final String KEY = "message." + ImmersiveEngines.MOD_ID + ".analyzer.";
    public static final String SIDE = KEY + "side";
    public static final String SPEED = KEY + "speed";
    /** Speed without a safe limit: parts that cannot overspeed (see {@link NetworkTopology#NO_LIMIT}). */
    public static final String SPEED_NO_LIMIT = KEY + "speed_no_limit";
    public static final String NETWORK = KEY + "network";
    public static final String STATUS_LINE = KEY + "status";
    public static final String OVERSPEED = KEY + "overspeed";
    public static final String PORT_MODE = KEY + "port_mode";
    public static final String PORT_INACTIVE = KEY + "port_inactive";
    public static final String NONE = KEY + "none";
    public static final String STATUS = KEY + "status.";

    private NetworkDiagnostics() {
    }

    /** Sends the readout for the block at {@code pos} to the player's chat. */
    public static void send(ServerLevel level, BlockPos pos, Player player) {
        BlockState state = level.getBlockState(pos);
        HighSpeedNetworkManager manager = HighSpeedNetworkManager.get(level);
        player.displayClientMessage(state.getBlock().getName().copy().withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);

        if (state.getBlock() instanceof EnginePortBlock) {
            player.displayClientMessage(label(PORT_MODE, value(Component.translatable(
                    EnginePortBlock.MODE_KEY + state.getValue(EnginePortBlock.MODE).getSerializedName()))), false);
            if (!MultiblockFormation.isFormed(state)) {
                player.displayClientMessage(Component.translatable(PORT_INACTIVE).withStyle(ChatFormatting.YELLOW), false);
                return;
            }
        }
        if (level.getBlockEntity(pos) instanceof AnalyzerInfoProvider provider) {
            List<Component> extra = new ArrayList<>();
            provider.addAnalyzerLines(extra);
            for (Component line : extra) {
                player.displayClientMessage(line, false);
            }
        }
        DrivetrainComponent component = manager.componentAt(pos);
        if (component == null) {
            player.displayClientMessage(Component.translatable(NONE).withStyle(ChatFormatting.GRAY), false);
            return;
        }
        int groups = 1;
        Direction.Axis axis = null;
        for (DrivetrainPort port : component.ports()) {
            if (port.group() > 0) {
                groups = Math.max(groups, port.group() + 1);
                axis = port.side().getAxis();
            }
        }
        for (int group = 0; group < groups; group++) {
            if (groups > 1 && axis != null) {
                Direction side = Direction.get(group == 0 ? Direction.AxisDirection.NEGATIVE : Direction.AxisDirection.POSITIVE, axis);
                player.displayClientMessage(Component.translatable(SIDE, capitalize(side.getSerializedName()))
                        .withStyle(ChatFormatting.WHITE, ChatFormatting.UNDERLINE), false);
            }
            describe(manager, new DrivetrainNode(pos, group), faceFactor(component, group), player);
        }
    }

    /**
     * Face speed / node speed of a group when all its ports share one factor (a gearbox output face turns at
     * ratio × input speed), else 1. The readout then shows the speed at the shaft face.
     */
    private static double faceFactor(DrivetrainComponent component, int group) {
        double factor = Double.NaN;
        for (DrivetrainPort port : component.ports()) {
            if (port.group() == group) {
                if (!Double.isNaN(factor) && factor != port.speedFactor()) {
                    return 1.0;
                }
                factor = port.speedFactor();
            }
        }
        return Double.isNaN(factor) ? 1.0 : factor;
    }

    private static void describe(HighSpeedNetworkManager manager, DrivetrainNode node, double faceFactor, Player player) {
        HighSpeedNetwork network = manager.networkFor(node);
        if (network != null) {
            double speed = network.speedAt(node) * faceFactor;
            double safe = network.safeRpmAt(node);
            boolean over = speed > safe;
            Component speedValue = value(fmt(speed), over ? ChatFormatting.RED : ChatFormatting.AQUA);
            MutableComponent speedLine = Double.isInfinite(safe) ? label(SPEED_NO_LIMIT, speedValue)
                    : label(SPEED, speedValue, value(fmt(safe), ChatFormatting.DARK_AQUA));
            if (over) {
                speedLine.append(" ").append(Component.translatable(OVERSPEED).withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            }
            player.displayClientMessage(speedLine, false);
            player.displayClientMessage(label(NETWORK, value(network.nodeCount()), value(network.members().size())), false);
            player.displayClientMessage(label(STATUS_LINE, status(network.status(), network.wasFrozen())), false);
            return;
        }
        player.displayClientMessage(label(SPEED_NO_LIMIT, value("0", ChatFormatting.AQUA)), false);
    }

    private static MutableComponent label(String key, Object... args) {
        return Component.translatable(key, args).withStyle(ChatFormatting.GRAY);
    }

    private static Component value(Object value) {
        return value(value, ChatFormatting.WHITE);
    }

    private static Component value(Object value, ChatFormatting color) {
        Component text = value instanceof Component c ? c : Component.literal(String.valueOf(value));
        return text.copy().withStyle(color);
    }

    private static Component status(NetworkStatus status, boolean frozen) {
        NetworkStatus shown = frozen && status == NetworkStatus.OK ? NetworkStatus.MEMBER_UNAVAILABLE : status;
        ChatFormatting color = switch (shown) {
            case OK -> ChatFormatting.GREEN;
            case JAMMED -> ChatFormatting.RED;
            default -> ChatFormatting.YELLOW;
        };
        return Component.translatable(STATUS + shown.name().toLowerCase(Locale.ROOT)).withStyle(color);
    }

    private static String capitalize(String text) {
        return text.isEmpty() ? text : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    private static String fmt(double value) {
        return Double.isInfinite(value) ? "-" : String.valueOf(Math.round(value));
    }
}
