package net.alexthecreator.create_aeronautics_immersive_engines.client.render.animation;

import com.mojang.logging.LogUtils;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.engine.EngineState;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.ModelEvent;
import org.joml.Vector3f;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

/**
 * CLIENT ONLY. The one place to declare how an engine's moving parts animate. Drawn by the Flywheel visual
 * ({@code EngineMovingPartsVisual}) or, without Flywheel, the block-entity renderer — both read this table.
 *
 * <pre>{@code
 * EngineFlywheelApi.engine(IEMultiblocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE.id())
 *         .visualSpeed(0.1F)
 *         // always turns with the crank
 *         .part("block/formed/i4/moving/crank_pulley", 0, 0, 0)
 *             .spinWithCrank(8, 4, 3, Direction.Axis.Z, 1.0F)
 *             .add()
 *         // starter: pinion slides in and spins only while cranking
 *         .part("block/formed/i4/moving/starter_pinion", 1, 0, 2)
 *             .whileCranking(PartAnimation.easeInWhile(Direction.Axis.Z, -2, 0.2F, EnumSet.of(EngineState.CRANKING)))
 *             .whileCranking(PartAnimation.spinWithCrank(new Vector3f(4, 3, 8), Direction.Axis.Z, -10))
 *             .add()
 *         // animated texture (.png.mcmeta) that should only be seen while cranking
 *         .part("block/formed/i4/moving/starter_glow", 1, 0, 2).visibleOnlyWhileCranking().add();
 * }</pre>
 *
 * <h2>Texture animations that only play in some states</h2>
 * Vanilla animated textures ({@code .png.mcmeta}) run all the time. To show one only while cranking, put the faces
 * that use it into their own part model and make that part {@link PartBuilder#visibleOnlyWhileCranking()}; if the
 * static version of those faces must disappear meanwhile, make it a part too and mark it
 * {@link PartBuilder#hiddenWhileCranking()} (chunk-rendered formed geometry cannot be hidden per frame). The animation
 * then shows whatever frame the texture is at when it appears; it does not restart.
 *
 * <h2>Rules</h2>
 * <ul>
 *   <li>Declare everything before models are baked: from the client mod constructor (as {@code IEEngineAnimations}
 *       does). Parts added later are ignored with a warning — their models would not be baked.</li>
 *   <li>Part models are ordinary block models, authored like the formed pieces for a controller facing NORTH; the
 *       slot is controller-local {@code (right, up, back)}.</li>
 *   <li>Animations are presentation only: they read the synced state and never affect the simulation.</li>
 * </ul>
 */
public final class EngineFlywheelApi {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Crank speeds strobe at frame rate; 0.1 = a tenth of the true speed. Per engine, shared by all its parts. */
    public static final float DEFAULT_VISUAL_SPEED = 0.1F;

    private static final Map<ResourceLocation, EngineAnimations> ENGINES = new ConcurrentHashMap<>();
    private static volatile boolean modelsRegistered;

    private EngineFlywheelApi() {
    }

    /** A moving part, ready to draw. */
    public record MovingPart(String name, Vec3i slot, ModelResourceLocation model, List<PartAnimation> animations,
                             Predicate<EngineAnimationContext> visible) {
    }

    /** All parts of one engine type plus its visual speed factor. */
    public record EngineAnimations(float visualSpeed, List<MovingPart> parts) {
        static final EngineAnimations NONE = new EngineAnimations(DEFAULT_VISUAL_SPEED, List.of());
    }

    // ---------------------------------------------------------------- declaring

    /** Starts (or continues) the declaration for the engine multiblock {@code multiblockId}. */
    public static EngineBuilder engine(ResourceLocation multiblockId) {
        return new EngineBuilder(multiblockId);
    }

    public static final class EngineBuilder {
        private final ResourceLocation id;

        private EngineBuilder(ResourceLocation id) {
            this.id = id;
        }

        /** Speed factor for crank-driven motion (see {@link EngineAnimationContext#visualCrankAngle}); 1 = true speed. */
        public EngineBuilder visualSpeed(float factor) {
            ENGINES.compute(id, (key, old) -> new EngineAnimations(factor, old == null ? List.of() : old.parts()));
            return this;
        }

        /** A part using the model {@code <namespace of the engine>:<modelPath>} in the slot (right, up, back). */
        public PartBuilder part(String modelPath, int right, int up, int back) {
            return part(ResourceLocation.fromNamespaceAndPath(id.getNamespace(), modelPath), new Vec3i(right, up, back));
        }

        public PartBuilder part(ResourceLocation model, Vec3i slot) {
            return new PartBuilder(this, model, slot);
        }

        private void add(MovingPart part) {
            if (modelsRegistered) {
                LOGGER.warn("Engine part {} for {} declared after model registration; it will not be drawn", part.name(), id);
                return;
            }
            ENGINES.compute(id, (key, old) -> {
                List<MovingPart> parts = new ArrayList<>(old == null ? List.of() : old.parts());
                parts.add(part);
                return new EngineAnimations(old == null ? DEFAULT_VISUAL_SPEED : old.visualSpeed(), List.copyOf(parts));
            });
        }
    }

    public static final class PartBuilder {
        private final EngineBuilder engine;
        private final ResourceLocation model;
        private final Vec3i slot;
        private final List<PartAnimation> animations = new ArrayList<>();
        private Predicate<EngineAnimationContext> visible = ctx -> true;

        private PartBuilder(EngineBuilder engine, ResourceLocation model, Vec3i slot) {
            this.engine = engine;
            this.model = model;
            this.slot = slot;
        }

        /** Adds a step that always runs. */
        public PartBuilder animate(PartAnimation animation) {
            animations.add(animation);
            return this;
        }

        /** Adds a step that runs only while the starter cranks the engine. */
        public PartBuilder whileCranking(PartAnimation animation) {
            return whileState(animation, EngineState.CRANKING);
        }

        /** Adds a step that runs only while the engine runs on its own. */
        public PartBuilder whileRunning(PartAnimation animation) {
            return whileState(animation, EngineState.RUNNING);
        }

        /** Adds a step that runs only in the given states. */
        public PartBuilder whileState(PartAnimation animation, EngineState first, EngineState... rest) {
            EnumSet<EngineState> states = EnumSet.of(first, rest);
            return animate(animation.onlyWhile(ctx -> states.contains(ctx.state())));
        }

        /** Shortcut: turn with the crank about {@code axis} through the pivot (model pixels). */
        public PartBuilder spinWithCrank(float pivotX, float pivotY, float pivotZ, Direction.Axis axis, float ratio) {
            return animate(PartAnimation.spinWithCrank(new Vector3f(pivotX, pivotY, pivotZ), axis, ratio));
        }

        /** Draw the part only when {@code condition} holds (checked every frame). */
        public PartBuilder visibleWhen(Predicate<EngineAnimationContext> condition) {
            visible = condition;
            return this;
        }

        /** Only drawn while cranking, e.g. a model with an animated texture that should only play then. */
        public PartBuilder visibleOnlyWhileCranking() {
            return visibleWhen(EngineAnimationContext::isCranking);
        }

        /** Not drawn while cranking, e.g. the static counterpart of a {@link #visibleOnlyWhileCranking()} part. */
        public PartBuilder hiddenWhileCranking() {
            return visibleWhen(ctx -> !ctx.isCranking());
        }

        /** Finishes this part and returns to the engine. */
        public EngineBuilder add() {
            engine.add(new MovingPart(model.getPath(), slot, ModelResourceLocation.standalone(model),
                    List.copyOf(animations), visible));
            return engine;
        }
    }

    // ---------------------------------------------------------------- reading (renderers)

    public static EngineAnimations animationsFor(ResourceLocation multiblockId) {
        return ENGINES.getOrDefault(multiblockId, EngineAnimations.NONE);
    }

    public static List<MovingPart> partsFor(ResourceLocation multiblockId) {
        return animationsFor(multiblockId).parts();
    }

    /** Part models are not referenced by blockstates, so they must be registered to be baked. */
    public static void registerAdditional(ModelEvent.RegisterAdditional event) {
        modelsRegistered = true;
        ENGINES.values().stream().flatMap(e -> e.parts().stream()).map(MovingPart::model).distinct().forEach(event::register);
    }
}
