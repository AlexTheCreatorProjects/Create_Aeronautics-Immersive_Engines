package net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain;

import net.minecraft.core.BlockPos;

import java.util.Map;

/**
 * One cached rigid drivetrain group: its discovered topology plus the last simulated reference speed.
 * Created and dropped by {@link HighSpeedNetworkManager}; never saved (rebuilt from blocks on demand).
 */
public final class HighSpeedNetwork {
    /** Ordered from best to worst; discovery keeps the worst it saw. */
    public enum Status {
        /** Complete and consistent: simulated normally. */
        OK,
        /** A loop with inconsistent gear ratios: the gear train is locked; members cannot turn. */
        JAMMED,
        /** Reaches an unloaded position: frozen (not simulated) until it can be fully read again. */
        INCOMPLETE,
        /** More than {@link NetworkTopology#MAX_NODES} nodes: frozen. */
        TOO_LARGE,
        /** Complete, but a member's block entity is not ticking (e.g. lazy border chunk, unformed): frozen. */
        MEMBER_UNAVAILABLE
    }

    private final NetworkTopology.Result topology;
    private final long builtAtTick;
    private double referenceRpm;
    private boolean valid = true;
    private boolean frozen;

    HighSpeedNetwork(NetworkTopology.Result topology, long builtAtTick) {
        this.topology = topology;
        this.builtAtTick = builtAtTick;
    }

    public Status status() {
        return topology.status();
    }

    public Map<NetworkTopology.NodeKey, Double> speedFactors() {
        return topology.speedFactors();
    }

    public Map<BlockPos, Double> members() {
        return topology.members();
    }

    public int nodeCount() {
        return topology.speedFactors().size();
    }

    long builtAtTick() {
        return builtAtTick;
    }

    boolean isValid() {
        return valid;
    }

    void invalidate() {
        valid = false;
    }

    /** Whether the last step attempt was frozen (it is then rediscovered sooner). */
    public boolean wasFrozen() {
        return frozen;
    }

    void setFrozen(boolean frozen) {
        this.frozen = frozen;
    }

    void setReferenceRpm(double rpm) {
        this.referenceRpm = rpm;
    }

    /** Last simulated speed at a node, IE-RPM (0 if the node is not part of this network). */
    public double speedAt(NetworkTopology.NodeKey node) {
        Double k = topology.speedFactors().get(node);
        return k == null ? 0 : k * referenceRpm;
    }

    /** Safe speed limit at a node, IE-RPM (infinite if unknown). */
    public double safeRpmAt(NetworkTopology.NodeKey node) {
        return topology.safeRpm().getOrDefault(node, Double.POSITIVE_INFINITY);
    }

    /** Number of nodes currently above their safe speed limit (diagnostics only; consequences come in Stage 7). */
    public int overspeedNodeCount() {
        int count = 0;
        for (Map.Entry<NetworkTopology.NodeKey, Double> e : topology.speedFactors().entrySet()) {
            if (e.getValue() * referenceRpm > safeRpmAt(e.getKey())) {
                count++;
            }
        }
        return count;
    }
}
