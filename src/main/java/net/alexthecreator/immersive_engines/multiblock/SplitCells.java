package net.alexthecreator.immersive_engines.multiblock;

import net.minecraft.core.Vec3i;

/**
 * Pure math of split structure models, used by the client model loader ({@code client/render/model/SplitCellGeometry}); kept here (common, no client classes) so it is unit-testable.
 *
 * <p><b>Model space</b> of a whole-structure model (OBJ or JSON), in blocks: the controller block occupies
 * 0..1 on every axis and the structure is authored with the controller facing NORTH, so a member at layout offset
 * {@code (right, up, back)} occupies the cell whose min corner is {@code (-right, up, back)} — "back" runs towards
 * +Z, the engine's right-hand side (seen from the front) is −X, up is +Y.
 */
public final class SplitCells {
    /** How far a face's centre is pushed into its own solid before choosing a cell (blocks). */
    static final float INSET = 1.0e-3F;

    private SplitCells() {
    }

    /** Min corner, in model space, of the cell of layout offset {@code (right, up, back)}. */
    public static Vec3i modelCell(Vec3i layoutOffset) {
        return new Vec3i(-layoutOffset.getX(), layoutOffset.getY(), layoutOffset.getZ());
    }

    /**
     * Cell a face belongs to: the cell containing its centre, moved a tiny bit against its outward normal. So a face
     * lying exactly on a cell boundary (the side of a box) goes to the cell of the box it bounds, and a face that spans
     * several cells is drawn by exactly one block (the one holding its centre).
     *
     * @param x,y,z  the face's vertex positions, model space (blocks)
     * @param nx,ny,nz its outward normal (unit or axis vector)
     */
    public static Vec3i cellOf(float[] x, float[] y, float[] z, float nx, float ny, float nz) {
        float cx = 0, cy = 0, cz = 0;
        for (int i = 0; i < x.length; i++) {
            cx += x[i];
            cy += y[i];
            cz += z[i];
        }
        cx = cx / x.length - nx * INSET;
        cy = cy / y.length - ny * INSET;
        cz = cz / z.length - nz * INSET;
        return new Vec3i((int) Math.floor(cx), (int) Math.floor(cy), (int) Math.floor(cz));
    }

    /**
     * {@link #cellOf} for a model whose geometry spans the cells {@code minCell..maxCell} (see {@link #minCell} /
     * {@link #maxCell}). A face on the model's outer surface that faces <i>inwards</i> (e.g. the underside of a top
     * grille plane, seen from inside) would go to the cell outside the model, where no block draws it; it goes to the
     * cell on its other side instead.
     */
    public static Vec3i cellOf(float[] x, float[] y, float[] z, float nx, float ny, float nz, Vec3i minCell, Vec3i maxCell) {
        Vec3i cell = cellOf(x, y, z, nx, ny, nz);
        if (within(cell, minCell, maxCell)) {
            return cell;
        }
        Vec3i other = cellOf(x, y, z, -nx, -ny, -nz);
        return within(other, minCell, maxCell) ? other : cell;
    }

    /** Lowest cell touched by geometry whose smallest coordinates are {@code (x, y, z)} (blocks). */
    public static Vec3i minCell(float x, float y, float z) {
        return new Vec3i((int) Math.floor(x + INSET), (int) Math.floor(y + INSET), (int) Math.floor(z + INSET));
    }

    /** Highest cell touched by geometry whose largest coordinates are {@code (x, y, z)} (blocks). */
    public static Vec3i maxCell(float x, float y, float z) {
        return new Vec3i((int) Math.ceil(x - INSET) - 1, (int) Math.ceil(y - INSET) - 1, (int) Math.ceil(z - INSET) - 1);
    }

    private static boolean within(Vec3i c, Vec3i min, Vec3i max) {
        return c.getX() >= min.getX() && c.getX() <= max.getX() && c.getY() >= min.getY() && c.getY() <= max.getY()
                && c.getZ() >= min.getZ() && c.getZ() <= max.getZ();
    }
}
