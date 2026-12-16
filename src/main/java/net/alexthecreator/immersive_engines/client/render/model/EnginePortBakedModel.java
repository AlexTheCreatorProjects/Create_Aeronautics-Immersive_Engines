package net.alexthecreator.immersive_engines.client.render.model;

import net.alexthecreator.immersive_engines.block.custom.EnginePortKind;
import net.alexthecreator.immersive_engines.block.entity.EnginePortBlockEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.IDynamicBakedModel;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.common.util.TriState;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * CLIENT ONLY. Baked formed Engine Port (see {@link EnginePortGeometry}): draws the model of the kind its block entity
 * names ({@link EnginePortBlockEntity#KIND}); without data, or for a kind the file does not list, the engine look.
 */
public class EnginePortBakedModel implements IDynamicBakedModel {
    private final Map<EnginePortKind, BakedModel> kinds;
    private final BakedModel engine;

    public EnginePortBakedModel(Map<EnginePortKind, BakedModel> kinds) {
        this.kinds = kinds;
        this.engine = kinds.get(EnginePortKind.ENGINE);
    }

    private BakedModel model(ModelData data) {
        EnginePortKind kind = data.get(EnginePortBlockEntity.KIND);
        return kind == null ? engine : kinds.getOrDefault(kind, engine);
    }

    @Override
    public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
        if (data.get(EnginePortBlockEntity.KIND) == null && level.getBlockEntity(pos) instanceof EnginePortBlockEntity port) {
            // Levels without a model data manager (Ponder scenes) pass no block entity data: read it directly.
            data = data.derive().with(EnginePortBlockEntity.KIND, port.kind()).build();
        }
        // the child's own data (e.g. the connected textures of the gearbox looks) plus the kind, which picks the child
        EnginePortKind kind = data.get(EnginePortBlockEntity.KIND);
        ModelData child = model(data).getModelData(level, pos, state, data);
        return kind == null || child.get(EnginePortBlockEntity.KIND) == kind ? child : child.derive().with(EnginePortBlockEntity.KIND, kind).build();
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand, ModelData data,
                                    @Nullable RenderType renderType) {
        return model(data).getQuads(state, side, rand, data, renderType);
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource rand, ModelData data) {
        return model(data).getRenderTypes(state, rand, data);
    }

    @Override
    public TriState useAmbientOcclusion(BlockState state, ModelData data, RenderType renderType) {
        return model(data).useAmbientOcclusion(state, data, renderType);
    }

    @Override
    public TextureAtlasSprite getParticleIcon(ModelData data) {
        return model(data).getParticleIcon(data);
    }

    @Override
    public boolean useAmbientOcclusion() {
        return engine.useAmbientOcclusion();
    }

    @Override
    public boolean isGui3d() {
        return engine.isGui3d();
    }

    @Override
    public boolean usesBlockLight() {
        return engine.usesBlockLight();
    }

    @Override
    public boolean isCustomRenderer() {
        return false;
    }

    @SuppressWarnings("deprecation")
    @Override
    public TextureAtlasSprite getParticleIcon() {
        return engine.getParticleIcon();
    }

    @SuppressWarnings("deprecation")
    @Override
    public ItemTransforms getTransforms() {
        return engine.getTransforms();
    }

    @Override
    public ItemOverrides getOverrides() {
        return ItemOverrides.EMPTY;
    }
}
