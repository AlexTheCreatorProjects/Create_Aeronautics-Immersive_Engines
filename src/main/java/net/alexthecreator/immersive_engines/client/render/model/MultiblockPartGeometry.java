package net.alexthecreator.immersive_engines.client.render.model;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.geometry.IGeometryLoader;
import net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * CLIENT ONLY. Model of the Multiblock Part (Prerelease10.3). Loader {@code immersive_engines:multiblock_part}:
 * <pre>{@code
 * { "loader": "immersive_engines:multiblock_part",
 *   "textures": { "particle": "..." },
 *   "split_models": { "<multiblock id>": "<whole-structure model>", ... } }
 * }</pre>
 * Every whole-structure model is baked once and split into its cells ({@link SplitCellGeometry#split}), rotated by
 * the part's blockstate (structure facing). At render time the part's block entity names its multiblock and offset
 * (model data): a multiblock listed here draws that cell; any other multiblock draws the part's original block model
 * (e.g. Create's Andesite Casing in gearboxes). Ordinary chunk geometry: smooth light, AO, cracks, Sable.
 */
public record MultiblockPartGeometry(Map<ResourceLocation, ResourceLocation> splitModels) implements IUnbakedGeometry<MultiblockPartGeometry> {
    public static final ResourceLocation LOADER_ID = ResourceLocation.fromNamespaceAndPath(ImmersiveEngines.MOD_ID, "multiblock_part");

    @Override
    public void resolveParents(Function<ResourceLocation, UnbakedModel> modelGetter, IGeometryBakingContext context) {
        for (ResourceLocation model : splitModels.values()) {
            modelGetter.apply(model).resolveParents(modelGetter);
        }
    }

    @Override
    public BakedModel bake(IGeometryBakingContext context, ModelBaker baker, Function<Material, TextureAtlasSprite> spriteGetter,
                           ModelState modelState, ItemOverrides overrides) {
        Map<ResourceLocation, MultiblockPartBakedModel.Split> splits = new HashMap<>();
        for (Map.Entry<ResourceLocation, ResourceLocation> e : splitModels.entrySet()) {
            BakedModel whole = baker.bake(e.getValue(), BlockModelRotation.X0_Y0, spriteGetter);
            Map<Vec3i, List<BakedQuad>> cells = SplitCellGeometry.split(whole, modelState);
            splits.put(e.getKey(), new MultiblockPartBakedModel.Split(whole, cells));
        }
        TextureAtlasSprite particle = spriteGetter.apply(context.getMaterial("particle"));
        return new MultiblockPartBakedModel(Map.copyOf(splits), particle);
    }

    /** Reads {@code split_models}. */
    public static final class Loader implements IGeometryLoader<MultiblockPartGeometry> {
        public static final Loader INSTANCE = new Loader();

        private Loader() {
        }

        @Override
        public MultiblockPartGeometry read(JsonObject json, JsonDeserializationContext context) throws JsonParseException {
            Map<ResourceLocation, ResourceLocation> models = new LinkedHashMap<>();
            if (json.has("split_models")) {
                for (Map.Entry<String, JsonElement> e : json.getAsJsonObject("split_models").entrySet()) {
                    models.put(ResourceLocation.parse(e.getKey()), ResourceLocation.parse(e.getValue().getAsString()));
                }
            }
            return new MultiblockPartGeometry(Map.copyOf(models));
        }
    }
}
