package net.alexthecreator.immersive_engines.simulation.drivetrain;

import net.alexthecreator.immersive_engines.config.IEConfig;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.*;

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
 *   <li>Backstop for changes that bypass block callbacks (configurable, {@link IEConfig}): OK networks are rediscovered every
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

    /**
     * The network containing {@code node}, (re)discovering and caching it on demand if needed — also networks without
     * any member (plain shafts), which are cached but never stepped. A freshly built network starts at the
     * momentum-conserving speed of its members, so a reader never sees a false 0 just because the network was
     * invalidated earlier in the same tick (e.g. an automatic clutch next to a clutch that was just toggled).
     * Returns null if the node is unloaded or not a drivetrain part.
     */
    public @Nullable HighSpeedNetwork networkFor(NetworkTopology.NodeKey node) {
        long now = level.getGameTime();
        HighSpeedNetwork previous = null;
        for (HighSpeedNetwork network : networksAt(node.pos())) {
            if (network.speedFactors().containsKey(node)) {
                if (!isDue(network, now)) {
                    return network;
                }
                previous = network;
                drop(network);
                break;
            }
        }
        if (!level.isLoaded(node.pos())) {
            return null;
        }
        HighSpeedNetwork built = build(node, null, now, previous);
        return built.speedFactors().containsKey(node) ? built : null;
    }

    /** Current speed of a node, RPM (0 if it is not part of any drivetrain or not driven). */
    public double speedAt(NetworkTopology.NodeKey node) {
        HighSpeedNetwork network = networkFor(node);
        return network == null ? 0 : network.speedAt(node);
    }

    /**
     * Inertia of the whole network of a member as seen at that member's shaft (Σ k²·J / k_self²), kg·m². Falls back to
     * {@code ownInertia} when the member has no cached network (e.g. it was just invalidated).
     */
    public double effectiveInertiaAt(BlockPos memberPos, double ownInertia) {
        HighSpeedNetwork network = networksByMember.get(memberPos);
        Double kSelf = network == null ? null : network.members().get(memberPos);
        if (kSelf == null || !(kSelf > 0)) {
            return ownInertia;
        }
        double sum = 0;
        for (Map.Entry<BlockPos, Double> e : network.members().entrySet()) {
            DrivetrainMemberHost host = level.isLoaded(e.getKey()) ? view.memberHost(e.getKey()) : null;
            if (host != null) {
                sum += e.getValue() * e.getValue() * host.drivetrainMember().inertiaKgM2();
            }
        }
        return sum > 0 ? sum / (kSelf * kSelf) : ownInertia;
    }

    /**
     * Highest {@link RotatingMember#powerDemand} of the members on the network of {@code memberPos} ({@code NaN} when no
     * member drives, or the member has no cached network).
     */
    public double powerDemandAt(BlockPos memberPos) {
        HighSpeedNetwork network = networksByMember.get(memberPos);
        double demand = Double.NaN;
        if (network == null) {
            return demand;
        }
        for (BlockPos pos : network.members().keySet()) {
            DrivetrainMemberHost host = level.isLoaded(pos) ? view.memberHost(pos) : null;
            double d = host == null ? Double.NaN : host.drivetrainMember().powerDemand();
            if (!Double.isNaN(d) && !(d <= demand)) {
                demand = d;
            }
        }
        return demand;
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
            HighSpeedNetwork previous = null;
            if (network != null && isDue(network, now)) {
                previous = network;
                drop(network);
                network = null;
            }
            if (network == null) {
                network = build(e.getValue(), e.getKey(), now, previous);
            }
            toStep.add(network);
        }
        for (HighSpeedNetwork network : toStep) {
            step(network);
        }
        touched.clear();
    }

    // ------------------------------------------------------------------ internals

    /**
     * Whether a cached network must be rediscovered now. Healthy networks: every
     * {@link IEConfig#networkValidationInterval()} ticks ({@link #REVALIDATE_INTERVAL_TICKS} by default), never when
     * that periodic check is disabled (block changes still invalidate them at once). Frozen/jammed/incomplete networks
     * are always retried every {@link #RETRY_INTERVAL_TICKS}: that is recovery (e.g. a chunk loaded again, which does
     * not fire a block change), not validation.
     */
    private static boolean isDue(HighSpeedNetwork network, long now) {
        boolean healthy = network.status() == HighSpeedNetwork.Status.OK && !network.wasFrozen();
        int interval = healthy ? IEConfig.networkValidationInterval() : RETRY_INTERVAL_TICKS;
        return interval > 0 && now - network.builtAtTick() >= interval;
    }

    /**
     * @param memberPos the member that requested the build (it is always included), or null for an on-demand build
     * @param previous  the network this one replaces after a periodic re-check, or null
     */
    private HighSpeedNetwork build(NetworkTopology.NodeKey start, @Nullable BlockPos memberPos, long now, @Nullable HighSpeedNetwork previous) {
        NetworkTopology.Result result = NetworkTopology.discover(view, start);
        if (memberPos != null && !result.members().containsKey(memberPos)) {
            // The member's port could not be resolved (e.g. structure just changed): simulate it alone.
            result = new NetworkTopology.Result(HighSpeedNetwork.Status.OK, Map.of(start, 1.0), Map.of(), Map.of(memberPos, 1.0));
        }
        HighSpeedNetwork network = new HighSpeedNetwork(result, now);
        network.setReferenceRpm(initialReferenceRpm(network));
        register(network);
        // Debug log only for real changes: periodic re-checks that find the same network, and on-demand lookups of a
        // position that is not part of any drivetrain, are logged at trace level (they happen constantly).
        boolean unchanged = previous != null && previous.status() == network.status()
                && previous.speedFactors().keySet().equals(network.speedFactors().keySet())
                && previous.members().keySet().equals(network.members().keySet());
        boolean empty = !network.speedFactors().containsKey(start);
        if (unchanged || empty ? LOGGER.isTraceEnabled() : LOGGER.isDebugEnabled()) {
            String message = "High-speed network {} from {}: {} nodes, {} members, status {}";
            Object[] args = {unchanged ? "re-checked" : "built", start.pos(), network.nodeCount(), network.members().size(), network.status()};
            if (unchanged || empty) {
                LOGGER.trace(message, args);
            } else {
                LOGGER.debug(message, args);
            }
        }
        return network;
    }

    /** Momentum-conserving common speed of the members as they are now (what the next solver step starts from). */
    private double initialReferenceRpm(HighSpeedNetwork network) {
        List<DrivetrainSolver.Entry> entries = new ArrayList<>(network.members().size());
        for (Map.Entry<BlockPos, Double> e : network.members().entrySet()) {
            DrivetrainMemberHost host = level.isLoaded(e.getKey()) ? view.memberHost(e.getKey()) : null;
            if (host != null) {
                entries.add(new DrivetrainSolver.Entry(host.drivetrainMember(), e.getValue()));
            }
        }
        return net.alexthecreator.immersive_engines.simulation.engine.EngineUnits.radPerSecToRpm(DrivetrainSolver.commonOmega(entries));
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
            DrivetrainMemberHost host = touched.containsKey(e.getKey()) ? view.memberHost(e.getKey()) : null;
            if (host == null) {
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
