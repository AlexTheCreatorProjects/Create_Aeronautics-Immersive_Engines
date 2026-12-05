package net.alexthecreator.create_aeronautics_immersive_engines.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.CustomLoaderBuilder;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/** Writes {@code create_aeronautics_immersive_engines:split_cell} models (see client/render/model/SplitCellGeometry). */
public class SplitCellLoaderBuilder extends CustomLoaderBuilder<BlockModelBuilder> {
    private ResourceLocation model;
    private Vec3i cell;

    public SplitCellLoaderBuilder(BlockModelBuilder parent, ExistingFileHelper existingFileHelper) {
        super(ResourceLocation.fromNamespaceAndPath(CreateAeronauticsImmersiveEngines.MOD_ID, "split_cell"), parent, existingFileHelper, false);
    }

    /** The whole-structure model to cut (hand-written, e.g. an OBJ model JSON). */
    public SplitCellLoaderBuilder model(ResourceLocation model) {
        this.model = model;
        return this;
    }

    /** Layout offset {@code (right, up, back)} of the block that shows this cell. */
    public SplitCellLoaderBuilder cell(Vec3i cell) {
        this.cell = cell;
        return this;
    }

    @Override
    public JsonObject toJson(JsonObject json) {
        json = super.toJson(json);
        json.addProperty("model", model.toString());
        JsonArray array = new JsonArray();
        array.add(cell.getX());
        array.add(cell.getY());
        array.add(cell.getZ());
        json.add("cell", array);
        return json;
    }
}
