package net.alexthecreator.create_aeronautics_immersive_engines.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Exercises the validation loop with a fake "world": a map from position to a block name, plus a set of
 * unloaded positions. Mirrors how MultiblockFormation.validate maps world state to PositionStatus.
 */
class StructureValidatorTest {
    /**
     * A copy of the I4 layout (ModMultiblocks) as offsets + names. It cannot be read from ModMultiblocks directly:
     * loading ModBlocks needs the game bootstrap, which does not run outside FML. Keep in sync manually.
     */
    private static final List<Vec3i> OFFSETS = List.of(
            new Vec3i(0, 1, 0),
            new Vec3i(0, 0, 1), new Vec3i(0, 0, 2), new Vec3i(0, 0, 3), new Vec3i(0, 0, 4),
            new Vec3i(0, 1, 1), new Vec3i(0, 1, 2), new Vec3i(0, 1, 3), new Vec3i(0, 1, 4),
            new Vec3i(0, 2, 1), new Vec3i(0, 2, 2), new Vec3i(0, 2, 3), new Vec3i(0, 2, 4),
            new Vec3i(0, 0, 5),
            new Vec3i(-1, 0, 1), new Vec3i(1, 0, 1), new Vec3i(-1, 0, 2), new Vec3i(1, 0, 2),
            new Vec3i(-1, 0, 3), new Vec3i(1, 0, 3), new Vec3i(-1, 0, 4), new Vec3i(1, 0, 4));
    private static final List<String> BLOCKS = List.of(
            "fuel_tank",
            "crankcase", "crankcase", "crankcase", "crankcase",
            "cylinder", "cylinder", "cylinder", "cylinder",
            "head", "head", "head", "head",
            "hatch",
            "casing", "casing", "casing", "casing", "casing", "casing", "casing", "casing");

    private static final BlockPos ORIGIN = new BlockPos(100, 64, 100);

    private final Map<BlockPos, String> world = new HashMap<>();
    private final Set<BlockPos> unloaded = new HashSet<>();

    private void build(Direction facing) {
        for (int i = 0; i < OFFSETS.size(); i++) {
            world.put(StructureOrientation.toWorld(ORIGIN, facing, OFFSETS.get(i)), BLOCKS.get(i));
        }
    }

    private StructureValidator.Result validate(Direction facing) {
        return StructureValidator.validate(OFFSETS, ORIGIN, facing, (index, pos) -> {
            if (unloaded.contains(pos)) {
                return StructureValidator.PositionStatus.UNLOADED;
            }
            return BLOCKS.get(index).equals(world.get(pos))
                    ? StructureValidator.PositionStatus.MATCH
                    : StructureValidator.PositionStatus.MISMATCH;
        });
    }

    @Test
    void completeStructureIsValidInEveryOrientation() {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            world.clear();
            build(facing);
            assertTrue(validate(facing).isValid(), "facing " + facing);
        }
    }

    @Test
    void structureBuiltForOneFacingIsInvalidForAnother() {
        build(Direction.NORTH);
        assertEquals(StructureValidator.Outcome.INVALID, validate(Direction.EAST).outcome());
    }

    @Test
    void emptyWorldIsInvalid() {
        assertEquals(StructureValidator.Outcome.INVALID, validate(Direction.NORTH).outcome());
    }

    @Test
    void everySingleMissingMemberInvalidatesAndIsReported() {
        for (int missing = 0; missing < OFFSETS.size(); missing++) {
            world.clear();
            build(Direction.SOUTH);
            BlockPos removed = StructureOrientation.toWorld(ORIGIN, Direction.SOUTH, OFFSETS.get(missing));
            world.remove(removed);

            StructureValidator.Result result = validate(Direction.SOUTH);
            assertEquals(StructureValidator.Outcome.INVALID, result.outcome());
            assertEquals(missing, result.memberIndex());
            assertEquals(removed, result.pos());
        }
    }

    @Test
    void replacedMemberInvalidates() {
        build(Direction.WEST);
        world.put(StructureOrientation.toWorld(ORIGIN, Direction.WEST, OFFSETS.get(6)), "crankcase"); // cylinder -> crankcase
        assertEquals(StructureValidator.Outcome.INVALID, validate(Direction.WEST).outcome());
    }

    @Test
    void unloadedMemberGivesUnknownNotInvalid() {
        build(Direction.NORTH);
        BlockPos far = StructureOrientation.toWorld(ORIGIN, Direction.NORTH, OFFSETS.get(13));
        unloaded.add(far);
        StructureValidator.Result result = validate(Direction.NORTH);
        assertEquals(StructureValidator.Outcome.UNKNOWN, result.outcome());
        assertEquals(far, result.pos());
    }

    @Test
    void definiteMismatchWinsOverUnloaded() {
        build(Direction.NORTH);
        unloaded.add(StructureOrientation.toWorld(ORIGIN, Direction.NORTH, OFFSETS.get(1)));
        world.remove(StructureOrientation.toWorld(ORIGIN, Direction.NORTH, OFFSETS.get(10)));
        assertEquals(StructureValidator.Outcome.INVALID, validate(Direction.NORTH).outcome());
    }
}
