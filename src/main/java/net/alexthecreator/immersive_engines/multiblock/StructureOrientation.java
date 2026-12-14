package net.alexthecreator.immersive_engines.multiblock;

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
 * The controller itself is at {@code (0, 0, 0)}. {@code facing} is the controller's FACING (its front).
 *
 * <p>Vertical facings (only for definitions with {@link MultiblockDefinition#allowsVertical()}): {@code back} is the
 * opposite of the facing, local {@code up} is world NORTH, and {@code right} completes the same right-handed frame
 * as for horizontal facings ({@code right = back × up}).
 *
 */
public final class StructureOrientation {
    private StructureOrientation() {
    }

    /** Converts a controller-local offset to a world position. */
    public static BlockPos toWorld(BlockPos origin, Direction facing, Vec3i local) {
        Direction back = facing.getOpposite();
        return origin.relative(right(facing), local.getX()).relative(up(facing), local.getY()).relative(back, local.getZ());
    }

    /** World direction of local {@code up}: UP for horizontal facings, NORTH for vertical ones. */
    public static Direction up(Direction facing) {
        return facing.getAxis().isHorizontal() ? Direction.UP : Direction.NORTH;
    }

    /** World direction of local {@code right} (= back × up). */
    public static Direction right(Direction facing) {
        if (facing.getAxis().isHorizontal()) {
            // A player looking at the front looks along `back`; their right-hand side is back's clockwise neighbor.
            return facing.getOpposite().getClockWise();
        }
        return facing == Direction.UP ? Direction.EAST : Direction.WEST; // back × NORTH
    }


    /** Inverse of {@link #toWorld} for a vector: the controller-local {@code (right, up, back)} of a world offset. */
    public static Vec3i toLocal(Vec3i worldDelta, Direction facing) {
        return new Vec3i(dot(worldDelta, right(facing)), dot(worldDelta, up(facing)), dot(worldDelta, facing.getOpposite()));
    }

    /**
     * The world direction that {@code direction} becomes when a structure authored with its controller facing
     * {@code from} is placed with the controller facing {@code to} (same controller-local direction).
     */
    public static Direction transform(Direction direction, Direction from, Direction to) {
        Vec3i local = toLocal(direction.getNormal(), from);
        Vec3i world = scaled(right(to), local.getX()).offset(scaled(up(to), local.getY())).offset(scaled(to.getOpposite(), local.getZ()));
        return Direction.getNearest(world.getX(), world.getY(), world.getZ());
    }

    /** The rotation turning a horizontal {@code from} into a horizontal {@code to}. */
    public static net.minecraft.world.level.block.Rotation rotation(Direction from, Direction to) {
        int quarterTurns = Math.floorMod(to.get2DDataValue() - from.get2DDataValue(), 4); // 2D order: S, W, N, E (clockwise)
        return net.minecraft.world.level.block.Rotation.values()[quarterTurns];
    }

    private static int dot(Vec3i v, Direction d) {
        return v.getX() * d.getStepX() + v.getY() * d.getStepY() + v.getZ() * d.getStepZ();
    }

    private static Vec3i scaled(Direction d, int n) {
        return new Vec3i(d.getStepX() * n, d.getStepY() * n, d.getStepZ() * n);
    }
    /** Inverse of {@link #toWorld}: the controller position that would place {@code local} at {@code worldPos}. */
    public static BlockPos originFor(BlockPos worldPos, Direction facing, Vec3i local) {
        Direction back = facing.getOpposite();
        return worldPos.relative(right(facing), -local.getX()).relative(up(facing), -local.getY()).relative(back, -local.getZ());
    }

    /** A possible controller placement (position + facing) that would include a given world position. */
    public record Candidate(BlockPos origin, Direction facing, int memberIndex) {
    }

    /**
     * All controller placements under which {@code worldPos} would be the member at one of {@code memberIndices}.
     * Bounded: {@code memberIndices.size() * 4} candidates (× 6 with {@code vertical}).
     */
    public static List<Candidate> candidateOrigins(BlockPos worldPos, List<Vec3i> offsets, List<Integer> memberIndices) {
        return candidateOrigins(worldPos, offsets, memberIndices, false);
    }

    /** As above; {@code vertical} also tries UP and DOWN facings. */
    public static List<Candidate> candidateOrigins(BlockPos worldPos, List<Vec3i> offsets, List<Integer> memberIndices, boolean vertical) {
        Direction[] facings = vertical ? Direction.values() : new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        List<Candidate> result = new ArrayList<>(memberIndices.size() * facings.length);
        for (int index : memberIndices) {
            for (Direction facing : facings) {
                result.add(new Candidate(originFor(worldPos, facing, offsets.get(index)), facing, index));
            }
        }
        return result;
    }
}
