package net.alexthecreator.immersive_engines.datagen;

import net.minecraft.world.level.block.state.BlockState;
import net.alexthecreator.immersive_engines.block.entity.RadiatorControllerBlockEntity;
import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.IEBlocks;
import net.alexthecreator.immersive_engines.block.custom.EnginePortBlock;
import net.alexthecreator.immersive_engines.block.custom.EnginePortKind;
import net.alexthecreator.immersive_engines.block.custom.EnginePortMode;
import net.alexthecreator.immersive_engines.block.custom.HighSpeedClutchBlock;
import net.alexthecreator.immersive_engines.multiblock.FormedState;
import net.alexthecreator.immersive_engines.multiblock.IEMultiblocks;
import net.alexthecreator.immersive_engines.multiblock.MultiblockDefinition;
import net.alexthecreator.immersive_engines.multiblock.MultiblockMember;
import net.alexthecreator.immersive_engines.multiblock.MultiblockFormation;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.neoforged.neoforge.client.model.generators.*;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.registries.DeferredBlock;

import java.util.List;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * Blockstates, block models and block-item models.
 * Textures: generated pixel art (Prerelease12.7, scratch Art.java), meant to be replaced by hand-made ones freely.
 */
public class IEBlockStateProvider extends BlockStateProvider {
    private static final ResourceLocation ANDESITE_CASING = ResourceLocation.fromNamespaceAndPath("create", "block/andesite_casing");

    public IEBlockStateProvider(PackOutput output, ExistingFileHelper exFileHelper) {
        super(output, ImmersiveEngines.MOD_ID, exFileHelper);
    }

    @Override
    protected void registerStatesAndModels() {
        ResourceLocation casingTex = tex("engine_casing");

        // Engine controller and structural parts. Unformed: their own block model. Formed: their cell of the whole
        // engine model (split model, see splitPart). Engine Ports keep per-mode pieces (their look depends on the mode).
        ModelFile sidePort = formedI4Models();
        splitPart(IEBlocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE_CONTROLLER,
                models().orientable(name(IEBlocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE_CONTROLLER), casingTex,
                        tex("simple_4_stroke_i4_gasoline_engine_controller_front"), casingTex), true);
        // Diesel I4 (Prerelease11; its own formed model since 12.7).
        splitPart(IEBlocks.SIMPLE_4_STROKE_I4_DIESEL_ENGINE_CONTROLLER,
                models().orientable(name(IEBlocks.SIMPLE_4_STROKE_I4_DIESEL_ENGINE_CONTROLLER), casingTex,
                        tex("simple_4_stroke_i4_diesel_engine_controller_front"), casingTex), true);
        // Prerelease12.5: Gigantic Marine Diesel, Electric Engine and Turbofan, each formed as its cell of its split model.
        splitPart(IEBlocks.GIGANTIC_MARINE_DIESEL_CONTROLLER, models().orientable(name(IEBlocks.GIGANTIC_MARINE_DIESEL_CONTROLLER),
                casingTex, tex("gigantic_marine_diesel_controller_front"), casingTex), true);
        splitPart(IEBlocks.ELECTRIC_ENGINE_CONTROLLER, models().orientable(name(IEBlocks.ELECTRIC_ENGINE_CONTROLLER),
                casingTex, tex("electric_engine_controller_front"), casingTex), true);
        splitPart(IEBlocks.TURBOFAN_CONTROLLER, models().orientable(name(IEBlocks.TURBOFAN_CONTROLLER),
                casingTex, tex("turbofan_controller_front"), casingTex), true);
        // Members are plain blocks; formed, they become Multiblock Parts (Prerelease10.3) drawing their cell.
        blockWithItem(IEBlocks.ENGINE_CASING);
        enginePort(sidePort);
        blockWithItem(IEBlocks.ENGINE_CYLINDER);
        blockWithItem(IEBlocks.ENGINE_CYLINDER_HEAD);
        ModelFile hatch = models().orientable(name(IEBlocks.ENGINE_MAINTENANCE_HATCH), casingTex, tex("engine_maintenance_hatch_front"), casingTex);
        horizontalBlock(IEBlocks.ENGINE_MAINTENANCE_HATCH.get(), hatch);
        simpleBlockItem(IEBlocks.ENGINE_MAINTENANCE_HATCH.get(), hatch);
        blockWithItem(IEBlocks.ENGINE_FUEL_TANK);
        multiblockPart();
        // Radiator (Prerelease6): controller unformed = casing cube with its panel; formed = its cell of the radiator model.
        splitPart(IEBlocks.RADIATOR_CONTROLLER,
                models().orientable(name(IEBlocks.RADIATOR_CONTROLLER), tex("radiator_casing"), tex("radiator_controller_front"),
                        tex("radiator_casing")), true); // all but the front: Radiator Casing (Prerelease8)

        gearboxes();

        // High-speed drivetrain
        shaft(IEBlocks.HIGH_SPEED_SHAFT);
        blockWithItem(IEBlocks.HIGH_SPEED_GEARBOX);
        // Hand-written model (src/main/resources/.../models/block/creative_energy_source.json): creative casing + icon overlay.
        simpleBlockWithItem(IEBlocks.CREATIVE_ENERGY_SOURCE.get(),
                models().getExistingFile(modLoc("block/" + name(IEBlocks.CREATIVE_ENERGY_SOURCE))));
        blockWithItem(IEBlocks.CREATIVE_DYNAMOMETER);
        clutch(IEBlocks.HIGH_SPEED_CLUTCH, "high_speed_clutch_side");
        clutch(IEBlocks.HIGH_SPEED_AUTOMATIC_CLUTCH, "high_speed_automatic_clutch_side");
        // Converter: front (FACING) = Create shaft side, back = high-speed port (see HighSpeedConverterBlock).
        converter();
        if (IEBlocks.ALTERNATOR != null) { // registered only with Create: Power Grid (datagen runs with it)
            alternator();
        }

        // Propeller
        facingWithItem(IEBlocks.HIGH_SPEED_LARGE_PROPELLER, tex("high_speed_large_propeller_side"),
                tex("high_speed_large_propeller_side"), tex("high_speed_large_propeller_front"));
        facingWithItem(IEBlocks.LARGE_PROPELLER_MOUNT, tex("large_propeller_mount_side"),
                tex("large_propeller_mount_side"), tex("large_propeller_mount_front"));
        // Gigantic propeller (own textures since Prerelease12.7): controller = hub face, high-speed port on its back, casing =
        // plain cube (formed or not). The rotor is drawn by the client from models/block/rotor/*.json.
        facingWithItem(IEBlocks.GIGANTIC_PROPELLER_CONTROLLER, tex("gigantic_propeller_controller_side"),
                tex("high_speed_converter_back"), tex("gigantic_propeller_controller_front"));
        simpleBlockWithItem(IEBlocks.GIGANTIC_PROPELLER_CASING.get(), cubeAll(IEBlocks.GIGANTIC_PROPELLER_CASING.get()));

        simpleBlock(IEBlocks.COOLANT.get(), models().getBuilder("coolant").texture("particle", mcLoc("block/water_still")));
        simpleBlock(IEBlocks.HOT_COOLANT.get(), models().getBuilder("hot_coolant").texture("particle", mcLoc("block/water_still")));
    }

    /**
     * Per-type models still used by the formed I4 (everything else is the split engine model, see {@link #splitPart}):
     * the crank pulley (a moving part) and the Engine Port's side piece (its texture depends on the port mode).
     * Authored for a controller facing NORTH. Simple geometry.
     *
     * @return the side-port piece
     */
    private ModelFile formedI4Models() {
        ResourceLocation casing = tex("engine_casing");
        ResourceLocation steel = tex("high_speed_shaft");

        // Moving parts (drawn and animated by the client EngineAnimationRenderer, not by blockstates).
        // Crank pulley: disc in front of the cover, centred on (8, 4) — must match its pivot in client/render/animation/IEEngineAnimations.
        BlockModelBuilder pulley = formedPiece("i4/moving/crank_pulley", tex("high_speed_clutch_end"));
        box(pulley, 5, 1, 2, 11, 7, 4, "#casing");

        // Side port: a slightly narrower skirt with a shaft stub straight through it at the height of a normal
        // High-Speed Shaft (6x6, y/z 5..11), exactly one block (16 px) long, so a shaft placed next to the port lines
        // up. The skirt is inset 1 px on both sides so no stub face is coplanar with a skirt face (no z-fighting).
        // Symmetric, because one model serves both the left and the right side.
        BlockModelBuilder port = formedPiece("i4/side_port", casing).texture("port", steel);
        box(port, 1, 0, 0, 15, 9, 16, "#casing");
        port.element().from(0, 5, 5).to(16, 11, 11).allFaces((dir, face) -> {
            face.texture("#port");
            if (dir.getAxis() == Direction.Axis.X) {
                face.uvs(5, 5, 11, 11);
            } else {
                face.uvs(0, 5, 16, 11);
            }
        });

        return port;
    }

    /**
     * High-Speed Converter: body 12 px deep (model authored with FACING = up), so the rotating Create half shaft drawn
     * by the renderer/visual is visible in the open 4 px on the Create side. directionalBlock rotates up to FACING.
     */
    /**
     * Alternator (Power Grid only, own textures since Prerelease12.7): terminal face on the front (north), shaft side =
     * converter back (high-speed port).
     */
    private void alternator() {
        String name = name(IEBlocks.ALTERNATOR);
        BlockModelBuilder model = models().getBuilder(name)
                .parent(models().getExistingFile(mcLoc("block/cube")))
                .texture("particle", tex("alternator_side"))
                .texture("north", tex("alternator_front"))
                .texture("south", tex("high_speed_converter_back"))
                .texture("east", tex("alternator_side"))
                .texture("west", tex("alternator_side"))
                .texture("up", tex("alternator_side"))
                .texture("down", tex("alternator_side"));
        horizontalBlock(IEBlocks.ALTERNATOR.get(), model);
        simpleBlockItem(IEBlocks.ALTERNATOR.get(), model);
    }

    private void converter() {
        String name = name(IEBlocks.HIGH_SPEED_CONVERTER);
        // Block: body only. The Create-side half shaft is Create's rotating SHAFT_HALF partial (Flywheel visual /
        // renderer), drawn for placed blocks only.
        BlockModelBuilder model = converterBody(models().getBuilder(name));
        directionalBlock(IEBlocks.HIGH_SPEED_CONVERTER.get(), model);
        // Item: the same body plus a static copy of Create's half shaft (create:block/shaft_half geometry: centre to
        // the face, 4×4 px), on the Create side = the model's UP face, so the item looks like the placed block.
        BlockModelBuilder item = converterBody(models().getBuilder(name + "_item"))
                .texture("axis", ResourceLocation.fromNamespaceAndPath("create", "block/axis"))
                .texture("axis_top", ResourceLocation.fromNamespaceAndPath("create", "block/axis_top"));
        item.element().from(6, 8, 6).to(10, 16, 10)
                .face(Direction.NORTH).texture("#axis").uvs(6, 0, 10, 8).end()
                .face(Direction.SOUTH).texture("#axis").uvs(6, 0, 10, 8).end()
                .face(Direction.EAST).texture("#axis").uvs(6, 0, 10, 8).end()
                .face(Direction.WEST).texture("#axis").uvs(6, 0, 10, 8).end()
                .face(Direction.UP).texture("#axis_top").uvs(6, 6, 10, 10).end()
                .face(Direction.DOWN).texture("#axis_top").uvs(6, 6, 10, 10).end();
        simpleBlockItem(IEBlocks.HIGH_SPEED_CONVERTER.get(), item);
    }

    /** The converter's 12 px body, Create side (front) up, IE side (back) down. */
    private BlockModelBuilder converterBody(BlockModelBuilder model) {
        model.parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", tex("high_speed_converter_side"))
                .texture("side", tex("high_speed_converter_side"))
                .texture("back", tex("high_speed_converter_back"))
                .texture("front", tex("high_speed_converter_front"));
        box(model, 0, 0, 0, 16, 12, 16, "#side")
                .face(Direction.UP).texture("#front").end()
                .face(Direction.DOWN).texture("#back").cullface(Direction.DOWN).end();
        return model;
    }

    /** Gearbox controllers: Andesite Casing with their own front. */
    private void gearboxes() {
        ResourceLocation casing = ANDESITE_CASING;
        for (DeferredBlock<? extends Block> controller : List.of(IEBlocks.MECHANICAL_GEARBOX_CONTROLLER, IEBlocks.ADVANCED_GEARBOX_CONTROLLER)) {
            ModelFile model = models().orientable(name(controller), casing, tex(name(controller) + "_front"), casing);
            formedPart(controller, model, true, model);
        }
    }

    /**
     * Engine Port.
     * <ul>
     *   <li>Unformed: plain cube.</li>
     *   <li>Formed into an engine: the side-skirt piece (rotated to the engine) whose shaft stub texture shows the mode
     *       group, {@code engine_port_<group>} (generated textures, replace freely).</li>
     *   <li>Formed into a gearbox: {@link #gearboxPortModel} (Andesite Casing look with a shaft stub). The mode does not
     *       matter there.</li>
     * </ul>
     * The redstone output level never changes the look.
     */
    private void enginePort(ModelFile enginePiece) {
        ModelFile plain = cubeAll(IEBlocks.ENGINE_PORT.get());
        Map<EnginePortMode.Group, ModelFile> engineByGroup = new EnumMap<>(EnginePortMode.Group.class);
        for (EnginePortMode.Group group : EnginePortMode.Group.values()) {
            String id = group.name().toLowerCase(java.util.Locale.ROOT);
            engineByGroup.put(group, models().getBuilder("block/formed/i4/side_port_" + id).parent(enginePiece)
                    .texture("port", tex("engine_port_" + id)));
        }
        // Fuel mode: a Create fluid pipe instead of the shaft stub (hand-written model, pipe authored along Z, so +90°).
        ModelFile fuelPipe = models().getExistingFile(modLoc("block/formed/i4/side_port_fuel_pipe"));
        ModelFile gearboxInput = gearboxPortModel("port_input", Direction.EAST);
        ModelFile gearboxOutput = gearboxPortModel("port_output", Direction.WEST);
        // Radiator ports (user models): authored with the pipe pointing south (+Z, the back face) for a controller facing
        // north, so no extra rotation (Prerelease8). Which port is which comes from the mode the radiator sets
        // (RadiatorControllerBlockEntity.syncPortLooks): cold side = bottom = "out", anything else = top = "in".
        ModelFile radiatorPortIn = models().getExistingFile(modLoc("block/formed/radiator/radiator_port_in"));
        ModelFile radiatorPortOut = models().getExistingFile(modLoc("block/formed/radiator/radiator_port_out"));
        // Prerelease12.6: fuel and coolant ports in solid walls carry a Create pipe (like the I4 skirt's fuel pipe), along Z.
        ModelFile fullPipe = models().getExistingFile(modLoc("block/formed/port_full_pipe"));
        // Prerelease12.5: ports in solid walls (marine diesel, electric engine, turbofan): a whole Engine Casing block with the
        // stub (mode group texture) through it, 1 px proud of both faces; along X (ENGINE_FULL), turned for ENGINE_FULL_CROSS.
        Map<EnginePortMode.Group, ModelFile> fullByGroup = new EnumMap<>(EnginePortMode.Group.class);
        for (EnginePortMode.Group group : EnginePortMode.Group.values()) {
            String id = group.name().toLowerCase(java.util.Locale.ROOT);
            BlockModelBuilder full = models().getBuilder("block/formed/port_full/" + id).parent(models().getExistingFile(mcLoc("block/block")))
                    .texture("casing", tex("formed/plate")).texture("port", tex("engine_port_" + id)).texture("particle", tex("formed/plate"));
            full.element().from(0, 0, 0).to(16, 16, 16).allFaces((dir, face) -> face.texture("#casing"));
            full.element().from(-1, 5, 5).to(17, 11, 11).allFaces((dir, face) -> {
                face.texture("#port");
                if (dir.getAxis() == Direction.Axis.X) {
                    face.uvs(5, 5, 11, 11);
                } else {
                    face.uvs(0, 5, 16, 11);
                }
            });
            fullByGroup.put(group, full);
        }
        // Prerelease10.4: what the port is formed into (engine, gearbox input/output, radiator) is in its block entity,
        // not its blockstate: one model per mode lists the look of every kind (loader immersive_engines:engine_port).
        Map<EnginePortMode, ModelFile> formedByMode = new EnumMap<>(EnginePortMode.class);
        for (EnginePortMode mode : EnginePortMode.values()) {
            EnginePortMode.Group group = mode.group();
            // Fluid modes (fuel, external cooling) show a Create pipe instead of the shaft stub (authored along Z: +90°).
            boolean pipe = group == EnginePortMode.Group.FUEL || group == EnginePortMode.Group.COOLANT || group == EnginePortMode.Group.AIR;
            formedByMode.put(mode, models().getBuilder("block/formed/port/" + mode.getSerializedName())
                    .customLoader(EnginePortLoaderBuilder::new)
                    .kind(EnginePortKind.ENGINE, pipe ? fuelPipe : engineByGroup.get(group), pipe ? 90 : 0)
                    .kind(EnginePortKind.ENGINE_CROSS, pipe ? fuelPipe : engineByGroup.get(group), pipe ? 180 : 90)
                    .kind(EnginePortKind.ENGINE_FULL, pipe ? fullPipe : fullByGroup.get(group), pipe ? 90 : 0)
                    .kind(EnginePortKind.ENGINE_FULL_CROSS, pipe ? fullPipe : fullByGroup.get(group), pipe ? 180 : 90)
                    .kind(EnginePortKind.GEARBOX_INPUT, gearboxInput, 0)
                    .kind(EnginePortKind.GEARBOX_OUTPUT, gearboxOutput, 0)
                    .kind(EnginePortKind.RADIATOR, mode == RadiatorControllerBlockEntity.OUTPUT_PORT_MODE ? radiatorPortOut : radiatorPortIn, 0)
                    .end());
        }
        getVariantBuilder(IEBlocks.ENGINE_PORT.get()).forAllStatesExcept(state -> {
            FormedState formed = state.getValue(MultiblockFormation.FORMED);
            if (!formed.isFormed()) {
                return ConfiguredModel.builder().modelFile(plain).build();
            }
            return ConfiguredModel.builder().modelFile(formedByMode.get(state.getValue(EnginePortBlock.MODE)))
                    .rotationY(yRotation(formed.facing())).build();
        }, EnginePortBlock.POWER, EnginePortBlock.GEARBOX);
        simpleBlockItem(IEBlocks.ENGINE_PORT.get(), plain);
    }

    /**
     * Gearbox end-face port: a full Andesite Casing cube (connected textures join it with the surrounding casings,
     * also on its outer face) plus a short shaft stub, 1 px proud of the connection face, marking where a shaft
     * attaches. The stub is smaller than a High-Speed Shaft, so an attached shaft hides it. Authored for a controller
     * facing north (input = east, output = west).
     */
    private ModelFile gearboxPortModel(String name, Direction face) {
        BlockModelBuilder model = formedPiece("gearbox/" + name, ANDESITE_CASING)
                .texture("shaft", tex("high_speed_shaft"))
                .texture("end", tex("high_speed_clutch_end"));
        model.element().from(0, 0, 0).to(16, 16, 16).allFaces((dir, f) -> f.texture("#casing").cullface(dir).uvs(0, 0, 16, 16));
        boolean east = face == Direction.EAST;
        model.element().from(east ? 16 : -1, 5.5f, 5.5f).to(east ? 17 : 0, 10.5f, 10.5f).allFaces((dir, f) -> {
            if (dir.getAxis() == Direction.Axis.X) {
                f.texture("#end").uvs(5.5f, 5.5f, 10.5f, 10.5f);
            } else {
                f.texture("#shaft").uvs(0, 5.5f, 1, 10.5f);
            }
        });
        return model;
    }

    /** Hand-written whole-structure models (src/main/resources/.../models/block/formed/<dir>/*.json; OBJ). */
    private static final String RADIATOR_MODEL = "block/formed/radiator/radiator";

    /** A split whole-structure model: its definition, model and the folder its cell models go to. */
    private record SplitModel(MultiblockDefinition def, String model, String dir) {
    }

    // Prerelease12.7: each I4 has its own generated model (were one shared placeholder)
    private static final SplitModel I4_SPLIT = new SplitModel(IEMultiblocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE, "block/formed/i4/gasoline", "i4");
    private static final SplitModel DIESEL_I4_SPLIT = new SplitModel(IEMultiblocks.SIMPLE_4_STROKE_I4_DIESEL_ENGINE, "block/formed/i4/diesel", "i4_diesel");
    private static final SplitModel RADIATOR_SPLIT = new SplitModel(IEMultiblocks.RADIATOR, RADIATOR_MODEL, "radiator");
    private final Map<String, ModelFile> splitCells = new HashMap<>();

    /** The split model a formed controller shows (its cell 0,0,0). */
    // Prerelease12.5: generated blocky models (scratch generator Gen.java), see models/block/formed/<dir>/
    private static final SplitModel MARINE_SPLIT = new SplitModel(IEMultiblocks.GIGANTIC_MARINE_DIESEL, "block/formed/marine/marine", "marine");
    private static final SplitModel ELECTRIC_SPLIT = new SplitModel(IEMultiblocks.ELECTRIC_ENGINE, "block/formed/electric/electric", "electric");
    private static final SplitModel TURBOFAN_SPLIT = new SplitModel(IEMultiblocks.TURBOFAN, "block/formed/turbofan/turbofan", "turbofan");

    private static SplitModel splitFor(BlockState state) {
        if (state.is(IEBlocks.RADIATOR_CONTROLLER.get())) {
            return RADIATOR_SPLIT;
        }
        if (state.is(IEBlocks.GIGANTIC_MARINE_DIESEL_CONTROLLER.get())) {
            return MARINE_SPLIT;
        }
        if (state.is(IEBlocks.ELECTRIC_ENGINE_CONTROLLER.get())) {
            return ELECTRIC_SPLIT;
        }
        if (state.is(IEBlocks.TURBOFAN_CONTROLLER.get())) {
            return TURBOFAN_SPLIT;
        }
        if (state.is(IEBlocks.SIMPLE_4_STROKE_I4_DIESEL_ENGINE_CONTROLLER.get())) {
            return DIESEL_I4_SPLIT;
        }
        return I4_SPLIT;
    }

    /**
     * Blockstates for a member shown as its cell of a whole-structure model (I4 or Radiator, see {@link #splitFor}):
     * {@code formed=none} uses the normal model (rotated by its own FACING if {@code horizontal}); {@code formed=<dir>}
     * uses the cell of the layout position its {@code slot} names (the controller: cell 0,0,0), rotated to the facing.
     */
    private void splitPart(DeferredBlock<? extends Block> block, ModelFile unformed, boolean horizontal) {
        getVariantBuilder(block.get()).forAllStates(state -> {
            FormedState formed = state.getValue(MultiblockFormation.FORMED);
            if (formed.isFormed()) {
                SplitModel split = splitFor(state);

                Vec3i cell = Vec3i.ZERO; // only controllers use this since Prerelease10.3
                return ConfiguredModel.builder().modelFile(splitCell(split, cell)).rotationY(yRotation(formed.facing())).build();
            }
            ConfiguredModel.Builder<?> builder = ConfiguredModel.builder().modelFile(unformed);
            if (horizontal) {
                builder.rotationY(yRotation(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
            }
            return builder.build();
        });
        simpleBlockItem(block.get(), unformed);
    }

    private ModelFile splitCell(SplitModel split, Vec3i c) {
        String path = "block/formed/" + split.dir() + "/cell/" + cellName(c.getX()) + "_" + cellName(c.getY()) + "_" + cellName(c.getZ());
        return splitCells.computeIfAbsent(path, p -> models().getBuilder(p)
                .customLoader(SplitCellLoaderBuilder::new).model(modLoc(split.model())).cell(c).end());
    }

    private static String cellName(int v) {
        return v < 0 ? "m" + (-v) : Integer.toString(v);
    }

    /**
     * Blockstates for a multiblock member: {@code formed=none} uses the normal model (rotated by its own FACING if
     * {@code horizontal}); {@code formed=<dir>} uses the formed piece rotated to the structure facing.
     */
    private void formedPart(DeferredBlock<? extends Block> block, ModelFile unformed, boolean horizontal, ModelFile piece,
                            Property<?>... ignored) {
        getVariantBuilder(block.get()).forAllStatesExcept(state -> {
            FormedState formed = state.getValue(MultiblockFormation.FORMED);
            if (formed.isFormed()) {
                return ConfiguredModel.builder().modelFile(piece).rotationY(yRotation(formed.facing())).build();
            }
            ConfiguredModel.Builder<?> builder = ConfiguredModel.builder().modelFile(unformed);
            if (horizontal) {
                builder.rotationY(yRotation(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
            }
            return builder.build();
        }, ignored);
        simpleBlockItem(block.get(), unformed);
    }
    /**
     * Multiblock Part (Prerelease10.3): one hand-written model (src/main/resources/.../models/block/multiblock_part.json,
     * loader {@code immersive_engines:multiblock_part}) that draws whatever the part's block entity says, rotated to the
     * structure facing. No item.
     */
    private void multiblockPart() {
        ModelFile model = models().getExistingFile(modLoc("block/multiblock_part"));
        getVariantBuilder(IEBlocks.MULTIBLOCK_PART.get()).forAllStates(state -> {
            Direction facing = state.getValue(BlockStateProperties.FACING);
            ConfiguredModel.Builder<?> builder = ConfiguredModel.builder().modelFile(model);
            if (facing.getAxis().isHorizontal()) {
                builder.rotationY(yRotation(facing));
            } else {
                builder.rotationX(facing == Direction.UP ? 270 : 90);
            }
            return builder.build();
        });
    }

    /** Blockstate y-rotation for a model authored facing north (same convention as {@code horizontalBlock}). */
    private static int yRotation(Direction facing) {
        return ((int) facing.toYRot() + 180) % 360;
    }

    private BlockModelBuilder formedPiece(String name, ResourceLocation casing) {
        return models().getBuilder("block/formed/" + name)
                .parent(models().getExistingFile(mcLoc("block/block")))
                .texture("particle", casing)
                .texture("casing", casing);
    }

    /**
     * Adds a box element with every face textured {@code texture}; returns the element for further face tweaks.
     * UVs are written explicitly (vanilla's defaults, clamped to 0..16): boxes may overhang their block (-16..32),
     * and unclamped default UVs would then sample neighbouring sprites of the texture atlas (animated lava/water
     * showing up on the model).
     */
    private static ModelBuilder<BlockModelBuilder>.ElementBuilder box(BlockModelBuilder model, float x1, float y1, float z1,
                                                                      float x2, float y2, float z2, String texture) {
        return model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((dir, face) -> {
            float[] uv = switch (dir) {
                case DOWN -> new float[]{x1, 16 - z2, x2, 16 - z1};
                case UP -> new float[]{x1, z1, x2, z2};
                case NORTH -> new float[]{16 - x2, 16 - y2, 16 - x1, 16 - y1};
                case SOUTH -> new float[]{x1, 16 - y2, x2, 16 - y1};
                case WEST -> new float[]{z1, 16 - y2, z2, 16 - y1};
                case EAST -> new float[]{16 - z2, 16 - y2, 16 - z1, 16 - y1};
            };
            face.texture(texture).uvs(clampUv(uv[0]), clampUv(uv[1]), clampUv(uv[2]), clampUv(uv[3]));
        });
    }

    private static float clampUv(float value) {
        return Math.max(0, Math.min(16, value));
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

    /**
     * Clutch: a column like {@link #axisWithItem}, but disengaged it uses "<side>_disengaged" (a red line splits the
     * coloured band), so open clutches can be told apart at a glance. The item shows the engaged model.
     */
    private void clutch(DeferredBlock<? extends RotatedPillarBlock> block, String side) {
        ResourceLocation end = tex("high_speed_clutch_end");
        ModelFile vertical = models().cubeColumn(name(block), tex(side), end);
        ModelFile horizontal = models().cubeColumnHorizontal(name(block) + "_horizontal", tex(side), end);
        ModelFile verticalOpen = models().cubeColumn(name(block) + "_disengaged", tex(side + "_disengaged"), end);
        ModelFile horizontalOpen = models().cubeColumnHorizontal(name(block) + "_disengaged_horizontal", tex(side + "_disengaged"), end);
        getVariantBuilder(block.get()).forAllStatesExcept(state -> {
            boolean engaged = state.getValue(HighSpeedClutchBlock.ENGAGED);
            ModelFile column = engaged ? vertical : verticalOpen;
            ModelFile lying = engaged ? horizontal : horizontalOpen;
            return switch (state.getValue(RotatedPillarBlock.AXIS)) { // same rotations as vanilla axisBlock
                case Y -> ConfiguredModel.builder().modelFile(column).build();
                case Z -> ConfiguredModel.builder().modelFile(lying).rotationX(90).build();
                case X -> ConfiguredModel.builder().modelFile(lying).rotationX(90).rotationY(90).build();
            };
        }, HighSpeedClutchBlock.MODE);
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
