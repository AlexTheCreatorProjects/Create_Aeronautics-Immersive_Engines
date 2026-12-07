package net.alexthecreator.create_aeronautics_immersive_engines.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.alexthecreator.create_aeronautics_immersive_engines.client.render.animation.EngineAnimationContext;
import net.alexthecreator.create_aeronautics_immersive_engines.client.render.animation.EngineFlywheelApi;
import net.alexthecreator.create_aeronautics_immersive_engines.client.render.animation.PartAnimation;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.StructureOrientation;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.engine.EngineState;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The shared moving-part transform used by both the block-entity renderer and the Flywheel visual (Stage 9), driven
 * by {@link EngineFlywheelApi} part declarations (Prerelease2). Rendering itself cannot be unit-tested; this pins the
 * geometry both paths rely on.
 */
class MovingPartTransformTest {
    private static final float EPS = 1e-4F;
    private static final Vector3f PIVOT = new Vector3f(8, 4, 3);
    private static final EngineFlywheelApi.MovingPart PART = part(List.of(PartAnimation.spinWithCrank(PIVOT, Direction.Axis.Z, 0.5F)));

    private static EngineFlywheelApi.MovingPart part(List<PartAnimation> animations) {
        return new EngineFlywheelApi.MovingPart("part", new Vec3i(1, 0, 2),
                ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath("test", "part")), animations, ctx -> true);
    }

    private static EngineAnimationContext ctx(EngineState state, double visualCrankAngle) {
        return new EngineAnimationContext(visualCrankAngle * 10, visualCrankAngle, state, 1.0, 1000, 0.5, 0);
    }

    private static Vector3f transform(EngineFlywheelApi.MovingPart part, Direction facing, EngineAnimationContext ctx,
                                      float x, float y, float z) {
        PoseStack stack = new PoseStack();
        MovingPartTransform.apply(stack, facing, part, ctx);
        Vector4f v = stack.last().pose().transform(new Vector4f(x, y, z, 1));
        return new Vector3f(v.x, v.y, v.z);
    }

    private static Vector3f transform(Direction facing, double visualCrankAngle, float x, float y, float z) {
        return transform(PART, facing, ctx(EngineState.RUNNING, visualCrankAngle), x, y, z);
    }

    private static void assertVec(Vector3f expected, Vector3f actual) {
        assertEquals(expected.x, actual.x, EPS, "x");
        assertEquals(expected.y, actual.y, EPS, "y");
        assertEquals(expected.z, actual.z, EPS, "z");
    }

    @Test
    void spinAngleIsVisualCrankAngleTimesRatio() {
        // A point one block right of the pivot, north facing, a quarter turn of the part (ratio 0.5 → crank π).
        Vector3f atRest = transform(Direction.NORTH, 0, PIVOT.x / 16 + 1, PIVOT.y / 16, PIVOT.z / 16);
        Vector3f turned = transform(Direction.NORTH, Math.PI, PIVOT.x / 16 + 1, PIVOT.y / 16, PIVOT.z / 16);
        assertEquals(atRest.z, turned.z, EPS, "rotation about Z keeps z");
        assertEquals(1.0, Math.hypot(turned.x - (atRest.x - 1), turned.y - atRest.y), EPS, "radius kept");
        assertEquals(atRest.y + 1, turned.y, EPS, "quarter turn moves the point up by the radius");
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

    @Test
    void crankingOnlyStepRunsOnlyWhileCranking() {
        PartAnimation slide = PartAnimation.slideWithCrank(Direction.Axis.Y, 16, (float) (Math.PI / 2), 1);
        EngineFlywheelApi.MovingPart starter = part(List.of(slide.onlyWhile(EngineAnimationContext::isCranking)));
        Vector3f rest = transform(starter, Direction.NORTH, ctx(EngineState.RUNNING, 0), 0, 0, 0);
        Vector3f cranking = transform(starter, Direction.NORTH, ctx(EngineState.CRANKING, 0), 0, 0, 0);
        assertEquals(rest.y + 1, cranking.y, EPS, "sin(π/2) × 16 px = 1 block up while cranking");
        assertNotEquals(rest.y, cranking.y);
    }

    @Test
    void builderVisibilityRulesFollowTheState() {
        var id = ResourceLocation.fromNamespaceAndPath("test", "engine_" + System.nanoTime());
        EngineFlywheelApi.engine(id)
                .part("glow", 0, 0, 0).visibleOnlyWhileCranking().add()
                .part("static", 0, 0, 0).hiddenWhileCranking().add();
        List<EngineFlywheelApi.MovingPart> parts = EngineFlywheelApi.partsFor(id);
        assertEquals(2, parts.size());
        assertTrue(parts.get(0).visible().test(ctx(EngineState.CRANKING, 0)));
        assertFalse(parts.get(0).visible().test(ctx(EngineState.RUNNING, 0)));
        assertFalse(parts.get(1).visible().test(ctx(EngineState.CRANKING, 0)));
        assertTrue(parts.get(1).visible().test(ctx(EngineState.STOPPED, 0)));
    }
}
