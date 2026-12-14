package net.alexthecreator.immersive_engines.client.render.model;

import net.alexthecreator.immersive_engines.block.entity.MultiblockPartBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.common.util.TriState;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.IDynamicBakedModel;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * CLIENT ONLY. Baked Multiblock Part model (see {@link MultiblockPartGeometry}): picks, per part, its cell of a split
 * whole-structure model, or delegates everything (quads, render types, AO, particle, model data such as Create's
 * connected textures) to the model of the part's original block.
 */
public class MultiblockPartBakedModel implements IDynamicBakedModel {
    /** Model data of the delegated original block model (e.g. connected-texture data). */
    private static final ModelProperty<ModelData> ORIGINAL_DATA = new ModelProperty<>();

    /** A whole-structure model and its cells (layout offset → quads in block space, rotated). */
    public record Split(BakedModel whole, Map<Vec3i, List<BakedQuad>> cells) {
    }

    private final Map<ResourceLocation, Split> splits;
    private final TextureAtlasSprite particle;

    public MultiblockPartBakedModel(Map<ResourceLocation, Split> splits, TextureAtlasSprite particle) {
        this.splits = splits;
        this.particle = particle;
    }

    @Nullable
    private static MultiblockPartBlockEntity.PartInfo info(ModelData data) {
        return data.get(MultiblockPartBlockEntity.PART);
    }

    @Nullable
    private Split split(@Nullable MultiblockPartBlockEntity.PartInfo info) {
        return info == null ? null : splits.get(info.multiblock());
    }

    private static BakedModel originalModel(BlockState original) {
        return Minecraft.getInstance().getBlockRenderer().getBlockModel(original);
    }

    @Override
    public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData data) {
        MultiblockPartBlockEntity.PartInfo info = info(data);
        if (info == null && level.getBlockEntity(pos) instanceof MultiblockPartBlockEntity part) {
            // Levels without a model data manager (Ponder scenes) pass no block entity data: read it directly.
            data = part.getModelData();
            info = info(data);
        }
        if (info == null || split(info) != null || info.original() == null) {
            return data;
        }
        ModelData original = originalModel(info.original()).getModelData(level, pos, info.original(), ModelData.EMPTY);
        return data.derive().with(ORIGINAL_DATA, original).build();
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand, ModelData data,
                                    @Nullable RenderType renderType) {
        MultiblockPartBlockEntity.PartInfo info = info(data);
        Split split = split(info);
        if (split != null) {
            if (side != null || (renderType != null && !split.whole().getRenderTypes(state, rand, ModelData.EMPTY).contains(renderType))) {
                return List.of();
            }
            return split.cells().getOrDefault(info.offset(), List.of());
        }
        if (info == null || info.original() == null) {
            return List.of();
        }
        ModelData original = data.get(ORIGINAL_DATA);
        return originalModel(info.original()).getQuads(info.original(), side, rand, original != null ? original : ModelData.EMPTY, renderType);
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource rand, ModelData data) {
        MultiblockPartBlockEntity.PartInfo info = info(data);
        Split split = split(info);
        if (split != null) {
            return split.whole().getRenderTypes(state, rand, ModelData.EMPTY);
        }
        if (info != null && info.original() != null) {
            ModelData original = data.get(ORIGINAL_DATA);
            return originalModel(info.original()).getRenderTypes(info.original(), rand, original != null ? original : ModelData.EMPTY);
        }
        return ChunkRenderTypeSet.of(RenderType.solid());
    }

    @Override
    public TriState useAmbientOcclusion(BlockState state, ModelData data, RenderType renderType) {
        MultiblockPartBlockEntity.PartInfo info = info(data);
        Split split = split(info);
        if (split != null) {
            return split.whole().useAmbientOcclusion(state, ModelData.EMPTY, renderType);
        }
        if (info != null && info.original() != null) {
            return originalModel(info.original()).useAmbientOcclusion(info.original(), ModelData.EMPTY, renderType);
        }
        return TriState.DEFAULT;
    }

    @Override
    public TextureAtlasSprite getParticleIcon(ModelData data) {
        MultiblockPartBlockEntity.PartInfo info = info(data);
        Split split = split(info);
        if (split != null) {
            return split.whole().getParticleIcon(ModelData.EMPTY);
        }
        if (info != null && info.original() != null) {
            return originalModel(info.original()).getParticleIcon(ModelData.EMPTY);
        }
        return particle;
    }

    @Override
    public boolean useAmbientOcclusion() {
        return true;
    }

    @Override
    public boolean isGui3d() {
        return false;
    }

    @Override
    public boolean usesBlockLight() {
        return true;
    }

    @Override
    public boolean isCustomRenderer() {
        return false;
    }

    @Override
    public TextureAtlasSprite getParticleIcon() {
        return particle;
    }

    @Override
    public ItemOverrides getOverrides() {
        return ItemOverrides.EMPTY;
    }
}
