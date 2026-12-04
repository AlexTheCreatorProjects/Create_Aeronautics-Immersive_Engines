package net.alexthecreator.create_aeronautics_immersive_engines.client.render;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.IEMultiblocks;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.ModelEvent;
import org.joml.Vector3f;

import java.util.List;
import java.util.Map;

/**
 * CLIENT ONLY. Animation table: which separate models move, where, and how they follow the crankshaft.
 *
 * <p>Two kinds of engine animation are supported:
 * <ul>
 *   <li><b>Animated textures</b>: add a {@code .png.mcmeta} next to any texture used by the formed pieces. The formed
 *       engine is chunk geometry, so vanilla animates those textures automatically — no code needed.</li>
 *   <li><b>Moving parts</b>: list them here. Each part is its own block model (authored, like the formed pieces, for
 *       a controller facing NORTH) and is drawn every frame by {@link EngineAnimationRenderer}, rotated around
 *       {@code pivot} (model pixels, 0–16 within its slot) about {@code axis} (model space) by
 *       {@code crankAngle × speedRatio × visualSpeedFactor}. The crank angle comes from the synced RPM.</li>
 * </ul>
 * For other motion (pistons, valves, shaking) extend {@link MovingPart} or the renderer; it already receives the
 * crank angle, engine state and RPM.
 *
 * @see net.alexthecreator.create_aeronautics_immersive_engines.block.entity.EngineControllerBlockEntity#getCrankAngle
 */
public final class EngineMovingParts {
    private EngineMovingParts() {
    }

    /**
     * @param slot              controller-local slot {@code (right, up, back)} the part belongs to
     * @param model             standalone block model
     * @param pivot             rotation centre in model pixels
     * @param axis              rotation axis in model space (Z = along the engine)
     * @param speedRatio        revolutions per crank revolution (e.g. 0.5 for a camshaft)
     * @param visualSpeedFactor display slow-down; real crank speeds (13–110 rev/s) strobe at normal frame rates.
     *                          1.0 = true speed.
     */
    public record MovingPart(Vec3i slot, ModelResourceLocation model, Vector3f pivot, Direction.Axis axis,
                             float speedRatio, float visualSpeedFactor) {
    }

    private static final Map<ResourceLocation, List<MovingPart>> PARTS = Map.of(
            IEMultiblocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE.id(), List.of(
                    // TEMPORARY example: the crank pulley on the front cover turns with the crankshaft.
                    new MovingPart(new Vec3i(0, 0, 0), model("block/formed/i4/moving/crank_pulley"),
                            new Vector3f(8, 4, 3), Direction.Axis.Z, 1.0F, 0.1F)));

    private static ModelResourceLocation model(String path) {
        return ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(CreateAeronauticsImmersiveEngines.MOD_ID, path));
    }

    public static List<MovingPart> partsFor(ResourceLocation multiblockId) {
        return PARTS.getOrDefault(multiblockId, List.of());
    }

    /** Moving-part models are not referenced by blockstates, so they must be registered to be baked. */
    public static void registerAdditional(ModelEvent.RegisterAdditional event) {
        PARTS.values().stream().flatMap(List::stream).map(MovingPart::model).distinct().forEach(event::register);
    }
}
