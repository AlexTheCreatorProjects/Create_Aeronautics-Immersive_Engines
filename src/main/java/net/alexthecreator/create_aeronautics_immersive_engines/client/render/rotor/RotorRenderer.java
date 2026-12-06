package net.alexthecreator.create_aeronautics_immersive_engines.client.render.rotor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.alexthecreator.create_aeronautics_immersive_engines.compat.sable.PropellerRotorHost;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * CLIENT ONLY. Fallback rotor drawing when Flywheel visualization is unavailable (backend "off"); with Flywheel on,
 * {@link RotorVisual} is used and this renderer is skipped. Same table and transform, so both draw the same rotor.
 */
public class RotorRenderer<T extends BlockEntity & PropellerRotorHost> implements BlockEntityRenderer<T> {
    public RotorRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(T blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int packedLight, int packedOverlay) {
        Level level = blockEntity.getLevel();
        RotorModels.RotorLayout layout = RotorModels.layout(blockEntity.rotorKind());
        if (level == null || layout == null) {
            return;
        }
        Direction facing = blockEntity.rotorFacing();
        float angle = blockEntity.rotorAngle(partialTick);
        int light = LevelRenderer.getLightColor(level, RotorTransform.lightPos(blockEntity.getBlockPos(), facing, layout));
        Minecraft minecraft = Minecraft.getInstance();
        ModelBlockRenderer blockRenderer = minecraft.getBlockRenderer().getModelRenderer();
        BakedModel hub = minecraft.getModelManager().getModel(layout.hub());
        BakedModel blade = minecraft.getModelManager().getModel(layout.bladeSegment());
        RenderType renderType = Sheets.solidBlockSheet();
        VertexConsumer consumer = buffers.getBuffer(renderType);
        for (int part = 0; part < RotorTransform.partCount(layout); part++) {
            poseStack.pushPose();
            RotorTransform.apply(poseStack, facing, layout, angle, part);
            blockRenderer.renderModel(poseStack.last(), consumer, blockEntity.getBlockState(), part == 0 ? hub : blade,
                    1.0F, 1.0F, 1.0F, light, packedOverlay, ModelData.EMPTY, renderType);
            poseStack.popPose();
        }
    }

    /** The whole rotor disk, so blade tips far from the block are not culled with it. */
    @Override
    public AABB getRenderBoundingBox(T blockEntity) {
        BlockPos pos = blockEntity.getBlockPos();
        RotorModels.RotorLayout layout = RotorModels.layout(blockEntity.rotorKind());
        double reach = layout == null ? 1 : layout.radius() + layout.axialOffset() + 1;
        return new AABB(pos).inflate(reach);
    }

    @Override
    public boolean shouldRenderOffScreen(T blockEntity) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 256;
    }
}
