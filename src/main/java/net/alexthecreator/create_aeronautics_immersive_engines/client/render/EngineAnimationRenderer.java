package net.alexthecreator.create_aeronautics_immersive_engines.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.client.render.animation.EngineAnimationContext;
import net.alexthecreator.create_aeronautics_immersive_engines.client.render.animation.EngineFlywheelApi;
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
 * CLIENT ONLY. Draws the moving parts of a formed engine (see {@link EngineFlywheelApi}). Static formed geometry is
 * chunk-rendered via blockstates; only parts that move are drawn here each frame. Purely presentational: it reads the
 * synced formed blockstate and the client-side crank angle, and never affects the simulation.
 *
 * <p>Since Stage 9 this is the <b>fallback</b>: when Flywheel visualization is active (default with Create),
 * {@link EngineMovingPartsVisual} draws the parts instanced and this renderer is skipped. It still runs when the
 * Flywheel backend is "off" or unsupported. Both use {@link MovingPartTransform}, so they draw the same thing.
 * Parts use per-part flat light, not vanilla smooth lighting/AO.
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
        EngineFlywheelApi.EngineAnimations animations = EngineFlywheelApi.animationsFor(controller.definition().id());
        List<EngineFlywheelApi.MovingPart> parts = animations.parts();
        if (parts.isEmpty()) {
            return;
        }
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        EngineAnimationContext ctx = EngineAnimationContext.of(controller, partialTick, animations.visualSpeed());

        ModelBlockRenderer blockRenderer = Minecraft.getInstance().getBlockRenderer().getModelRenderer();
        RenderType renderType = Sheets.solidBlockSheet();
        VertexConsumer consumer = buffers.getBuffer(renderType);
        BlockPos origin = controller.getBlockPos();

        for (EngineFlywheelApi.MovingPart part : parts) {
            if (!part.visible().test(ctx)) {
                continue;
            }
            int light = LevelRenderer.getLightColor(level, origin.offset(MovingPartTransform.slotOffset(facing, part))); // formed blocks do not block light
            poseStack.pushPose();
            MovingPartTransform.apply(poseStack, facing, part, ctx);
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
            for (EngineFlywheelApi.MovingPart part : EngineFlywheelApi.partsFor(controller.definition().id())) {
                box = box.minmax(new AABB(StructureOrientation.toWorld(origin, facing, part.slot())));
            }
        }
        return box.inflate(1.0);
    }
}
