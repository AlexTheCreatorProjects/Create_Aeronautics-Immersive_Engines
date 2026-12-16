package net.alexthecreator.immersive_engines.client.render.model;

import com.google.gson.JsonDeserializationContext;
import com.simibubi.create.AllSpriteShifts;
import com.simibubi.create.content.decoration.encasing.EncasedCTBehaviour;
import com.simibubi.create.foundation.block.connected.CTModel;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.custom.EnginePortKind;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.neoforged.neoforge.client.model.SimpleModelState;
import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.geometry.IGeometryLoader;
import net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;

/**
 * CLIENT ONLY. Formed Engine Port model (Prerelease10.4). Loader {@code immersive_engines:engine_port}:
 * <pre>{@code
 * { "loader": "immersive_engines:engine_port",
 *   "kinds": { "engine": { "model": "<model>", "y": 90 }, "gearbox_input": { "model": "<model>" }, ... } }
 * }</pre>
 * One model per {@link EnginePortKind}, each baked with the blockstate's rotation plus its own extra {@code y}
 * (degrees, multiple of 90; e.g. the fuel pipe, authored along Z). The port's block entity names its kind (model
 * data), see {@link EnginePortBakedModel}. The blockstate still chooses the formed facing and the mode.
 */
public record EnginePortGeometry(Map<EnginePortKind, Kind> kinds) implements IUnbakedGeometry<EnginePortGeometry> {
    public static final ResourceLocation LOADER_ID = ResourceLocation.fromNamespaceAndPath(ImmersiveEngines.MOD_ID, "engine_port");

    /** One kind's model and extra y rotation. */
    public record Kind(ResourceLocation model, int y) {
    }

    @Override
    public void resolveParents(Function<ResourceLocation, UnbakedModel> modelGetter, IGeometryBakingContext context) {
        for (Kind kind : kinds.values()) {
            modelGetter.apply(kind.model()).resolveParents(modelGetter);
        }
    }

    @Override
    public BakedModel bake(IGeometryBakingContext context, ModelBaker baker, Function<Material, TextureAtlasSprite> spriteGetter,
                           ModelState modelState, ItemOverrides overrides) {
        Map<EnginePortKind, BakedModel> baked = new EnumMap<>(EnginePortKind.class);
        for (Map.Entry<EnginePortKind, Kind> e : kinds.entrySet()) {
            ModelState state = e.getValue().y() == 0 ? modelState : new SimpleModelState(
                    modelState.getRotation().compose(BlockModelRotation.by(0, e.getValue().y()).getRotation()), modelState.isUvLocked());
            BakedModel model = baker.bake(e.getValue().model(), state, spriteGetter);
            if (e.getKey().isGearbox()) {
                // gearbox ports draw an Andesite Casing that joins its neighbours (see CasingConnectedTextures)
                model = new CTModel(model, new EncasedCTBehaviour(AllSpriteShifts.ANDESITE_CASING));
            }
            baked.put(e.getKey(), model);
        }
        if (!baked.containsKey(EnginePortKind.ENGINE)) {
            throw new IllegalStateException("engine_port model needs an \"engine\" kind");
        }
        return new EnginePortBakedModel(baked);
    }

    /** Reads {@code kinds}. */
    public static final class Loader implements IGeometryLoader<EnginePortGeometry> {
        public static final Loader INSTANCE = new Loader();

        private Loader() {
        }

        @Override
        public EnginePortGeometry read(JsonObject json, JsonDeserializationContext context) throws JsonParseException {
            Map<EnginePortKind, Kind> kinds = new EnumMap<>(EnginePortKind.class);
            for (Map.Entry<String, JsonElement> e : GsonHelper.getAsJsonObject(json, "kinds").entrySet()) {
                EnginePortKind kind = EnginePortKind.byName(e.getKey());
                if (!kind.getSerializedName().equals(e.getKey())) {
                    throw new JsonParseException("unknown engine port kind: " + e.getKey());
                }
                JsonObject entry = e.getValue().getAsJsonObject();
                kinds.put(kind, new Kind(ResourceLocation.parse(GsonHelper.getAsString(entry, "model")), GsonHelper.getAsInt(entry, "y", 0)));
            }
            return new EnginePortGeometry(Map.copyOf(kinds));
        }
    }
}
