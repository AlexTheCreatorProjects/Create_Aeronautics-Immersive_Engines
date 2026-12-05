package net.alexthecreator.create_aeronautics_immersive_engines.client.render.model;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * CLIENT ONLY. A block's cell of a split model (see {@link SplitCellGeometry}). Everything except the quads (render
 * types, particle texture, AO, transforms) comes from the whole model. All quads are unculled: formed blocks do not
 * occlude anyway, and the whole model's cull faces would refer to the controller block. One render type per whole
 * model is assumed (the cell's quads are returned for each render type the whole model reports).
 */
public class SplitCellBakedModel extends BakedModelWrapper<BakedModel> {
    private final List<BakedQuad> quads;

    public SplitCellBakedModel(BakedModel whole, List<BakedQuad> quads) {
        super(whole);
        this.quads = quads;
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand) {
        return side == null ? quads : List.of();
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand, ModelData extraData,
                                    @Nullable RenderType renderType) {
        return side == null ? quads : List.of();
    }
}
