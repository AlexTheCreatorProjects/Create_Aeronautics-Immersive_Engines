package net.alexthecreator.create_aeronautics_immersive_engines.network;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

import java.util.Locale;

/**
 * On-demand network diagnostics for a player (right-click). Nothing here runs per tick and nothing is logged, so it
 * is safe in production; discovery for parts not attached to any engine is a single bounded, uncached walk.
 */
public final class NetworkDiagnostics {
    public static final String KEY = "message." + CreateAeronauticsImmersiveEngines.MOD_ID + ".drivetrain.";
    public static final String NODE = KEY + "node";
    public static final String NODE_IDLE = KEY + "node_idle";
    public static final String OVERSPEED = KEY + "overspeed";
    public static final String STATUS = KEY + "status.";
    public static final String PART_WHOLE = KEY + "part.whole";
    public static final String PART_SIDE = KEY + "part.side";

    private NetworkDiagnostics() {
    }

    /** Sends one line per rigid group of the block at {@code pos} (two for a disengaged clutch). */
    public static void send(ServerLevel level, BlockPos pos, int groups, Direction.Axis axis, Player player) {
        HighSpeedNetworkManager manager = HighSpeedNetworkManager.get(level);
        for (int group = 0; group < groups; group++) {
            Component part = groups == 1 ? Component.translatable(PART_WHOLE)
                    : Component.translatable(PART_SIDE, Direction.get(group == 0 ? Direction.AxisDirection.NEGATIVE
                    : Direction.AxisDirection.POSITIVE, axis).getSerializedName());
            player.displayClientMessage(describe(manager, new NetworkTopology.NodeKey(pos, group), part), false);
        }
    }

    static Component describe(HighSpeedNetworkManager manager, NetworkTopology.NodeKey node, Component part) {
        for (HighSpeedNetwork network : manager.networksAt(node.pos())) {
            if (network.speedFactors().containsKey(node)) {
                double speed = network.speedAt(node);
                double safe = network.safeRpmAt(node);
                MutableComponent line = Component.translatable(NODE, part, fmt(speed), fmt(safe),
                        network.nodeCount(), network.members().size(), status(network.status(), network.wasFrozen()));
                if (speed > safe) {
                    line.append(Component.translatable(OVERSPEED));
                }
                return line;
            }
        }
        NetworkTopology.Result result = manager.discoverUncached(node);
        return Component.translatable(NODE_IDLE, part, result.speedFactors().size(), result.members().size(),
                status(result.status(), false));
    }

    private static Component status(HighSpeedNetwork.Status status, boolean frozen) {
        HighSpeedNetwork.Status shown = frozen && status == HighSpeedNetwork.Status.OK ? HighSpeedNetwork.Status.MEMBER_UNAVAILABLE : status;
        return Component.translatable(STATUS + shown.name().toLowerCase(Locale.ROOT));
    }

    private static String fmt(double value) {
        return Double.isInfinite(value) ? "-" : String.valueOf(Math.round(value));
    }
}
