package net.alexthecreator.create_aeronautics_immersive_engines.multiblock;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.block.ModBlocks;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.EngineCasingBlock;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** All multiblock layouts of the mod. */
public final class ModMultiblocks {
    private ModMultiblocks() {
    }

    /**
     * Simple 4 Stroke I4 gasoline Engine — 3 wide, 3 high, 6 deep (23 blocks incl. controller).
     *
     * <pre>
     * Side view (right=0). The controller's front faces the player; the engine extends straight back from it.
     *
     *   up=2   .   H   H   H   H   .
     *   up=1   F   C   C   C   C   .
     *   up=0   K   B   B   B   B   M
     *  back=   0   1   2   3   4   5
     *
     * Top view of the floor level (up=0), front on the left:
     *
     *   right=-1 (left)    .   E   E   E   E   .
     *   right= 0           K   B   B   B   B   M
     *   right=+1 (right)   .   E   E   E   E   .
     *
     *   K = Engine Controller (any horizontal facing; defines orientation)
     *   B = Engine Casing (lower block; no port allowed)      C = Engine Cylinder      H = Engine Cylinder Head
     *   E = Engine Casing, or optionally an Engine Port (port slot; the port's outer face is its connection face)
     *   F = Engine Fuel Tank (on top of the controller)
     *   M = Engine Maintenance Hatch; its front must point away from the engine (rearwards), i.e. opposite
     *       to the controller's facing. Placing it while standing behind the engine does this automatically.
     * </pre>
     * Positions marked '.' are not part of the structure and may contain anything.
     */
    public static final MultiblockDefinition SIMPLE_4_STROKE_I4_GASOLINE_ENGINE = new MultiblockDefinition(
            ResourceLocation.fromNamespaceAndPath(CreateAeronauticsImmersiveEngines.MOD_ID, "simple_4_stroke_i4_gasoline_engine"),
            ModBlocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE_CONTROLLER,
            i4Members());

    private static List<MultiblockMember> i4Members() {
        List<MultiblockMember> members = new ArrayList<>(List.of(
                new MultiblockMember(0, 1, 0, ModBlocks.ENGINE_FUEL_TANK),
                new MultiblockMember(0, 0, 1, ModBlocks.ENGINE_CASING).withPiece(EngineCasingBlock.PIECE_LOWER),
                new MultiblockMember(0, 0, 2, ModBlocks.ENGINE_CASING).withPiece(EngineCasingBlock.PIECE_LOWER),
                new MultiblockMember(0, 0, 3, ModBlocks.ENGINE_CASING).withPiece(EngineCasingBlock.PIECE_LOWER),
                new MultiblockMember(0, 0, 4, ModBlocks.ENGINE_CASING).withPiece(EngineCasingBlock.PIECE_LOWER),
                new MultiblockMember(0, 1, 1, ModBlocks.ENGINE_CYLINDER),
                new MultiblockMember(0, 1, 2, ModBlocks.ENGINE_CYLINDER),
                new MultiblockMember(0, 1, 3, ModBlocks.ENGINE_CYLINDER),
                new MultiblockMember(0, 1, 4, ModBlocks.ENGINE_CYLINDER),
                new MultiblockMember(0, 2, 1, ModBlocks.ENGINE_CYLINDER_HEAD),
                new MultiblockMember(0, 2, 2, ModBlocks.ENGINE_CYLINDER_HEAD),
                new MultiblockMember(0, 2, 3, ModBlocks.ENGINE_CYLINDER_HEAD),
                new MultiblockMember(0, 2, 4, ModBlocks.ENGINE_CYLINDER_HEAD),
                new MultiblockMember(0, 0, 5, ModBlocks.ENGINE_MAINTENANCE_HATCH, MultiblockMember.RelativeFacing.BACK)));
        for (int back = 1; back <= 4; back++) {
            members.add(MultiblockMember.oneOf(-1, 0, back, ModBlocks.ENGINE_CASING, ModBlocks.ENGINE_PORT));
            members.add(MultiblockMember.oneOf(1, 0, back, ModBlocks.ENGINE_CASING, ModBlocks.ENGINE_PORT));
        }
        return members;
    }

    private static final List<MultiblockDefinition> ALL = List.of(SIMPLE_4_STROKE_I4_GASOLINE_ENGINE);

    /**
     * A position where an Engine Port may replace the default block. {@code outward} is the port's connection face
     * (away from the engine), relative to the engine.
     */
    public record PortSlot(Vec3i offset, MultiblockMember.RelativeFacing outward) {
    }

    /** I4: the 8 floor-level slots left and right of the four cylinders. */
    private static final Map<MultiblockDefinition, List<PortSlot>> PORT_SLOTS = Map.of(
            SIMPLE_4_STROKE_I4_GASOLINE_ENGINE, i4PortSlots());

    private static List<PortSlot> i4PortSlots() {
        List<PortSlot> slots = new ArrayList<>(8);
        for (int back = 1; back <= 4; back++) {
            slots.add(new PortSlot(new Vec3i(-1, 0, back), MultiblockMember.RelativeFacing.LEFT));
            slots.add(new PortSlot(new Vec3i(1, 0, back), MultiblockMember.RelativeFacing.RIGHT));
        }
        return List.copyOf(slots);
    }

    public static List<MultiblockDefinition> all() {
        return ALL;
    }

    public static List<PortSlot> portSlots(MultiblockDefinition definition) {
        return PORT_SLOTS.getOrDefault(definition, List.of());
    }

    /** The port slot at a controller-local offset, if any. */
    public static Optional<PortSlot> portSlotAt(MultiblockDefinition definition, Vec3i offset) {
        return portSlots(definition).stream().filter(slot -> slot.offset().equals(offset)).findFirst();
    }

    public static Optional<MultiblockDefinition> forController(Block block) {
        return ALL.stream().filter(def -> def.controller().get() == block).findFirst();
    }
}
