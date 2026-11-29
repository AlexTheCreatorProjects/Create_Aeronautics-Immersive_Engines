package net.alexthecreator.create_aeronautics_immersive_engines.datagen;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.block.ModBlocks;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.MultiblockFormation;
import net.minecraft.core.Direction;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ModelBuilder;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.registries.DeferredBlock;

/**
 * Blockstates, block models and block-item models.
 * All textures referenced here are TEMPORARY placeholders (see PROGRESS.md).
 */
public class ModBlockStateProvider extends BlockStateProvider {
    public ModBlockStateProvider(PackOutput output, ExistingFileHelper exFileHelper) {
        super(output, CreateAeronauticsImmersiveEngines.MOD_ID, exFileHelper);
    }

    @Override
    protected void registerStatesAndModels() {
        ResourceLocation crankcase = tex("engine_crankcase");

        // Engine controller and structural parts
        engineController(ModBlocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE_CONTROLLER, crankcase);
        blockWithItem(ModBlocks.ENGINE_CRANKCASE);
        blockWithItem(ModBlocks.ENGINE_CYLINDER);
        blockWithItem(ModBlocks.ENGINE_CYLINDER_HEAD);
        horizontalWithItem(ModBlocks.ENGINE_MAINTENANCE_HATCH, crankcase, tex("engine_maintenance_hatch_front"), crankcase);
        blockWithItem(ModBlocks.ENGINE_FUEL_TANK);
        formedI4Models();

        // High-speed drivetrain
        shaft(ModBlocks.HIGH_SPEED_SHAFT);
        blockWithItem(ModBlocks.HIGH_SPEED_GEARBOX);
        axisWithItem(ModBlocks.HIGH_SPEED_CLUTCH, tex("high_speed_clutch_side"), tex("high_speed_clutch_end"));
        axisWithItem(ModBlocks.HIGH_SPEED_AUTOMATIC_CLUTCH, tex("high_speed_automatic_clutch_side"), tex("high_speed_clutch_end"));
        // Converter: front (facing) = IE-RPM side, back = Create side.
        facingWithItem(ModBlocks.HIGH_SPEED_CONVERTER, tex("high_speed_converter_side"),
                tex("high_speed_converter_back"), tex("high_speed_converter_front"));

        // Propeller
        facingWithItem(ModBlocks.HIGH_SPEED_LARGE_PROPELLER, tex("high_speed_large_propeller_side"),
                tex("high_speed_large_propeller_side"), tex("high_speed_large_propeller_front"));
        facingWithItem(ModBlocks.LARGE_PROPELLER_MOUNT, tex("large_propeller_mount_side"),
                tex("large_propeller_mount_side"), tex("large_propeller_mount_front"));
    }

    /**
     * Pieces of the formed (transformed) I4 engine, drawn by the client FormedMultiblockRenderer. Authored for a
     * controller facing NORTH: north = engine front, the engine extends to +Z. TEMPORARY placeholder geometry built
     * from the placeholder textures; replace these models (same names) with real art later.
     */
    private void formedI4Models() {
        ResourceLocation casing = tex("engine_crankcase");
        ResourceLocation cylinder = tex("engine_cylinder");
        ResourceLocation head = tex("engine_cylinder_head");
        ResourceLocation steel = tex("high_speed_shaft");

        // Controller slot: timing cover with the controller panel on the front.
        BlockModelBuilder front = formedPiece("i4/front_cover", casing)
                .texture("panel", tex("simple_4_stroke_i4_gasoline_engine_controller_front_formed"));
        box(front, 1, 0, 4, 15, 16, 16, "#casing");
        box(front, 3, 2, 3, 13, 12, 4, "#casing").face(Direction.NORTH).texture("#panel").end();

        // Fuel tank slot (on top of the controller).
        BlockModelBuilder tank = formedPiece("i4/fuel_tank", tex("engine_fuel_tank"));
        box(tank, 3, 0, 3, 13, 9, 15, "#casing");
        tank.texture("cap", head);
        box(tank, 6, 9, 6, 10, 11, 10, "#cap");

        // Crankcase: continuous lower block, tiles seamlessly along the engine.
        box(formedPiece("i4/crankcase", casing), 1, 0, 0, 15, 14, 16, "#casing");

        // Cylinder: separate barrels with a 2px gap between neighbours; reaches down into the crankcase.
        box(formedPiece("i4/cylinder", cylinder), 3, -2, 1, 13, 16, 15, "#casing");

        // Cylinder head: continuous valve cover plus one spark plug per cylinder.
        BlockModelBuilder headPiece = formedPiece("i4/cylinder_head", head).texture("plug", steel);
        box(headPiece, 2, 0, 0, 14, 5, 16, "#casing");
        box(headPiece, 7, 5, 7, 9, 8, 9, "#plug");

        // Rear (hatch slot): bell housing bolted to the crankcase, maintenance hatch on its rear face.
        BlockModelBuilder rear = formedPiece("i4/rear_cover", casing)
                .texture("hatch", tex("engine_maintenance_hatch_front"));
        box(rear, 0, 0, 0, 16, 15, 6, "#casing").face(Direction.SOUTH).texture("#hatch").end();
    }

    private BlockModelBuilder formedPiece(String name, ResourceLocation casing) {
        return models().getBuilder("block/formed/" + name)
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", casing)
                .texture("casing", casing);
    }

    /** Adds a box element with every face textured {@code texture}; returns the element for further face tweaks. */
    private static ModelBuilder<BlockModelBuilder>.ElementBuilder box(BlockModelBuilder model, float x1, float y1, float z1,
                                                                      float x2, float y2, float z2, String texture) {
        return model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((dir, face) -> face.texture(texture));
    }

    private ResourceLocation tex(String name) {
        return modLoc("block/" + name);
    }

    private static String name(DeferredBlock<?> block) {
        return block.getId().getPath();
    }

    private void blockWithItem(DeferredBlock<?> deferredBlock) {
        simpleBlockWithItem(deferredBlock.get(), cubeAll(deferredBlock.get()));
    }

    /** Horizontal-facing block; the model's front faces north and is rotated by FACING. */
    private void horizontalWithItem(DeferredBlock<? extends Block> block, ResourceLocation side, ResourceLocation front, ResourceLocation top) {
        ModelFile model = models().orientable(name(block), side, front, top);
        horizontalBlock(block.get(), model);
        simpleBlockItem(block.get(), model);
    }

    /** Engine controller: the front texture shows whether the multiblock is formed. Parts look the same either way. */
    private void engineController(DeferredBlock<? extends Block> block, ResourceLocation casing) {
        String front = name(block) + "_front";
        ModelFile unformed = models().orientable(name(block), casing, tex(front), casing);
        ModelFile formed = models().orientable(name(block) + "_formed", casing, tex(front + "_formed"), casing);
        horizontalBlock(block.get(), state -> state.getValue(MultiblockFormation.FORMED) ? formed : unformed);
        simpleBlockItem(block.get(), unformed);
    }

    /** Six-way facing block; the model's front is on top (up) and is rotated by FACING. */
    private void facingWithItem(DeferredBlock<? extends Block> block, ResourceLocation side, ResourceLocation back, ResourceLocation front) {
        ModelFile model = models().cubeBottomTop(name(block), side, back, front);
        directionalBlock(block.get(), model);
        simpleBlockItem(block.get(), model);
    }

    /** Axis-aligned full block (log-like). */
    private void axisWithItem(DeferredBlock<? extends RotatedPillarBlock> block, ResourceLocation side, ResourceLocation end) {
        ModelFile vertical = models().cubeColumn(name(block), side, end);
        ModelFile horizontal = models().cubeColumnHorizontal(name(block) + "_horizontal", side, end);
        axisBlock(block.get(), vertical, horizontal);
        simpleBlockItem(block.get(), vertical);
    }

    /** Thin 6x6 straight shaft along the Y axis; axisBlock rotates it for X/Z. No animation by design. */
    private void shaft(DeferredBlock<? extends RotatedPillarBlock> block) {
        ResourceLocation texture = tex(name(block));
        ModelFile model = models().getBuilder(name(block))
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", texture)
                .texture("shaft", texture)
                .element()
                .from(5, 0, 5).to(11, 16, 11)
                .allFaces((dir, face) -> {
                    face.texture("#shaft");
                    if (dir.getAxis() == Direction.Axis.Y) {
                        face.uvs(5, 5, 11, 11).cullface(dir);
                    } else {
                        face.uvs(5, 0, 11, 16);
                    }
                })
                .end();
        axisBlock(block.get(), model, model);
        simpleBlockItem(block.get(), model);
    }
}
