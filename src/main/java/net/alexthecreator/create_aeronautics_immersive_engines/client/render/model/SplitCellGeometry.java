package net.alexthecreator.create_aeronautics_immersive_engines.client.render.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.math.Transformation;
import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.SplitCells;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.model.QuadTransformers;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.geometry.IGeometryBakingContext;
import net.neoforged.neoforge.client.model.geometry.IGeometryLoader;
import net.neoforged.neoforge.client.model.geometry.IUnbakedGeometry;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * CLIENT ONLY. One block's cell of a whole-structure model ("split model"; own implementation of the idea Immersive
 * Engineering uses for its multiblocks). Loader {@code create_aeronautics_immersive_engines:split_cell}:
 * <pre>{@code
 * { "loader": "create_aeronautics_immersive_engines:split_cell",
 *   "model": "create_aeronautics_immersive_engines:block/formed/i4/engine",   // any model: OBJ, JSON, ...
 *   "cell": [right, up, back] }                                                // layout offset of this block
 * }</pre>
 * At bake time the whole model is baked once (unrotated; vanilla caches it), every face whose centre lies in this
 * cell ({@link SplitCells}) is moved into the block (0..1) and rotated by the blockstate's {@code y}, exactly like a
 * normal block model. The result is ordinary chunk geometry: smooth light, AO, breaking cracks and Sable sub-levels
 * work as for any block. Render type, particle texture, AO flag etc. come from the whole model. Faces are not clipped:
 * a face crossing a cell border is drawn whole by the block holding its centre, so split long faces at block borders.
 */
public record SplitCellGeometry(ResourceLocation model, Vec3i cell) implements IUnbakedGeometry<SplitCellGeometry> {
    public static final ResourceLocation LOADER_ID =
            ResourceLocation.fromNamespaceAndPath(CreateAeronauticsImmersiveEngines.MOD_ID, "split_cell");

    @Override
    public void resolveParents(Function<ResourceLocation, UnbakedModel> modelGetter, IGeometryBakingContext context) {
        modelGetter.apply(model).resolveParents(modelGetter); // load the whole model (and its parents) as a dependency
    }

    @Override
    public BakedModel bake(IGeometryBakingContext context, ModelBaker baker, Function<Material, TextureAtlasSprite> spriteGetter,
                           ModelState modelState, ItemOverrides overrides) {
        BakedModel whole = baker.bake(model, BlockModelRotation.X0_Y0, spriteGetter);
        Vec3i target = SplitCells.modelCell(cell);
        Transformation toBlock = modelState.getRotation().blockCenterToCorner()
                .compose(new Transformation(new Matrix4f().translation(-target.getX(), -target.getY(), -target.getZ())));
        IQuadTransformer transformer = QuadTransformers.applying(toBlock);

        RandomSource random = RandomSource.create(42L);
        List<BakedQuad> all = new ArrayList<>(whole.getQuads(null, null, random, ModelData.EMPTY, null));
        for (Direction side : Direction.values()) {
            all.addAll(whole.getQuads(null, side, random, ModelData.EMPTY, null));
        }
        List<BakedQuad> quads = new ArrayList<>();
        float[] x = new float[4];
        float[] y = new float[4];
        float[] z = new float[4];
        for (BakedQuad quad : all) {
            int[] v = quad.getVertices();
            for (int i = 0; i < 4; i++) {
                int offset = i * IQuadTransformer.STRIDE + IQuadTransformer.POSITION;
                x[i] = Float.intBitsToFloat(v[offset]);
                y[i] = Float.intBitsToFloat(v[offset + 1]);
                z[i] = Float.intBitsToFloat(v[offset + 2]);
            }
            Vec3i normal = quad.getDirection().getNormal();
            if (!SplitCells.cellOf(x, y, z, normal.getX(), normal.getY(), normal.getZ()).equals(target)) {
                continue;
            }
            BakedQuad moved = transformer.process(quad); // copies; the whole model's quads stay untouched
            quads.add(new BakedQuad(moved.getVertices(), moved.getTintIndex(), toBlock.rotateTransform(quad.getDirection()),
                    moved.getSprite(), moved.isShade(), moved.hasAmbientOcclusion()));
        }
        return new SplitCellBakedModel(whole, List.copyOf(quads));
    }

    /** Reads {@code model} and {@code cell}. */
    public static final class Loader implements IGeometryLoader<SplitCellGeometry> {
        public static final Loader INSTANCE = new Loader();

        private Loader() {
        }

        @Override
        public SplitCellGeometry read(JsonObject json, JsonDeserializationContext context) throws JsonParseException {
            if (!json.has("model") || !json.has("cell")) {
                throw new JsonParseException(LOADER_ID + " needs \"model\" and \"cell\": [right, up, back]");
            }
            JsonArray cell = json.getAsJsonArray("cell");
            if (cell.size() != 3) {
                throw new JsonParseException(LOADER_ID + ": \"cell\" must be [right, up, back]");
            }
            return new SplitCellGeometry(ResourceLocation.parse(json.get("model").getAsString()),
                    new Vec3i(cell.get(0).getAsInt(), cell.get(1).getAsInt(), cell.get(2).getAsInt()));
        }
    }
}
