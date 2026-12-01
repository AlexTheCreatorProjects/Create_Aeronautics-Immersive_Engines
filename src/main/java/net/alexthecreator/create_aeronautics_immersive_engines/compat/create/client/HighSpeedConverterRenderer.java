package net.alexthecreator.create_aeronautics_immersive_engines.compat.create.client;

import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import net.alexthecreator.create_aeronautics_immersive_engines.compat.create.HighSpeedConverterBlockEntity;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;

/**
 * CLIENT ONLY. Rotating Create half shaft on the converter's Create side (same as Create's motor). Used when Flywheel
 * visualization is unavailable; otherwise the Flywheel visual registered in {@link CreateClientCompat} draws it.
 */
public class HighSpeedConverterRenderer extends KineticBlockEntityRenderer<HighSpeedConverterBlockEntity> {
    public HighSpeedConverterRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected SuperByteBuffer getRotatedModel(HighSpeedConverterBlockEntity be, BlockState state) {
        return CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, state);
    }
}
