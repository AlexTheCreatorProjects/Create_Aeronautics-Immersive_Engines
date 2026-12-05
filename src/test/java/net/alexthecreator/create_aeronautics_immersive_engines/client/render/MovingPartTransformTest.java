package net.alexthecreator.create_aeronautics_immersive_engines.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.StructureOrientation;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The shared moving-part transform used by both the block-entity renderer and the Flywheel visual (Stage 9).
 * Rendering itself cannot be unit-tested; this pins the geometry both paths rely on.
 */
class MovingPartTransformTest {
    private static final float EPS = 1e-4F;
    private static final EngineMovingParts.MovingPart PART = new EngineMovingParts.MovingPart(new Vec3i(1, 0, 2),
            ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("test", "part")),
            new Vector3f(8, 4, 3), Direction.Axis.Z, 0.5F, 0.1F);

    private static Vector3f transform(Direction facing, double crankAngle, float x, float y, float z) {
        PoseStack stack = new PoseStack();
        MovingPartTransform.apply(stack, facing, PART, crankAngle);
        Vector4f v = stack.last().pose().transform(new Vector4f(x, y, z, 1));
        return new Vector3f(v.x, v.y, v.z);
    }

    private static void assertVec(Vector3f expected, Vector3f actual) {
        assertEquals(expected.x, actual.x, EPS, "x");
        assertEquals(expected.y, actual.y, EPS, "y");
        assertEquals(expected.z, actual.z, EPS, "z");
    }

    @Test
    void angleIsCrankTimesRatioTimesVisualFactor() {
        assertEquals(10.0 * 0.5 * 0.1, MovingPartTransform.partAngle(10.0, PART), EPS);
    }

    @Test
    void pivotStaysFixedWhileTheCrankTurns() {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            Vector3f atRest = transform(facing, 0, 8 / 16F, 4 / 16F, 3 / 16F);
            for (double crank = 0.3; crank < 20; crank += 1.7) {
                assertVec(atRest, transform(facing, crank, 8 / 16F, 4 / 16F, 3 / 16F));
            }
        }
    }

    @Test
    void slotCentreLandsOnTheStructureSlotForEveryFacing() {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            BlockPos slot = StructureOrientation.toWorld(BlockPos.ZERO, facing, PART.slot());
            assertVec(new Vector3f(slot.getX() + 0.5F, slot.getY() + 0.5F, slot.getZ() + 0.5F),
                    transform(facing, 0, 0.5F, 0.5F, 0.5F));
        }
    }

    @Test
    void northFacingAtRestIsAPureTranslation() {
        BlockPos slot = MovingPartTransform.slotOffset(Direction.NORTH, PART);
        assertVec(new Vector3f(slot.getX(), slot.getY(), slot.getZ()), transform(Direction.NORTH, 0, 0, 0, 0));
        assertVec(new Vector3f(slot.getX() + 1, slot.getY(), slot.getZ() + 1), transform(Direction.NORTH, 0, 1, 0, 1));
    }
}
