package net.alexthecreator.immersive_engines.api.multiblock;

import net.alexthecreator.immersive_engines.multiblock.StructureOrientation;
import net.minecraft.core.Direction;

/** A direction expressed relative to a multiblock structure (the controller's front is FRONT). */
public enum RelativeFacing {
    FRONT, BACK, LEFT, RIGHT, UP, DOWN;

    /** World direction for a controller facing {@code controllerFacing}. LEFT/RIGHT as seen by a player looking at the front. */
    public Direction resolve(Direction controllerFacing) {
        return switch (this) {
            case FRONT -> controllerFacing;
            case BACK -> controllerFacing.getOpposite();
            case RIGHT -> StructureOrientation.right(controllerFacing);
            case LEFT -> StructureOrientation.right(controllerFacing).getOpposite();
            case UP -> StructureOrientation.up(controllerFacing);
            case DOWN -> StructureOrientation.up(controllerFacing).getOpposite();
        };
    }

    /** Inverse of {@link #resolve}. */
    public static RelativeFacing of(Direction world, Direction controllerFacing) {
        for (RelativeFacing relative : values()) {
            if (relative.resolve(controllerFacing) == world) {
                return relative;
            }
        }
        throw new IllegalStateException("unreachable: " + world);
    }
}
