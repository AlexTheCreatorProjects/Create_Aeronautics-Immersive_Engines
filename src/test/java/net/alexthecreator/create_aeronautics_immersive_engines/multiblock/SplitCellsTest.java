package net.alexthecreator.create_aeronautics_immersive_engines.multiblock;

import net.minecraft.core.Vec3i;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SplitCellsTest {
    @Test
    void layoutOffsetMapsToModelSpace() {
        assertEquals(new Vec3i(0, 0, 0), SplitCells.modelCell(Vec3i.ZERO));
        assertEquals(new Vec3i(-1, 0, 2), SplitCells.modelCell(new Vec3i(1, 0, 2)), "engine right = -X");
        assertEquals(new Vec3i(1, 2, 4), SplitCells.modelCell(new Vec3i(-1, 2, 4)));
    }

    @Test
    void faceOnACellBorderBelongsToTheBoxItBounds() {
        // +X side of a box in cell x=-1 lies on the plane x=0: it belongs to cell -1, not 0.
        float[] x = {0, 0, 0, 0};
        float[] y = {0.2F, 0.2F, 0.8F, 0.8F};
        float[] z = {2.1F, 2.9F, 2.9F, 2.1F};
        assertEquals(new Vec3i(-1, 0, 2), SplitCells.cellOf(x, y, z, 1, 0, 0));
        // The -X side of the neighbouring box (cell 0) on the same plane belongs to cell 0.
        assertEquals(new Vec3i(0, 0, 2), SplitCells.cellOf(x, y, z, -1, 0, 0));
    }

    @Test
    void topFaceGoesToTheCellBelowItAndInteriorFacesToTheirOwnCell() {
        float[] x = {0.1F, 0.1F, 0.9F, 0.9F};
        float[] top = {1, 1, 1, 1};
        float[] z = {0.1F, 0.9F, 0.9F, 0.1F};
        assertEquals(new Vec3i(0, 0, 0), SplitCells.cellOf(x, top, z, 0, 1, 0));
        float[] mid = {1.5F, 1.5F, 1.5F, 1.5F};
        assertEquals(new Vec3i(0, 1, 0), SplitCells.cellOf(x, mid, z, 0, 1, 0));
    }

    @Test
    void faceSpanningCellsGoesToTheCellOfItsCentre() {
        float[] x = {0.1F, 0.1F, 0.9F, 0.9F};
        float[] y = {1, 1, 1, 1};
        float[] z = {0, 3, 3, 0}; // long top face over three cells, centre z = 1.5
        assertEquals(new Vec3i(0, 0, 1), SplitCells.cellOf(x, y, z, 0, 1, 0));
    }
}
