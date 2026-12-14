package net.alexthecreator.immersive_engines.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StructureOrientationTest {
    private static final BlockPos ORIGIN = new BlockPos(10, 64, -20);

    @Test
    void backPointsAwayFromTheFront() {
        // Controller front faces north => engine extends south (+Z).
        assertEquals(ORIGIN.south(3), StructureOrientation.toWorld(ORIGIN, Direction.NORTH, new Vec3i(0, 0, 3)));
        assertEquals(ORIGIN.north(3), StructureOrientation.toWorld(ORIGIN, Direction.SOUTH, new Vec3i(0, 0, 3)));
        assertEquals(ORIGIN.west(3), StructureOrientation.toWorld(ORIGIN, Direction.EAST, new Vec3i(0, 0, 3)));
        assertEquals(ORIGIN.east(3), StructureOrientation.toWorld(ORIGIN, Direction.WEST, new Vec3i(0, 0, 3)));
    }

    @Test
    void rightIsTheViewersRightHandSide() {
        // Standing north of a north-facing controller, looking south: right-hand side is west.
        assertEquals(ORIGIN.west(2), StructureOrientation.toWorld(ORIGIN, Direction.NORTH, new Vec3i(2, 0, 0)));
        // Standing east of an east-facing controller, looking west: right-hand side is north.
        assertEquals(ORIGIN.north(2), StructureOrientation.toWorld(ORIGIN, Direction.EAST, new Vec3i(2, 0, 0)));
    }

    @Test
    void upIsWorldUp() {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            assertEquals(ORIGIN.above(2), StructureOrientation.toWorld(ORIGIN, facing, new Vec3i(0, 2, 0)));
        }
    }

    @Test
    void originForIsTheInverseOfToWorld() {
        Vec3i local = new Vec3i(1, 2, 5);
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            BlockPos world = StructureOrientation.toWorld(ORIGIN, facing, local);
            assertEquals(ORIGIN, StructureOrientation.originFor(world, facing, local));
        }
    }

    @Test
    void candidateOriginsContainEveryPlacementThatCoversThePart() {
        List<Vec3i> offsets = List.of(new Vec3i(0, 0, 1), new Vec3i(0, 0, 2), new Vec3i(0, 1, 1));
        BlockPos part = new BlockPos(0, 70, 0);
        List<StructureOrientation.Candidate> candidates = StructureOrientation.candidateOrigins(part, offsets, List.of(0, 1));

        assertEquals(8, candidates.size()); // 2 member indices x 4 facings
        Set<BlockPos> distinct = new HashSet<>();
        for (StructureOrientation.Candidate c : candidates) {
            assertEquals(part, StructureOrientation.toWorld(c.origin(), c.facing(), offsets.get(c.memberIndex())));
            distinct.add(c.origin());
        }
        assertEquals(8, distinct.size());
        assertTrue(distinct.contains(part.north(1))); // NORTH-facing controller one block north of member 0
    }

    @Test
    void verticalFacingsUseNorthAsUpAndARightHandedFrame() {
        // Facing UP: back = DOWN, up = NORTH, right = EAST.
        assertEquals(ORIGIN.below(2), StructureOrientation.toWorld(ORIGIN, Direction.UP, new Vec3i(0, 0, 2)));
        assertEquals(ORIGIN.north(), StructureOrientation.toWorld(ORIGIN, Direction.UP, new Vec3i(0, 1, 0)));
        assertEquals(ORIGIN.east(), StructureOrientation.toWorld(ORIGIN, Direction.UP, new Vec3i(1, 0, 0)));
        // Facing DOWN: back = UP, up = NORTH, right = WEST.
        assertEquals(ORIGIN.above(2), StructureOrientation.toWorld(ORIGIN, Direction.DOWN, new Vec3i(0, 0, 2)));
        assertEquals(ORIGIN.west(), StructureOrientation.toWorld(ORIGIN, Direction.DOWN, new Vec3i(1, 0, 0)));
        // Same handedness as horizontal facings: right = back x up for every facing.
        for (Direction facing : Direction.values()) {
            Vec3i back = facing.getOpposite().getNormal();
            Vec3i up = StructureOrientation.up(facing).getNormal();
            assertEquals(back.cross(up), StructureOrientation.right(facing).getNormal(), facing.toString());
        }
    }

    @Test
    void verticalCandidatesRoundTrip() {
        List<Vec3i> offsets = List.of(new Vec3i(1, -1, 2));
        BlockPos part = new BlockPos(5, 70, -3);
        List<StructureOrientation.Candidate> candidates = StructureOrientation.candidateOrigins(part, offsets, List.of(0), true);
        assertEquals(6, candidates.size());
        for (StructureOrientation.Candidate c : candidates) {
            assertEquals(part, StructureOrientation.toWorld(c.origin(), c.facing(), offsets.get(0)), c.facing().toString());
        }
    }

    @Test
    void toLocalInvertsToWorldForAllFacings() {
        Vec3i local = new Vec3i(-1, 2, 4);
        for (Direction facing : Direction.values()) {
            BlockPos world = StructureOrientation.toWorld(ORIGIN, facing, local);
            assertEquals(local, StructureOrientation.toLocal(world.subtract(ORIGIN), facing), facing.toString());
        }
    }

    @Test
    void transformKeepsTheRelativeDirection() {
        // A hatch facing the engine's rear: SOUTH for a north-facing engine.
        assertEquals(Direction.WEST, StructureOrientation.transform(Direction.SOUTH, Direction.NORTH, Direction.EAST));
        assertEquals(Direction.NORTH, StructureOrientation.transform(Direction.SOUTH, Direction.NORTH, Direction.SOUTH));
        // Front of a north-facing structure becomes UP for a structure facing up; world up becomes NORTH there.
        assertEquals(Direction.UP, StructureOrientation.transform(Direction.NORTH, Direction.NORTH, Direction.UP));
        assertEquals(Direction.NORTH, StructureOrientation.transform(Direction.UP, Direction.NORTH, Direction.UP));
        for (Direction from : Direction.values()) {
            for (Direction to : Direction.values()) {
                for (Direction d : Direction.values()) {
                    assertEquals(d, StructureOrientation.transform(StructureOrientation.transform(d, from, to), to, from));
                }
            }
        }
    }

    @Test
    void rotationTurnsHorizontalFacings() {
        for (Direction from : Direction.Plane.HORIZONTAL) {
            for (Direction to : Direction.Plane.HORIZONTAL) {
                assertEquals(to, StructureOrientation.rotation(from, to).rotate(from), from + " -> " + to);
            }
        }
    }
}
