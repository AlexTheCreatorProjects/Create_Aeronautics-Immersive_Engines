package net.alexthecreator.immersive_engines.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * A multiblock's structure file (Prerelease10.2, Immersive Engineering style): a vanilla structure template
 * ({@code .nbt}, as saved by a Structure Block) at {@code data/<namespace>/structure/multiblock/<name>.nbt}, read from
 * the mod jar (classpath) so the server and every client agree. It also works with {@code /place template
 * <namespace>:multiblock/<name>} for testing.
 *
 * <ul>
 *   <li>It must contain the controller block exactly once, facing any horizontal direction; that facing defines the
 *       structure's front. Every other non-air block is a member and must be matched <b>exactly</b> (block and
 *       blockstate, e.g. a hatch's facing; see {@link MultiblockMember#matches} for the few runtime properties that
 *       are ignored).</li>
 *   <li>Air and structure voids are "don't care" positions.</li>
 *   <li>Block entity data and entities in the file are ignored.</li>
 * </ul>
 * Members are returned in the file's block order, with offsets in controller-local {@code (right, up, back)}
 * coordinates and states rotated as if the controller faced NORTH (the "template frame").
 */
public final class MultiblockTemplate {
    private MultiblockTemplate() {
    }

    /** One template block: controller-local offset and its blockstate for a controller facing NORTH. */
    public record Entry(Vec3i offset, BlockState state) {
    }

    /** Classpath location of a template, e.g. {@code /data/immersive_engines/structure/multiblock/radiator.nbt}. */
    public static String path(ResourceLocation template) {
        return "/data/" + template.getNamespace() + "/structure/" + template.getPath() + ".nbt";
    }

    /** Reads and normalises a template; throws {@link IllegalStateException} with the reason if it is unusable. */
    public static List<Entry> load(ResourceLocation template, Block controller) {
        String path = path(template);
        CompoundTag root;
        try (InputStream in = MultiblockTemplate.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("Multiblock structure file not found: " + path);
            }
            root = NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap());
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read multiblock structure file " + path, e);
        }
        return parse(template, root, controller);
    }

    static List<Entry> parse(ResourceLocation template, CompoundTag root, Block controller) {
        ListTag paletteTag = root.getList("palette", Tag.TAG_COMPOUND);
        List<BlockState> palette = new ArrayList<>(paletteTag.size());
        for (int i = 0; i < paletteTag.size(); i++) {
            CompoundTag entry = paletteTag.getCompound(i);
            BlockState state = NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), entry);
            if (state.isAir() && !entry.getString("Name").endsWith("air")) {
                throw new IllegalStateException(template + ": unknown block " + entry.getString("Name"));
            }
            palette.add(state);
        }

        List<BlockPos> positions = new ArrayList<>();
        List<BlockState> states = new ArrayList<>();
        BlockPos controllerPos = null;
        BlockState controllerState = null;
        ListTag blocks = root.getList("blocks", Tag.TAG_COMPOUND);
        for (int i = 0; i < blocks.size(); i++) {
            CompoundTag block = blocks.getCompound(i);
            BlockState state = palette.get(block.getInt("state"));
            if (state.isAir() || state.is(Blocks.STRUCTURE_VOID)) {
                continue;
            }
            ListTag p = block.getList("pos", Tag.TAG_INT);
            BlockPos pos = new BlockPos(p.getInt(0), p.getInt(1), p.getInt(2));
            if (state.is(controller)) {
                if (controllerPos != null) {
                    throw new IllegalStateException(template + ": more than one controller");
                }
                controllerPos = pos;
                controllerState = state;
            } else {
                positions.add(pos);
                states.add(state);
            }
        }
        if (controllerPos == null) {
            throw new IllegalStateException(template + ": no " + BuiltInRegistries.BLOCK.getKey(controller) + " in the structure");
        }
        Direction facing = MultiblockFormation.controllerFacing(controllerState);
        if (facing == null || !facing.getAxis().isHorizontal()) {
            throw new IllegalStateException(template + ": the controller must face a horizontal direction");
        }

        Rotation toNorth = StructureOrientation.rotation(facing, Direction.NORTH);
        List<Entry> entries = new ArrayList<>(positions.size());
        for (int i = 0; i < positions.size(); i++) {
            Vec3i offset = StructureOrientation.toLocal(positions.get(i).subtract(controllerPos), facing);
            entries.add(new Entry(offset, states.get(i).rotate(toNorth)));
        }
        return List.copyOf(entries);
    }
}
