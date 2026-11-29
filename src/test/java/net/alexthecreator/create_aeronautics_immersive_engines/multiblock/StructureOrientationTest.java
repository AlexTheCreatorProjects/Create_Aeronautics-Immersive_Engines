package net.alexthecreator.create_aeronautics_immersive_engines.multiblock;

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
    void verticalFacingIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> StructureOrientation.toWorld(ORIGIN, Direction.UP, Vec3i.ZERO));
    }
}
