package net.alexthecreator.immersive_engines.api.drivetrain;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * What the high-speed network sees at one position, returned by {@link DrivetrainBlock#drivetrainComponent}.
 *
 * @param ports     connectable faces ({@link PortLayouts} has the common layouts)
 * @param safeRpm   component safe speed limit at its node (RPM), for diagnostics; {@link #NO_LIMIT} for parts that
 *                  cannot overspeed
 * @param memberPos position of the block entity ({@link DrivetrainMemberHost}) whose {@link RotatingMember} sits on
 *                  group 0 of this node, if any
 * @param links     rigid 1:1 connections to other nodes that are not through a shared face (an engine's
 *                  controller and its output ports); must be listed on both sides
 */
public record DrivetrainComponent(List<DrivetrainPort> ports, double safeRpm, @Nullable BlockPos memberPos,
                                  List<DrivetrainNode> links) {
    /**
     * Safe limit of parts that cannot overspeed (shafts, gearboxes, clutches, converter, alternator):
     * only engines and propellers wear out above a speed, so only they have a limit and the analyzer shows none here.
     */
    public static final double NO_LIMIT = Double.POSITIVE_INFINITY;

    public DrivetrainComponent {
        ports = List.copyOf(ports);
        links = List.copyOf(links);
    }

    public DrivetrainComponent(List<DrivetrainPort> ports, double safeRpm, @Nullable BlockPos memberPos) {
        this(ports, safeRpm, memberPos, List.of());
    }

    /** The port on {@code side}, or null. */
    public @Nullable DrivetrainPort port(Direction side) {
        for (DrivetrainPort p : ports) {
            if (p.side() == side) {
                return p;
            }
        }
        return null;
    }
}
