package net.alexthecreator.create_aeronautics_immersive_engines.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.alexthecreator.create_aeronautics_immersive_engines.client.render.animation.EngineAnimationContext;
import net.alexthecreator.create_aeronautics_immersive_engines.client.render.animation.EngineFlywheelApi;
import net.alexthecreator.create_aeronautics_immersive_engines.client.render.animation.PartAnimation;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.StructureOrientation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * CLIENT ONLY. The one transform of a {@link EngineFlywheelApi.MovingPart}, shared by the block-entity renderer
 * ({@link EngineAnimationRenderer}) and the Flywheel visual ({@link EngineMovingPartsVisual}) so both draw a part in
 * exactly the same place. The pose stack must already be at the controller block's origin (BER: as given; visual:
 * translated to the controller's visual position).
 */
public final class MovingPartTransform {
    private MovingPartTransform() {
    }

    /** Controller-relative block offset of the part's slot. */
    public static BlockPos slotOffset(Direction facing, EngineFlywheelApi.MovingPart part) {
        return StructureOrientation.toWorld(BlockPos.ZERO, facing, part.slot());
    }

    /** Applies slot offset and facing (parts are authored facing north), then the part's animation steps in order. */
    public static void apply(PoseStack poseStack, Direction facing, EngineFlywheelApi.MovingPart part, EngineAnimationContext ctx) {
        BlockPos rel = slotOffset(facing, part);
        float yRotation = -(facing.toYRot() + 180.0F);
        poseStack.translate(rel.getX() + 0.5, rel.getY(), rel.getZ() + 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(yRotation));
        poseStack.translate(-0.5, 0.0, -0.5);
        for (PartAnimation animation : part.animations()) {
            animation.apply(ctx, poseStack);
        }
    }
}
