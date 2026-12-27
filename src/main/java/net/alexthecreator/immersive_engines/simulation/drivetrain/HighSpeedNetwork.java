package net.alexthecreator.immersive_engines.simulation.drivetrain;

import net.alexthecreator.immersive_engines.api.drivetrain.DrivetrainNode;
import net.alexthecreator.immersive_engines.api.drivetrain.NetworkStatus;
import net.minecraft.core.BlockPos;

import java.util.Map;

/**
 * One cached rigid drivetrain group: its discovered topology plus the last simulated reference speed.
 * Created and dropped by {@link HighSpeedNetworkManager}; never saved (rebuilt from blocks on demand).
 */
public final class HighSpeedNetwork {
    private final NetworkTopology.Result topology;
    private final long builtAtTick;
    private double referenceRpm;
    private boolean valid = true;
    private boolean frozen;

    HighSpeedNetwork(NetworkTopology.Result topology, long builtAtTick) {
        this.topology = topology;
        this.builtAtTick = builtAtTick;
    }

    public NetworkStatus status() {
        return topology.status();
    }

    public Map<DrivetrainNode, Double> speedFactors() {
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
    public double speedAt(DrivetrainNode node) {
        Double k = topology.speedFactors().get(node);
        return k == null ? 0 : k * referenceRpm;
    }

    /** Safe speed limit at a node, IE-RPM (infinite if unknown). */
    public double safeRpmAt(DrivetrainNode node) {
        return topology.safeRpm().getOrDefault(node, Double.POSITIVE_INFINITY);
    }

    /** Number of nodes currently above their safe speed limit (diagnostics only). */
    public int overspeedNodeCount() {
        int count = 0;
        for (Map.Entry<DrivetrainNode, Double> e : topology.speedFactors().entrySet()) {
            if (e.getValue() * referenceRpm > safeRpmAt(e.getKey())) {
                count++;
            }
        }
        return count;
    }
}
