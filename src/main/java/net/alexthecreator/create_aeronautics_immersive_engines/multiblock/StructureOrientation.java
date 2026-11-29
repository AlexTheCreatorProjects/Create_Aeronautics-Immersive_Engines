package net.alexthecreator.create_aeronautics_immersive_engines.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure coordinate math for multiblock layouts (no world access, unit-testable).
 *
 * <p>Layouts use <b>controller-local coordinates</b> {@code (right, up, back)}:
 * <ul>
 *   <li>{@code back}  (local Z) points away from the controller's front face, i.e. into the engine;</li>
 *   <li>{@code up}    (local Y) is world up;</li>
 *   <li>{@code right} (local X) is the right-hand side of a player standing in front of the controller, looking at it.</li>
 * </ul>
 * The controller itself is at {@code (0, 0, 0)}. {@code facing} is the controller's horizontal FACING (its front).
 */
public final class StructureOrientation {
    private StructureOrientation() {
    }

    /** Converts a controller-local offset to a world position. Only horizontal facings are valid. */
    public static BlockPos toWorld(BlockPos origin, Direction facing, Vec3i local) {
        requireHorizontal(facing);
        Direction back = facing.getOpposite();
        // A player looking at the front looks along `back`; their right-hand side is back's clockwise neighbor.
        Direction right = back.getClockWise();
        return origin.relative(right, local.getX()).above(local.getY()).relative(back, local.getZ());
    }

    /** Inverse of {@link #toWorld}: the controller position that would place {@code local} at {@code worldPos}. */
    public static BlockPos originFor(BlockPos worldPos, Direction facing, Vec3i local) {
        requireHorizontal(facing);
        Direction back = facing.getOpposite();
        Direction right = back.getClockWise();
        return worldPos.relative(right, -local.getX()).below(local.getY()).relative(back, -local.getZ());
    }

    /** A possible controller placement (position + facing) that would include a given world position. */
    public record Candidate(BlockPos origin, Direction facing, int memberIndex) {
    }

    /**
     * All controller placements under which {@code worldPos} would be the member at one of {@code memberIndices}.
     * Bounded: {@code memberIndices.size() * 4} candidates.
     */
    public static List<Candidate> candidateOrigins(BlockPos worldPos, List<Vec3i> offsets, List<Integer> memberIndices) {
        List<Candidate> result = new ArrayList<>(memberIndices.size() * 4);
        for (int index : memberIndices) {
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                result.add(new Candidate(originFor(worldPos, facing, offsets.get(index)), facing, index));
            }
        }
        return result;
    }

    private static void requireHorizontal(Direction facing) {
        if (!facing.getAxis().isHorizontal()) {
            throw new IllegalArgumentException("Multiblock facing must be horizontal, got " + facing);
        }
    }
}
