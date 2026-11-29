package net.alexthecreator.create_aeronautics_immersive_engines.client;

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
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.model.data.ModelData;

import java.util.List;

/**
 * CLIENT ONLY. Draws the transformed (formed) engine from the controller. While formed, the controller and all parts
 * are invisible blocks (see MultiblockParts) and this renderer draws the combined model in their place.
 * Purely presentational: it reads only the synced FORMED/FACING blockstate and never affects server logic.
 */
public class FormedMultiblockRenderer implements BlockEntityRenderer<EngineControllerBlockEntity> {

    public FormedMultiblockRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(EngineControllerBlockEntity controller, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        BlockState state = controller.getBlockState();
        Level level = controller.getLevel();
        if (level == null || !state.getValue(MultiblockFormation.FORMED)) {
            return;
        }
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        // Pieces are authored facing north; rotate to the real facing (same convention as blockstate y-rotation).
        float yRotation = -(facing.toYRot() + 180.0F);

        ModelManager models = Minecraft.getInstance().getModelManager();
        ModelBlockRenderer blockRenderer = Minecraft.getInstance().getBlockRenderer().getModelRenderer();
        RenderType renderType = Sheets.solidBlockSheet(); // entity-style shading on the block atlas
        VertexConsumer consumer = buffers.getBuffer(renderType);
        BlockPos origin = controller.getBlockPos();

        for (FormedMultiblockModels.Piece piece : FormedMultiblockModels.piecesFor(controller.definition().id())) {
            BlockPos rel = StructureOrientation.toWorld(BlockPos.ZERO, facing, piece.offset());
            // Formed parts do not block light, so the light at the part's own position is meaningful.
            int light = LevelRenderer.getLightColor(level, origin.offset(rel));

            poseStack.pushPose();
            poseStack.translate(rel.getX() + 0.5, rel.getY(), rel.getZ() + 0.5);
            poseStack.mulPose(Axis.YP.rotationDegrees(yRotation));
            poseStack.translate(-0.5, 0.0, -0.5);
            blockRenderer.renderModel(poseStack.last(), consumer, state, models.getModel(piece.model()),
                    1.0F, 1.0F, 1.0F, light, packedOverlay, ModelData.EMPTY, renderType);
            poseStack.popPose();
        }
    }

    /** Cover the whole structure (plus one block for overhanging pieces) so it is not culled when the controller is off-screen. */
    @Override
    public AABB getRenderBoundingBox(EngineControllerBlockEntity controller) {
        BlockPos origin = controller.getBlockPos();
        AABB box = new AABB(origin);
        Direction facing = controller.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        List<FormedMultiblockModels.Piece> pieces = FormedMultiblockModels.piecesFor(controller.definition().id());
        for (FormedMultiblockModels.Piece piece : pieces) {
            box = box.minmax(new AABB(StructureOrientation.toWorld(origin, facing, piece.offset())));
        }
        return box.inflate(1.0);
    }
}
