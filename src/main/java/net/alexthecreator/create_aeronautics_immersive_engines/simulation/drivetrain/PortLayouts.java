package net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain;

import net.minecraft.core.Direction;

import java.util.ArrayList;
import java.util.List;

/** Port layouts of the drivetrain blocks (pure, so the connection rules are unit-testable without block bootstrap). */
public final class PortLayouts {
    private PortLayouts() {
    }

    /**
     * Shaft / clutch: only the two opposite faces along {@code axis}, 1:1. The negative end belongs to
     * {@code negGroup}, the positive end to {@code posGroup} (different groups = disengaged clutch).
     */
    public static List<NetworkTopology.Port> axial(Direction.Axis axis, int negGroup, int posGroup) {
        return List.of(
                new NetworkTopology.Port(Direction.get(Direction.AxisDirection.NEGATIVE, axis), negGroup, 1.0),
                new NetworkTopology.Port(Direction.get(Direction.AxisDirection.POSITIVE, axis), posGroup, 1.0));
    }

    /** All six faces, one group, 1:1 (gearbox, testing dynamometer). */
    public static List<NetworkTopology.Port> allSides() {
        List<NetworkTopology.Port> ports = new ArrayList<>(6);
        for (Direction side : Direction.values()) {
            ports.add(new NetworkTopology.Port(side, 0, 1.0));
        }
        return List.copyOf(ports);
    }
}
