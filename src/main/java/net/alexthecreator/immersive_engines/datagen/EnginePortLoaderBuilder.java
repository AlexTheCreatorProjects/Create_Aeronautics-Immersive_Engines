package net.alexthecreator.immersive_engines.datagen;

import com.google.gson.JsonObject;
import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.custom.EnginePortKind;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.CustomLoaderBuilder;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.minecraft.resources.ResourceLocation;

import java.util.EnumMap;
import java.util.Map;

/** Writes {@code immersive_engines:engine_port} models (see client/render/model/EnginePortGeometry). */
public class EnginePortLoaderBuilder extends CustomLoaderBuilder<BlockModelBuilder> {
    private record Kind(ModelFile model, int y) {
    }

    private final Map<EnginePortKind, Kind> kinds = new EnumMap<>(EnginePortKind.class);

    public EnginePortLoaderBuilder(BlockModelBuilder parent, ExistingFileHelper existingFileHelper) {
        super(ResourceLocation.fromNamespaceAndPath(ImmersiveEngines.MOD_ID, "engine_port"), parent, existingFileHelper, false);
    }

    /** The look of one kind, with an extra y rotation (degrees) on top of the blockstate's. */
    public EnginePortLoaderBuilder kind(EnginePortKind kind, ModelFile model, int y) {
        kinds.put(kind, new Kind(model, y));
        return this;
    }

    @Override
    public JsonObject toJson(JsonObject json) {
        json = super.toJson(json);
        JsonObject all = new JsonObject();
        for (Map.Entry<EnginePortKind, Kind> e : kinds.entrySet()) {
            JsonObject entry = new JsonObject();
            entry.addProperty("model", e.getValue().model().getLocation().toString());
            if (e.getValue().y() != 0) {
                entry.addProperty("y", e.getValue().y());
            }
            all.add(e.getKey().getSerializedName(), entry);
        }
        json.add("kinds", all);
        return json;
    }
}
