package net.alexthecreator.immersive_engines.api.drivetrain;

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
    public static List<DrivetrainPort> axial(Direction.Axis axis, int negGroup, int posGroup) {
        return List.of(
                new DrivetrainPort(Direction.get(Direction.AxisDirection.NEGATIVE, axis), negGroup, 1.0),
                new DrivetrainPort(Direction.get(Direction.AxisDirection.POSITIVE, axis), posGroup, 1.0));
    }

    /** All six faces, one group, 1:1 (gearbox). */
    public static List<DrivetrainPort> allSides() {
        List<DrivetrainPort> ports = new ArrayList<>(6);
        for (Direction side : Direction.values()) {
            ports.add(new DrivetrainPort(side, 0, 1.0));
        }
        return List.copyOf(ports);
    }
}
