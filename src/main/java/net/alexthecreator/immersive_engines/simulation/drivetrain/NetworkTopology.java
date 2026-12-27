package net.alexthecreator.immersive_engines.simulation.drivetrain;

import net.alexthecreator.immersive_engines.api.drivetrain.DrivetrainComponent;
import net.alexthecreator.immersive_engines.api.drivetrain.DrivetrainNode;
import net.alexthecreator.immersive_engines.api.drivetrain.DrivetrainPort;
import net.alexthecreator.immersive_engines.api.drivetrain.NetworkStatus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Connection discovery: a bounded breadth-first search from one node over connected ports. Pure (reads the world
 * only through a {@link View}), deterministic (fixed {@link Direction#values()} order) and unit-tested.
 *
 * <h2>Connection rule</h2>
 * Two blocks connect when each has a port on the shared face (A's port on side d, B's port on side d.opposite).
 * DrivetrainPort speeds must match: f_A·s_A = f_B·s_B, so a node's speed factor is k_B = k_A·f_A / f_B. Reaching a node again
 * with a different k (a loop through inconsistent gear ratios) makes the network {@link NetworkStatus#JAMMED}.
 */
public final class NetworkTopology {
    /** Upper bound on nodes per network; larger networks are not simulated (TOO_LARGE). */
    public static final int MAX_NODES = 4096;
    /** Relative tolerance when comparing speed factors reached over different paths. */
    private static final double K_TOLERANCE = 1e-9;
    /** See {@link DrivetrainComponent#NO_LIMIT}. */
    public static final double NO_LIMIT = DrivetrainComponent.NO_LIMIT;

    private NetworkTopology() {
    }

    /** World access used by discovery. */
    public interface View {
        /** True if the position can be read (its chunk is loaded). */
        boolean isLoaded(BlockPos pos);

        /** The component at a loaded position, or null if the block is not part of any drivetrain. */
        @Nullable
        DrivetrainComponent componentAt(BlockPos pos);
    }

    /**
     * Discovery result.
     *
     * @param status       OK, INCOMPLETE (reached an unloaded position), JAMMED or TOO_LARGE
     * @param speedFactors every discovered node with its speed factor relative to the start node
     * @param safeRpm      safe limit per node
     * @param members      member block positions with their speed factors
     */
    public record Result(NetworkStatus status, Map<DrivetrainNode, Double> speedFactors,
                         Map<DrivetrainNode, Double> safeRpm, Map<BlockPos, Double> members) {
    }

    /** Discovers the network containing {@code start}. If the start position is not a component, the result is empty. */
    public static Result discover(View view, DrivetrainNode start) {
        Map<DrivetrainNode, Double> k = new LinkedHashMap<>();
        Map<DrivetrainNode, Double> safe = new LinkedHashMap<>();
        Map<BlockPos, Double> members = new LinkedHashMap<>();
        NetworkStatus status = NetworkStatus.OK;

        if (!view.isLoaded(start.pos())) {
            return new Result(NetworkStatus.INCOMPLETE, Map.of(), Map.of(), Map.of());
        }
        DrivetrainComponent startComponent = view.componentAt(start.pos());
        if (startComponent == null) {
            return new Result(NetworkStatus.OK, Map.of(), Map.of(), Map.of());
        }

        Deque<DrivetrainNode> queue = new ArrayDeque<>();
        Map<DrivetrainNode, DrivetrainComponent> components = new LinkedHashMap<>();
        k.put(start, 1.0);
        components.put(start, startComponent);
        queue.add(start);

        while (!queue.isEmpty()) {
            DrivetrainNode node = queue.poll();
            DrivetrainComponent component = components.get(node);
            double kNode = k.get(node);
            safe.put(node, component.safeRpm());
            if (node.group() == 0 && component.memberPos() != null) {
                members.put(component.memberPos(), kNode);
            }
            if (node.group() == 0) {
                for (DrivetrainNode link : component.links()) {
                    if (!view.isLoaded(link.pos())) {
                        status = worse(status, NetworkStatus.INCOMPLETE);
                        continue;
                    }
                    DrivetrainComponent linked = view.componentAt(link.pos());
                    if (linked == null || !linked.links().contains(node)) {
                        continue; // not (or no longer) linked back
                    }
                    if (k.containsKey(link)) {
                        if (Math.abs(k.get(link) - kNode) > K_TOLERANCE * Math.max(k.get(link), kNode)) {
                            status = worse(status, NetworkStatus.JAMMED);
                        }
                        continue;
                    }
                    if (k.size() >= MAX_NODES) {
                        return new Result(NetworkStatus.TOO_LARGE, Collections.unmodifiableMap(k),
                                Collections.unmodifiableMap(safe), Collections.unmodifiableMap(members));
                    }
                    k.put(link, kNode);
                    components.put(link, linked);
                    queue.add(link);
                }
            }
            for (Direction side : Direction.values()) {
                DrivetrainPort port = component.port(side);
                if (port == null || port.group() != node.group()) {
                    continue;
                }
                BlockPos neighborPos = node.pos().relative(side);
                if (!view.isLoaded(neighborPos)) {
                    status = worse(status, NetworkStatus.INCOMPLETE);
                    continue;
                }
                DrivetrainComponent neighbor = view.componentAt(neighborPos);
                DrivetrainPort neighborPort = neighbor == null ? null : neighbor.port(side.getOpposite());
                if (neighborPort == null) {
                    continue; // open end or a face without a port
                }
                DrivetrainNode next = new DrivetrainNode(neighborPos, neighborPort.group());
                double kNext = kNode * port.speedFactor() / neighborPort.speedFactor();
                Double known = k.get(next);
                if (known != null) {
                    if (Math.abs(known - kNext) > K_TOLERANCE * Math.max(known, kNext)) {
                        status = worse(status, NetworkStatus.JAMMED);
                    }
                    continue;
                }
                if (k.size() >= MAX_NODES) {
                    return new Result(NetworkStatus.TOO_LARGE, Collections.unmodifiableMap(k),
                            Collections.unmodifiableMap(safe), Collections.unmodifiableMap(members));
                }
                k.put(next, kNext);
                components.put(next, neighbor);
                queue.add(next);
            }
        }
        return new Result(status, Collections.unmodifiableMap(k), Collections.unmodifiableMap(safe),
                Collections.unmodifiableMap(members));
    }

    private static NetworkStatus worse(NetworkStatus a, NetworkStatus b) {
        return a.ordinal() >= b.ordinal() ? a : b;
    }
}
