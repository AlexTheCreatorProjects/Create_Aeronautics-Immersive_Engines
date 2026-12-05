package net.alexthecreator.create_aeronautics_immersive_engines.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.StructureOrientation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * CLIENT ONLY. The one transform of a {@link EngineMovingParts.MovingPart}, shared by the block-entity renderer
 * ({@link EngineAnimationRenderer}) and the Flywheel visual ({@link EngineMovingPartsVisual}) so both draw a part in
 * exactly the same place. The pose stack must already be at the controller block's origin (BER: as given; visual:
 * translated to the controller's visual position).
 */
public final class MovingPartTransform {
    private MovingPartTransform() {
    }

    /** Controller-relative block offset of the part's slot. */
    public static BlockPos slotOffset(Direction facing, EngineMovingParts.MovingPart part) {
        return StructureOrientation.toWorld(BlockPos.ZERO, facing, part.slot());
    }

    /** Rotation angle of the part, radians, for a given crank angle. */
    public static float partAngle(double crankAngle, EngineMovingParts.MovingPart part) {
        return (float) (crankAngle * part.speedRatio() * part.visualSpeedFactor());
    }

    /** Applies slot offset, facing (parts are authored facing north) and the rotation about the part's pivot. */
    public static void apply(PoseStack poseStack, Direction facing, EngineMovingParts.MovingPart part, double crankAngle) {
        BlockPos rel = slotOffset(facing, part);
        float yRotation = -(facing.toYRot() + 180.0F);
        float angle = partAngle(crankAngle, part);
        float px = part.pivot().x() / 16.0F;
        float py = part.pivot().y() / 16.0F;
        float pz = part.pivot().z() / 16.0F;

        poseStack.translate(rel.getX() + 0.5, rel.getY(), rel.getZ() + 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(yRotation));
        poseStack.translate(-0.5, 0.0, -0.5);
        poseStack.translate(px, py, pz);
        poseStack.mulPose(switch (part.axis()) {
            case X -> Axis.XP.rotation(angle);
            case Y -> Axis.YP.rotation(angle);
            case Z -> Axis.ZP.rotation(angle);
        });
        poseStack.translate(-px, -py, -pz);
    }
}
