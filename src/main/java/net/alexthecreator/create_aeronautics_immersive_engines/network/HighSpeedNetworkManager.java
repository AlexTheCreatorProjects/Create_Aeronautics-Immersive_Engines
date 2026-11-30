package net.alexthecreator.create_aeronautics_immersive_engines.network;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Per-level cache and tick driver of high-speed networks. Server thread only; nothing is persisted.
 *
 * <h2>Lifecycle</h2>
 * <ol>
 *   <li>Members (engine controllers, consumers) call {@link #touch} from their block-entity tick.</li>
 *   <li>After all block entities ticked ({@code LevelTickEvent.Post}), {@link #tick} looks up each touched member's
 *       cached network, (re)discovers it if missing or due, and steps every network once with
 *       {@link DrivetrainSolver}.</li>
 * </ol>
 *
 * <h2>Invalidation</h2>
 * <ul>
 *   <li>Drivetrain blocks call {@link #invalidate} on placement, removal and every state change (clutch toggles);
 *       engines call it when their structure forms or breaks. Networks touching that position or a neighbour are
 *       dropped and rediscovered on the next tick that needs them.</li>
 *   <li>Chunk unload drops every network with a node in that chunk ({@link #onChunkUnload}).</li>
 *   <li>Backstop for changes that bypass block callbacks: OK networks are rediscovered every
 *       {@link #REVALIDATE_INTERVAL_TICKS}, frozen/jammed ones every {@link #RETRY_INTERVAL_TICKS}.</li>
 * </ul>
 * There is never a world scan: discovery is a bounded walk from a member over connected ports only.
 */
public final class HighSpeedNetworkManager {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<ServerLevel, HighSpeedNetworkManager> MANAGERS = new WeakHashMap<>();

    public static final int REVALIDATE_INTERVAL_TICKS = 100;
    public static final int RETRY_INTERVAL_TICKS = 20;

    private final ServerLevel level;
    private final LevelTopologyView view;
    private final Map<BlockPos, Set<HighSpeedNetwork>> networksByPos = new HashMap<>();
    private final Map<BlockPos, HighSpeedNetwork> networksByMember = new HashMap<>();
    private final Map<Long, Set<HighSpeedNetwork>> networksByChunk = new HashMap<>();
    /** Members touched this tick → the node their port sits on (discovery start). Insertion-ordered = deterministic. */
    private final Map<BlockPos, NetworkTopology.NodeKey> touched = new LinkedHashMap<>();

    private HighSpeedNetworkManager(ServerLevel level) {
        this.level = level;
        this.view = new LevelTopologyView(level);
    }

    public static HighSpeedNetworkManager get(ServerLevel level) {
        return MANAGERS.computeIfAbsent(level, HighSpeedNetworkManager::new);
    }

    static @Nullable HighSpeedNetworkManager getIfPresent(ServerLevel level) {
        return MANAGERS.get(level);
    }

    static void remove(ServerLevel level) {
        MANAGERS.remove(level);
    }

    // ------------------------------------------------------------------ API for blocks / block entities

    /**
     * A member may be simulated this tick.
     *
     * @param memberPos position of the {@link DrivetrainMemberHost} block entity
     * @param portNode  the node its port is on (where discovery starts)
     */
    public void touch(BlockPos memberPos, NetworkTopology.NodeKey portNode) {
        touched.put(memberPos.immutable(), portNode);
    }

    /** A drivetrain-relevant block at {@code pos} changed: drop networks at it and its neighbours. */
    public void invalidate(BlockPos pos) {
        dropAt(pos);
        for (Direction d : Direction.values()) {
            dropAt(pos.relative(d));
        }
        HighSpeedNetwork member = networksByMember.get(pos);
        if (member != null) {
            drop(member);
        }
    }

    /** Call from a drivetrain block's onPlace/onRemove when its state actually changed (server side only acts). */
    public static void onBlockChanged(net.minecraft.world.level.Level level, BlockPos pos) {
        if (level instanceof ServerLevel serverLevel) {
            get(serverLevel).invalidate(pos);
        }
    }

    /** The drivetrain component at a loaded position (for the analyzer), or null. */
    public @Nullable NetworkTopology.Component componentAt(BlockPos pos) {
        return level.isLoaded(pos) ? view.componentAt(pos) : null;
    }

    /** Networks currently containing a node at {@code pos} (one per rigid group; a disengaged clutch has two). */
    public List<HighSpeedNetwork> networksAt(BlockPos pos) {
        Set<HighSpeedNetwork> set = networksByPos.get(pos);
        return set == null ? List.of() : List.copyOf(set);
    }

    /** Last simulated speed of a node, IE-RPM (0 if it belongs to no cached network). */
    public double speedAt(NetworkTopology.NodeKey node) {
        for (HighSpeedNetwork network : networksAt(node.pos())) {
            if (network.speedFactors().containsKey(node)) {
                return network.speedAt(node);
            }
        }
        return 0;
    }

    /** One-off, uncached discovery for diagnostics of parts not attached to any member. */
    public NetworkTopology.Result discoverUncached(NetworkTopology.NodeKey start) {
        return NetworkTopology.discover(view, start);
    }

    // ------------------------------------------------------------------ events

    void onChunkUnload(ChunkPos chunk) {
        Set<HighSpeedNetwork> set = networksByChunk.remove(chunk.toLong());
        if (set != null) {
            for (HighSpeedNetwork network : List.copyOf(set)) {
                drop(network);
            }
        }
    }

    void tick() {
        if (touched.isEmpty()) {
            return;
        }
        long now = level.getGameTime();
        Set<HighSpeedNetwork> toStep = new LinkedHashSet<>();
        for (Map.Entry<BlockPos, NetworkTopology.NodeKey> e : touched.entrySet()) {
            HighSpeedNetwork network = networksByMember.get(e.getKey());
            if (network != null && isDue(network, now)) {
                drop(network);
                network = null;
            }
            if (network == null) {
                network = build(e.getValue(), e.getKey(), now);
            }
            toStep.add(network);
        }
        for (HighSpeedNetwork network : toStep) {
            step(network);
        }
        touched.clear();
    }

    // ------------------------------------------------------------------ internals

    private static boolean isDue(HighSpeedNetwork network, long now) {
        int interval = network.status() == HighSpeedNetwork.Status.OK && !network.wasFrozen()
                ? REVALIDATE_INTERVAL_TICKS : RETRY_INTERVAL_TICKS;
        return now - network.builtAtTick() >= interval;
    }

    private HighSpeedNetwork build(NetworkTopology.NodeKey start, BlockPos memberPos, long now) {
        NetworkTopology.Result result = NetworkTopology.discover(view, start);
        if (!result.members().containsKey(memberPos)) {
            // The member's port could not be resolved (e.g. structure just changed): simulate it alone.
            result = new NetworkTopology.Result(HighSpeedNetwork.Status.OK, Map.of(start, 1.0), Map.of(), Map.of(memberPos, 1.0));
        }
        HighSpeedNetwork network = new HighSpeedNetwork(result, now);
        register(network);
        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("High-speed network built from {}: {} nodes, {} members, status {}",
                    start.pos(), network.nodeCount(), network.members().size(), network.status());
        }
        return network;
    }

    private void register(HighSpeedNetwork network) {
        for (NetworkTopology.NodeKey node : network.speedFactors().keySet()) {
            for (HighSpeedNetwork other : networksAt(node.pos())) {
                if (other != network && other.speedFactors().containsKey(node)) {
                    drop(other); // stale overlap (should not happen with symmetric connections)
                }
            }
        }
        for (BlockPos member : network.members().keySet()) {
            HighSpeedNetwork other = networksByMember.get(member);
            if (other != null && other != network) {
                drop(other);
            }
        }
        for (NetworkTopology.NodeKey node : network.speedFactors().keySet()) {
            networksByPos.computeIfAbsent(node.pos(), p -> new HashSet<>(2)).add(network);
            networksByChunk.computeIfAbsent(ChunkPos.asLong(node.pos()), c -> new HashSet<>()).add(network);
        }
        for (BlockPos member : network.members().keySet()) {
            networksByMember.put(member, network);
        }
    }

    private void dropAt(BlockPos pos) {
        Set<HighSpeedNetwork> set = networksByPos.get(pos);
        if (set != null) {
            for (HighSpeedNetwork network : List.copyOf(set)) {
                drop(network);
            }
        }
    }

    private void drop(HighSpeedNetwork network) {
        if (!network.isValid()) {
            return;
        }
        network.invalidate();
        for (NetworkTopology.NodeKey node : network.speedFactors().keySet()) {
            removeFrom(networksByPos, node.pos(), network);
            removeFrom(networksByChunk, ChunkPos.asLong(node.pos()), network);
        }
        for (BlockPos member : network.members().keySet()) {
            networksByMember.remove(member, network);
        }
    }

    private static <K> void removeFrom(Map<K, Set<HighSpeedNetwork>> map, K key, HighSpeedNetwork network) {
        Set<HighSpeedNetwork> set = map.get(key);
        if (set != null && set.remove(network) && set.isEmpty()) {
            map.remove(key);
        }
    }

    private void step(HighSpeedNetwork network) {
        List<DrivetrainSolver.Entry> entries = new ArrayList<>(network.members().size());
        List<DrivetrainMemberHost> hosts = new ArrayList<>(network.members().size());
        HighSpeedNetwork.Status frozen = switch (network.status()) {
            case INCOMPLETE, TOO_LARGE -> network.status();
            default -> null;
        };
        for (Map.Entry<BlockPos, Double> e : network.members().entrySet()) {
            BlockEntity be = level.getBlockEntity(e.getKey());
            if (!touched.containsKey(e.getKey()) || !(be instanceof DrivetrainMemberHost host)) {
                frozen = frozen == null ? HighSpeedNetwork.Status.MEMBER_UNAVAILABLE : frozen;
                continue;
            }
            hosts.add(host);
            entries.add(new DrivetrainSolver.Entry(host.drivetrainMember(), e.getValue()));
        }
        network.setFrozen(frozen != null);
        if (frozen != null) {
            for (DrivetrainSolver.Entry entry : entries) {
                entry.member().onFrozen(frozen);
            }
            return;
        }
        boolean allAtRest = true;
        for (DrivetrainSolver.Entry entry : entries) {
            allAtRest &= entry.member().isAtRest();
        }
        if (allAtRest) {
            network.setReferenceRpm(0);
            return;
        }
        boolean jammed = network.status() == HighSpeedNetwork.Status.JAMMED;
        network.setReferenceRpm(DrivetrainSolver.step(entries, jammed));
        for (DrivetrainMemberHost host : hosts) {
            host.afterDrivetrainStep();
        }
    }
}
