package net.alexthecreator.create_aeronautics_immersive_engines.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Pure validation loop over a layout (no world access, unit-testable). The caller supplies how a single
 * position is checked, which keeps world/chunk handling out of this class.
 *
 * <p>Work is bounded by the number of members; it never scans beyond the layout.
 */
public final class StructureValidator {
    private StructureValidator() {
    }

    public enum PositionStatus {
        /** The position holds the required block/state. */
        MATCH,
        /** The position is loaded and does not hold the required block/state. */
        MISMATCH,
        /** The position is in an unloaded chunk; its contents are unknown. */
        UNLOADED
    }

    @FunctionalInterface
    public interface PositionCheck {
        PositionStatus check(int memberIndex, BlockPos worldPos);
    }

    public enum Outcome {
        VALID,
        /** At least one loaded position is definitely wrong. */
        INVALID,
        /** No loaded position is wrong, but at least one position is unloaded, so the result is unknown. */
        UNKNOWN
    }

    /**
     * @param memberIndex index of the first offending member (mismatch for INVALID, first unloaded for UNKNOWN), or -1
     * @param pos         world position of that member, or null
     */
    public record Result(Outcome outcome, int memberIndex, @Nullable BlockPos pos) {
        static final Result VALID = new Result(Outcome.VALID, -1, null);

        public boolean isValid() {
            return outcome == Outcome.VALID;
        }
    }

    /**
     * Validates every member. A definite mismatch takes precedence over unloaded positions: an unloaded chunk must
     * never cause a structure to be destroyed, but a provably wrong loaded block always invalidates it.
     */
    public static Result validate(List<Vec3i> offsets, BlockPos origin, Direction facing, PositionCheck check) {
        int firstUnloaded = -1;
        BlockPos firstUnloadedPos = null;
        for (int i = 0; i < offsets.size(); i++) {
            BlockPos pos = StructureOrientation.toWorld(origin, facing, offsets.get(i));
            switch (check.check(i, pos)) {
                case MATCH -> {
                }
                case MISMATCH -> {
                    return new Result(Outcome.INVALID, i, pos);
                }
                case UNLOADED -> {
                    if (firstUnloaded < 0) {
                        firstUnloaded = i;
                        firstUnloadedPos = pos;
                    }
                }
            }
        }
        return firstUnloaded >= 0 ? new Result(Outcome.UNKNOWN, firstUnloaded, firstUnloadedPos) : Result.VALID;
    }
}
