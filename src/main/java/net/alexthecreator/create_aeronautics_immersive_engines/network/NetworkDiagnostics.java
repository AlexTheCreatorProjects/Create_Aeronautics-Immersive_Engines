package net.alexthecreator.create_aeronautics_immersive_engines.network;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.EnginePortBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.MultiblockFormation;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Locale;

/**
 * Drivetrain readout for the Drivetrain Analyzer (on demand only: nothing here runs per tick or logs). For parts not
 * attached to any engine/consumer it does one bounded, uncached discovery.
 */
public final class NetworkDiagnostics {
    public static final String KEY = "message." + CreateAeronauticsImmersiveEngines.MOD_ID + ".analyzer.";
    public static final String SIDE = KEY + "side";
    public static final String SPEED = KEY + "speed";
    public static final String NOT_DRIVEN = KEY + "not_driven";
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
        NetworkTopology.Component component = manager.componentAt(pos);
        if (component == null) {
            player.displayClientMessage(Component.translatable(NONE).withStyle(ChatFormatting.GRAY), false);
            return;
        }
        int groups = 1;
        Direction.Axis axis = null;
        for (NetworkTopology.Port port : component.ports()) {
            if (port.group() > 0) {
                groups = Math.max(groups, port.group() + 1);
                axis = port.side().getAxis();
            }
        }
        for (int group = 0; group < groups; group++) {
            if (groups > 1 && axis != null) {
                Direction side = Direction.get(group == 0 ? Direction.AxisDirection.NEGATIVE : Direction.AxisDirection.POSITIVE, axis);
                player.displayClientMessage(Component.translatable(SIDE, side.getSerializedName())
                        .withStyle(ChatFormatting.WHITE, ChatFormatting.UNDERLINE), false);
            }
            describe(manager, new NetworkTopology.NodeKey(pos, group), player);
        }
    }

    private static void describe(HighSpeedNetworkManager manager, NetworkTopology.NodeKey node, Player player) {
        for (HighSpeedNetwork network : manager.networksAt(node.pos())) {
            if (network.speedFactors().containsKey(node)) {
                double speed = network.speedAt(node);
                double safe = network.safeRpmAt(node);
                boolean over = speed > safe;
                MutableComponent speedLine = label(SPEED, value(fmt(speed), over ? ChatFormatting.RED : ChatFormatting.AQUA),
                        value(fmt(safe), ChatFormatting.DARK_AQUA));
                if (over) {
                    speedLine.append(" ").append(Component.translatable(OVERSPEED).withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
                }
                player.displayClientMessage(speedLine, false);
                player.displayClientMessage(label(NETWORK, value(network.nodeCount()), value(network.members().size())), false);
                player.displayClientMessage(label(STATUS_LINE, status(network.status(), network.wasFrozen())), false);
                return;
            }
        }
        NetworkTopology.Result result = manager.discoverUncached(node);
        player.displayClientMessage(Component.translatable(NOT_DRIVEN).withStyle(ChatFormatting.GRAY), false);
        player.displayClientMessage(label(NETWORK, value(result.speedFactors().size()), value(result.members().size())), false);
        player.displayClientMessage(label(STATUS_LINE, status(result.status(), false)), false);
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

    private static Component status(HighSpeedNetwork.Status status, boolean frozen) {
        HighSpeedNetwork.Status shown = frozen && status == HighSpeedNetwork.Status.OK ? HighSpeedNetwork.Status.MEMBER_UNAVAILABLE : status;
        ChatFormatting color = switch (shown) {
            case OK -> ChatFormatting.GREEN;
            case JAMMED -> ChatFormatting.RED;
            default -> ChatFormatting.YELLOW;
        };
        return Component.translatable(STATUS + shown.name().toLowerCase(Locale.ROOT)).withStyle(color);
    }

    private static String fmt(double value) {
        return Double.isInfinite(value) ? "-" : String.valueOf(Math.round(value));
    }
}
