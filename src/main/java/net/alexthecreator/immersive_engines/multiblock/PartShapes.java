package net.alexthecreator.immersive_engines.multiblock;

import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Hitboxes (outline + collision) of Multiblock Parts (Prerelease10.3): per multiblock file
 * ({@link FormedShapeData#loadMultiblock}), authored for a structure facing NORTH like the split models and rotated
 * to the structure facing. Full cube without a file or entry. Vertical structures (UP/DOWN) are not rotated: give
 * vertical-capable multiblocks symmetric or no shapes. Cached; thread-safe (server, client, meshing threads).
 */
public final class PartShapes {
    private static final Map<MultiblockDefinition, FormedShapeData.PartShapeFile> FILES = new ConcurrentHashMap<>();
    private static final Map<Key, VoxelShape> SHAPES = new ConcurrentHashMap<>();

    private record Key(MultiblockDefinition def, Vec3i offset, Direction facing) {
    }

    private PartShapes() {
    }

    public static VoxelShape shape(MultiblockDefinition def, Vec3i offset, Direction facing) {
        return SHAPES.computeIfAbsent(new Key(def, offset, facing), PartShapes::build);
    }

    private static VoxelShape build(Key key) {
        MultiblockMember member = key.def().memberAt(key.offset());
        if (member == null) {
            return Shapes.block();
        }
        FormedShapeData.PartShapeFile file = FILES.computeIfAbsent(key.def(), PartShapes::load);
        List<FormedShapeData.Box> boxes = file.shapeFor(key.offset().getX(), key.offset().getY(), key.offset().getZ(),
                BuiltInRegistries.BLOCK.getKey(member.block()).toString());
        if (boxes == null) {
            return Shapes.block();
        }
        int quarterTurns = key.facing().getAxis().isHorizontal()
                ? Math.floorMod((int) key.facing().toYRot() + 180, 360) / 90 // same rotation as the formed models
                : 0;
        VoxelShape shape = Shapes.empty();
        for (FormedShapeData.Box box : boxes) {
            FormedShapeData.Box r = box.rotatedY(quarterTurns);
            shape = Shapes.or(shape, Shapes.box(r.x1() / 16, r.y1() / 16, r.z1() / 16, r.x2() / 16, r.y2() / 16, r.z2() / 16));
        }
        return shape.optimize();
    }

    private static FormedShapeData.PartShapeFile load(MultiblockDefinition def) {
        try {
            return FormedShapeData.loadMultiblock(FormedShapeData.classpath(), def.id().getNamespace(), def.id().getPath());
        } catch (IllegalArgumentException e) {
            ImmersiveEngines.LOGGER.error("{} — parts of {} keep full-cube hitboxes", e.getMessage(), def.id());
            return FormedShapeData.PartShapeFile.EMPTY;
        }
    }
}
