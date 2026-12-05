package net.alexthecreator.create_aeronautics_immersive_engines.multiblock;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Hitboxes (outline + collision) of formed multiblock blocks, from optional per-block data files
 * (format: {@link FormedShapeData}). A block without a file, or a state without a matching shape, keeps its normal
 * full-cube shape; unformed blocks are never affected. Results are cached per block state (thread-safe: the server,
 * the client and chunk meshing threads may ask).
 *
 * <p>Vanilla caches a state's collision shape when block states are built, so the file is read lazily from the mod
 * jar at that moment; a malformed file is logged and that block falls back to full cubes instead of crashing.
 */
public final class FormedShapes {
    private static final Map<Block, Map<Integer, FormedShapeData.Shape>> FILES = new ConcurrentHashMap<>();
    private static final Map<BlockState, Optional<VoxelShape>> SHAPES = new ConcurrentHashMap<>();

    private FormedShapes() {
    }

    /** @return the formed shape, or null to use the block's default shape */
    @Nullable
    public static VoxelShape shapeOrNull(BlockState state) {
        if (!MultiblockFormation.isFormed(state)) {
            return null;
        }
        return SHAPES.computeIfAbsent(state, FormedShapes::build).orElse(null);
    }

    private static Optional<VoxelShape> build(BlockState state) {
        Map<Integer, FormedShapeData.Shape> file = FILES.computeIfAbsent(state.getBlock(), FormedShapes::load);
        FormedShapeData.Shape shape = null;
        if (state.hasProperty(MultiblockFormation.PIECE)) {
            shape = file.get(state.getValue(MultiblockFormation.PIECE));
        }
        if (shape == null) {
            shape = file.get(FormedShapeData.DEFAULT);
        }
        List<FormedShapeData.Box> boxes = switch (shape) {
            case null -> null;
            case FormedShapeData.Fixed fixed -> fixed.boxes();
            case FormedShapeData.Split split -> splitCell(split, state);
        };
        if (boxes == null || boxes.isEmpty()) {
            return Optional.empty(); // no data, or an empty cell: keep the full cube so the block stays targetable
        }
        Direction facing = state.getValue(MultiblockFormation.FORMED).facing();
        int quarterTurns = Math.floorMod((int) facing.toYRot() + 180, 360) / 90; // same rotation as the formed models
        VoxelShape result = Shapes.empty();
        for (FormedShapeData.Box box : boxes) {
            FormedShapeData.Box r = box.rotatedY(quarterTurns);
            result = Shapes.or(result, Shapes.box(r.x1() / 16, r.y1() / 16, r.z1() / 16, r.x2() / 16, r.y2() / 16, r.z2() / 16));
        }
        return Optional.of(result.optimize());
    }

    /** This block's cell of the split model: the controller is cell (0,0,0); members are found by type and slot. */
    @Nullable
    private static List<FormedShapeData.Box> splitCell(FormedShapeData.Split split, BlockState state) {
        MultiblockDefinition definition = IEMultiblocks.all().stream()
                .filter(def -> def.id().toString().equals(split.multiblock())).findFirst().orElse(null);
        if (definition == null) {
            CreateAeronauticsImmersiveEngines.LOGGER.error("Formed shape of {}: unknown multiblock {}", state.getBlock(), split.multiblock());
            return null;
        }
        Vec3i layout;
        if (state.is(definition.controller().get())) {
            layout = Vec3i.ZERO;
        } else {
            int slot = state.hasProperty(MultiblockFormation.SLOT) ? state.getValue(MultiblockFormation.SLOT) : 0;
            MultiblockMember member = definition.memberForSlot(state.getBlock(), slot);
            if (member == null) {
                return null;
            }
            layout = member.offset();
        }
        Vec3i cell = SplitCells.modelCell(layout);
        return split.cell(cell.getX(), cell.getY(), cell.getZ());
    }

    private static Map<Integer, FormedShapeData.Shape> load(Block block) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        if (!CreateAeronauticsImmersiveEngines.MOD_ID.equals(id.getNamespace())) {
            return Map.of();
        }
        try {
            return FormedShapeData.load(FormedShapeData.classpath(), id.getNamespace(), id.getPath());
        } catch (IllegalArgumentException e) {
            CreateAeronauticsImmersiveEngines.LOGGER.error("{} — {} keeps full-cube hitboxes when formed", e.getMessage(), id);
            return Map.of();
        }
    }
}
