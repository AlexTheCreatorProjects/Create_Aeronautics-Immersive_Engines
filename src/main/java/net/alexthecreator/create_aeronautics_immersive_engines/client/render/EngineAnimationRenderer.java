package net.alexthecreator.create_aeronautics_immersive_engines.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.MultiblockFormation;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.StructureOrientation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.model.data.ModelData;

import java.util.List;

/**
 * CLIENT ONLY. Draws the moving parts of a formed engine (see {@link EngineMovingParts}). Static formed geometry is
 * chunk-rendered via blockstates; only parts that move are drawn here each frame. Purely presentational: it reads the
 * synced formed blockstate and the client-side crank angle, and never affects the simulation.
 *
 * <p>Note: parts drawn here use per-part light and entity-style shading, not vanilla smooth lighting/AO. If many or
 * complex moving parts are added later, an instanced renderer (Flywheel, bundled with Create) is the planned upgrade.
 */
public class EngineAnimationRenderer implements BlockEntityRenderer<EngineControllerBlockEntity> {

    public EngineAnimationRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(EngineControllerBlockEntity controller, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        BlockState state = controller.getBlockState();
        Level level = controller.getLevel();
        if (level == null || !MultiblockFormation.isFormed(state)) {
            return;
        }
        List<EngineMovingParts.MovingPart> parts = EngineMovingParts.partsFor(controller.definition().id());
        if (parts.isEmpty()) {
            return;
        }
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        float yRotation = -(facing.toYRot() + 180.0F); // parts are authored facing north
        double crankAngle = controller.getCrankAngle(partialTick);

        ModelBlockRenderer blockRenderer = Minecraft.getInstance().getBlockRenderer().getModelRenderer();
        RenderType renderType = Sheets.solidBlockSheet();
        VertexConsumer consumer = buffers.getBuffer(renderType);
        BlockPos origin = controller.getBlockPos();

        for (EngineMovingParts.MovingPart part : parts) {
            BlockPos rel = StructureOrientation.toWorld(BlockPos.ZERO, facing, part.slot());
            int light = LevelRenderer.getLightColor(level, origin.offset(rel)); // formed blocks do not block light
            float angle = (float) (crankAngle * part.speedRatio() * part.visualSpeedFactor());

            poseStack.pushPose();
            poseStack.translate(rel.getX() + 0.5, rel.getY(), rel.getZ() + 0.5);
            poseStack.mulPose(Axis.YP.rotationDegrees(yRotation));
            poseStack.translate(-0.5, 0.0, -0.5);
            poseStack.translate(part.pivot().x() / 16.0, part.pivot().y() / 16.0, part.pivot().z() / 16.0);
            poseStack.mulPose(switch (part.axis()) {
                case X -> Axis.XP.rotation(angle);
                case Y -> Axis.YP.rotation(angle);
                case Z -> Axis.ZP.rotation(angle);
            });
            poseStack.translate(-part.pivot().x() / 16.0, -part.pivot().y() / 16.0, -part.pivot().z() / 16.0);
            blockRenderer.renderModel(poseStack.last(), consumer, state,
                    Minecraft.getInstance().getModelManager().getModel(part.model()),
                    1.0F, 1.0F, 1.0F, light, packedOverlay, ModelData.EMPTY, renderType);
            poseStack.popPose();
        }
    }

    /** Cover every slot that has a moving part (+1 block for overhang) so parts are not culled with the controller. */
    @Override
    public AABB getRenderBoundingBox(EngineControllerBlockEntity controller) {
        BlockPos origin = controller.getBlockPos();
        AABB box = new AABB(origin);
        BlockState state = controller.getBlockState();
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
            for (EngineMovingParts.MovingPart part : EngineMovingParts.partsFor(controller.definition().id())) {
                box = box.minmax(new AABB(StructureOrientation.toWorld(origin, facing, part.slot())));
            }
        }
        return box.inflate(1.0);
    }
}
