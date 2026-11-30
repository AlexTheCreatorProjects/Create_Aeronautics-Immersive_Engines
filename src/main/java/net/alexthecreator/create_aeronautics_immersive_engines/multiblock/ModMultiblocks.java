package net.alexthecreator.create_aeronautics_immersive_engines.multiblock;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.block.ModBlocks;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/** All multiblock layouts of the mod. */
public final class ModMultiblocks {
    private ModMultiblocks() {
    }

    /**
     * Simple 4 Stroke I4 gasoline Engine — 1 wide, 3 high, 6 deep (15 blocks incl. controller).
     *
     * <pre>
     * Side view. The controller's front faces the player; the engine extends straight back from it.
     *
     *   up=2   .   H   H   H   H   .
     *   up=1   F   C   C   C   C   .
     *   up=0   K   B   B   B   B   M
     *  back=   0   1   2   3   4   5
     *
     *   K = Engine Controller (any horizontal facing; defines orientation)
     *   B = Engine Crankcase      C = Engine Cylinder      H = Engine Cylinder Head
     *   F = Engine Fuel Tank (on top of the controller)
     *   M = Engine Maintenance Hatch; its front must point away from the engine (rearwards), i.e. opposite
     *       to the controller's facing. Placing it while standing behind the engine does this automatically.
     * </pre>
     * Positions marked '.' are not part of the structure and may contain anything.
     */
    public static final MultiblockDefinition SIMPLE_4_STROKE_I4_GASOLINE_ENGINE = new MultiblockDefinition(
            ResourceLocation.fromNamespaceAndPath(CreateAeronauticsImmersiveEngines.MOD_ID, "simple_4_stroke_i4_gasoline_engine"),
            ModBlocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE_CONTROLLER,
            List.of(
                    new MultiblockMember(0, 1, 0, ModBlocks.ENGINE_FUEL_TANK),
                    new MultiblockMember(0, 0, 1, ModBlocks.ENGINE_CRANKCASE),
                    new MultiblockMember(0, 0, 2, ModBlocks.ENGINE_CRANKCASE),
                    new MultiblockMember(0, 0, 3, ModBlocks.ENGINE_CRANKCASE),
                    new MultiblockMember(0, 0, 4, ModBlocks.ENGINE_CRANKCASE),
                    new MultiblockMember(0, 1, 1, ModBlocks.ENGINE_CYLINDER),
                    new MultiblockMember(0, 1, 2, ModBlocks.ENGINE_CYLINDER),
                    new MultiblockMember(0, 1, 3, ModBlocks.ENGINE_CYLINDER),
                    new MultiblockMember(0, 1, 4, ModBlocks.ENGINE_CYLINDER),
                    new MultiblockMember(0, 2, 1, ModBlocks.ENGINE_CYLINDER_HEAD),
                    new MultiblockMember(0, 2, 2, ModBlocks.ENGINE_CYLINDER_HEAD),
                    new MultiblockMember(0, 2, 3, ModBlocks.ENGINE_CYLINDER_HEAD),
                    new MultiblockMember(0, 2, 4, ModBlocks.ENGINE_CYLINDER_HEAD),
                    new MultiblockMember(0, 0, 5, ModBlocks.ENGINE_MAINTENANCE_HATCH, MultiblockMember.RelativeFacing.BACK)
            ));

    private static final List<MultiblockDefinition> ALL = List.of(SIMPLE_4_STROKE_I4_GASOLINE_ENGINE);

    /**
     * Where an engine's crankshaft output connects to the high-speed drivetrain: the face {@code side} of the member at
     * {@code memberOffset}. A High-Speed Shaft (or other drivetrain block) placed against that face connects.
     */
    public record OutputPort(Vec3i memberOffset, MultiblockMember.RelativeFacing side) {
    }

    /** I4: the crank line is up=0; output at the rear face of the maintenance hatch (flywheel end, back=5). */
    private static final Map<MultiblockDefinition, OutputPort> OUTPUT_PORTS = Map.of(
            SIMPLE_4_STROKE_I4_GASOLINE_ENGINE, new OutputPort(new Vec3i(0, 0, 5), MultiblockMember.RelativeFacing.BACK));

    public static List<MultiblockDefinition> all() {
        return ALL;
    }

    public static Optional<OutputPort> outputPort(MultiblockDefinition definition) {
        return Optional.ofNullable(OUTPUT_PORTS.get(definition));
    }

    /** Cheap filter: could a block of this type carry an engine output port? */
    public static boolean isOutputPortBlock(Block block) {
        for (Map.Entry<MultiblockDefinition, OutputPort> e : OUTPUT_PORTS.entrySet()) {
            for (MultiblockMember member : e.getKey().members()) {
                if (member.offset().equals(e.getValue().memberOffset()) && member.block().get() == block) {
                    return true;
                }
            }
        }
        return false;
    }

    public static Optional<MultiblockDefinition> forController(Block block) {
        return ALL.stream().filter(def -> def.controller().get() == block).findFirst();
    }
}
