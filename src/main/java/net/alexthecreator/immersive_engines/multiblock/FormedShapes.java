package net.alexthecreator.immersive_engines.multiblock;

import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.minecraft.core.Direction;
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
    private static final Map<Block, Map<Integer, List<FormedShapeData.Box>>> FILES = new ConcurrentHashMap<>();
    private static final Map<Key, Optional<VoxelShape>> SHAPES = new ConcurrentHashMap<>();

    private record Key(BlockState state, int piece) {
    }

    private FormedShapes() {
    }

    /** @return the formed shape, or null to use the block's default shape */
    @Nullable
    public static VoxelShape shapeOrNull(BlockState state) {
        return shapeOrNull(state, FormedShapeData.DEFAULT);
    }

    /** Same, for one piece of the block's file (Engine Ports: their {@code EnginePortKind}), falling back to the default. */
    @Nullable
    public static VoxelShape shapeOrNull(BlockState state, int piece) {
        if (!MultiblockFormation.isFormed(state)) {
            return null;
        }
        return SHAPES.computeIfAbsent(new Key(state, piece), FormedShapes::build).orElse(null);
    }

    private static Optional<VoxelShape> build(Key key) {
        BlockState state = key.state();
        Map<Integer, List<FormedShapeData.Box>> file = FILES.computeIfAbsent(state.getBlock(), FormedShapes::load);
        List<FormedShapeData.Box> boxes = file.get(key.piece());
        if (boxes == null) {
            boxes = file.get(FormedShapeData.DEFAULT);
        }
        if (boxes == null) {
            return Optional.empty();
        }
        Direction facing = state.getValue(MultiblockFormation.FORMED).facing();
        int quarterTurns = Math.floorMod((int) facing.toYRot() + 180, 360) / 90; // same rotation as the formed models
        VoxelShape shape = Shapes.empty();
        for (FormedShapeData.Box box : boxes) {
            FormedShapeData.Box r = box.rotatedY(quarterTurns);
            shape = Shapes.or(shape, Shapes.box(r.x1() / 16, r.y1() / 16, r.z1() / 16, r.x2() / 16, r.y2() / 16, r.z2() / 16));
        }
        return Optional.of(shape.optimize());
    }

    private static Map<Integer, List<FormedShapeData.Box>> load(Block block) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        if (!ImmersiveEngines.MOD_ID.equals(id.getNamespace())) {
            return Map.of();
        }
        try {
            return FormedShapeData.load(FormedShapeData.classpath(), id.getNamespace(), id.getPath());
        } catch (IllegalArgumentException e) {
            ImmersiveEngines.LOGGER.error("{} — {} keeps full-cube hitboxes when formed", e.getMessage(), id);
            return Map.of();
        }
    }
}
