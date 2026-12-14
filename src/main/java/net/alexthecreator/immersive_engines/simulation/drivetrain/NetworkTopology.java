package net.alexthecreator.immersive_engines.simulation.drivetrain;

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
 * Port speeds must match: f_A·s_A = f_B·s_B, so a node's speed factor is k_B = k_A·f_A / f_B. Reaching a node again
 * with a different k (a loop through inconsistent gear ratios) makes the network {@link HighSpeedNetwork.Status#JAMMED}.
 */
public final class NetworkTopology {
    /** Upper bound on nodes per network; larger networks are not simulated (TOO_LARGE). */
    public static final int MAX_NODES = 4096;
    /** Relative tolerance when comparing speed factors reached over different paths. */
    private static final double K_TOLERANCE = 1e-9;
    /**
     * Safe limit of parts that cannot overspeed (shafts, gearboxes, clutches, converter, alternator, dynamometer):
     * only engines and propellers wear out above a speed, so only they have a limit and the analyzer shows none here.
     */
    public static final double NO_LIMIT = Double.POSITIVE_INFINITY;

    private NetworkTopology() {
    }

    /** One rigid part of a block: blocks with several groups (a disengaged clutch) are several nodes. */
    public record NodeKey(BlockPos pos, int group) {
    }

    /**
     * A connectable face of a block.
     *
     * @param side        the face
     * @param group       which rigid part of the block this face belongs to
     * @param speedFactor face speed / node speed (1 for straight-through parts; 0.5 for a gearbox's secondary faces)
     */
    public record Port(Direction side, int group, double speedFactor) {
    }

    /**
     * What the network sees at one position.
     *
     * @param ports     connectable faces
     * @param safeRpm   component safe speed limit at its node (IE-RPM), for diagnostics
     * @param memberPos position of the block entity whose {@link RotatingMember} sits on group 0 of this node, if any
     * @param links     rigid 1:1 connections to other nodes that are not through a shared face (an engine's
     *                  controller and its output ports); must be listed on both sides
     */
    public record Component(List<Port> ports, double safeRpm, @Nullable BlockPos memberPos, List<NodeKey> links) {
        public Component {
            ports = List.copyOf(ports);
            links = List.copyOf(links);
        }

        public Component(List<Port> ports, double safeRpm, @Nullable BlockPos memberPos) {
            this(ports, safeRpm, memberPos, List.of());
        }

        @Nullable
        Port port(Direction side) {
            for (Port p : ports) {
                if (p.side() == side) {
                    return p;
                }
            }
            return null;
        }
    }

    /** World access used by discovery. */
    public interface View {
        /** True if the position can be read (its chunk is loaded). */
        boolean isLoaded(BlockPos pos);

        /** The component at a loaded position, or null if the block is not part of any drivetrain. */
        @Nullable
        Component componentAt(BlockPos pos);
    }

    /**
     * Discovery result.
     *
     * @param status       OK, INCOMPLETE (reached an unloaded position), JAMMED or TOO_LARGE
     * @param speedFactors every discovered node with its speed factor relative to the start node
     * @param safeRpm      safe limit per node
     * @param members      member block positions with their speed factors
     */
    public record Result(HighSpeedNetwork.Status status, Map<NodeKey, Double> speedFactors,
                         Map<NodeKey, Double> safeRpm, Map<BlockPos, Double> members) {
    }

    /** Discovers the network containing {@code start}. If the start position is not a component, the result is empty. */
    public static Result discover(View view, NodeKey start) {
        Map<NodeKey, Double> k = new LinkedHashMap<>();
        Map<NodeKey, Double> safe = new LinkedHashMap<>();
        Map<BlockPos, Double> members = new LinkedHashMap<>();
        HighSpeedNetwork.Status status = HighSpeedNetwork.Status.OK;

        if (!view.isLoaded(start.pos())) {
            return new Result(HighSpeedNetwork.Status.INCOMPLETE, Map.of(), Map.of(), Map.of());
        }
        Component startComponent = view.componentAt(start.pos());
        if (startComponent == null) {
            return new Result(HighSpeedNetwork.Status.OK, Map.of(), Map.of(), Map.of());
        }

        Deque<NodeKey> queue = new ArrayDeque<>();
        Map<NodeKey, Component> components = new LinkedHashMap<>();
        k.put(start, 1.0);
        components.put(start, startComponent);
        queue.add(start);

        while (!queue.isEmpty()) {
            NodeKey node = queue.poll();
            Component component = components.get(node);
            double kNode = k.get(node);
            safe.put(node, component.safeRpm());
            if (node.group() == 0 && component.memberPos() != null) {
                members.put(component.memberPos(), kNode);
            }
            if (node.group() == 0) {
                for (NodeKey link : component.links()) {
                    if (!view.isLoaded(link.pos())) {
                        status = worse(status, HighSpeedNetwork.Status.INCOMPLETE);
                        continue;
                    }
                    Component linked = view.componentAt(link.pos());
                    if (linked == null || !linked.links().contains(node)) {
                        continue; // not (or no longer) linked back
                    }
                    if (k.containsKey(link)) {
                        if (Math.abs(k.get(link) - kNode) > K_TOLERANCE * Math.max(k.get(link), kNode)) {
                            status = worse(status, HighSpeedNetwork.Status.JAMMED);
                        }
                        continue;
                    }
                    if (k.size() >= MAX_NODES) {
                        return new Result(HighSpeedNetwork.Status.TOO_LARGE, Collections.unmodifiableMap(k),
                                Collections.unmodifiableMap(safe), Collections.unmodifiableMap(members));
                    }
                    k.put(link, kNode);
                    components.put(link, linked);
                    queue.add(link);
                }
            }
            for (Direction side : Direction.values()) {
                Port port = component.port(side);
                if (port == null || port.group() != node.group()) {
                    continue;
                }
                BlockPos neighborPos = node.pos().relative(side);
                if (!view.isLoaded(neighborPos)) {
                    status = worse(status, HighSpeedNetwork.Status.INCOMPLETE);
                    continue;
                }
                Component neighbor = view.componentAt(neighborPos);
                Port neighborPort = neighbor == null ? null : neighbor.port(side.getOpposite());
                if (neighborPort == null) {
                    continue; // open end or a face without a port
                }
                NodeKey next = new NodeKey(neighborPos, neighborPort.group());
                double kNext = kNode * port.speedFactor() / neighborPort.speedFactor();
                Double known = k.get(next);
                if (known != null) {
                    if (Math.abs(known - kNext) > K_TOLERANCE * Math.max(known, kNext)) {
                        status = worse(status, HighSpeedNetwork.Status.JAMMED);
                    }
                    continue;
                }
                if (k.size() >= MAX_NODES) {
                    return new Result(HighSpeedNetwork.Status.TOO_LARGE, Collections.unmodifiableMap(k),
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

    private static HighSpeedNetwork.Status worse(HighSpeedNetwork.Status a, HighSpeedNetwork.Status b) {
        return a.ordinal() >= b.ordinal() ? a : b;
    }
}
