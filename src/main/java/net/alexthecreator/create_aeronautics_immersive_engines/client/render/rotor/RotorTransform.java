package net.alexthecreator.create_aeronautics_immersive_engines.client.render.rotor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** CLIENT ONLY. Shared placement of rotor parts for the Flywheel visual and the fallback renderer (see {@link RotorModels}). */
public final class RotorTransform {
    private RotorTransform() {
    }

    /** Number of model instances a layout needs: the hub plus every blade segment. */
    public static int partCount(RotorModels.RotorLayout layout) {
        return 1 + layout.blades() * layout.segments();
    }

    /**
     * Applies the transform of part {@code part} (0 = hub, then blade-major segments) to a pose stack positioned at
     * the block entity's block origin. {@code angle} is the blade angle in degrees.
     */
    public static void apply(PoseStack poseStack, Direction facing, RotorModels.RotorLayout layout, float angle, int part) {
        poseStack.translate(0.5, 0.5, 0.5);
        poseStack.mulPose(facing.getRotation()); // model +Y (rotor axis, air side) -> FACING
        poseStack.translate(0, layout.axialOffset(), 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(angle));
        if (part > 0) {
            int index = part - 1;
            int blade = index / layout.segments();
            int segment = index % layout.segments();
            poseStack.mulPose(Axis.YP.rotationDegrees(blade * 360F / layout.blades()));
            poseStack.translate(layout.bladeStart() + segment + 0.5F, 0, 0);
        }
        poseStack.translate(-0.5, -0.5, -0.5);
    }

    /** The block whose light the rotor uses: the one containing the rotor centre. */
    public static BlockPos lightPos(BlockPos origin, Direction facing, RotorModels.RotorLayout layout) {
        return origin.relative(facing, Math.round(layout.axialOffset()));
    }
}
