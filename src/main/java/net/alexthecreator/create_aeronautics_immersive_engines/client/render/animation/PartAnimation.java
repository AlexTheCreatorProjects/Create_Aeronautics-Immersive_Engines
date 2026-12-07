package net.alexthecreator.create_aeronautics_immersive_engines.client.render.animation;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.engine.EngineState;
import net.minecraft.core.Direction;
import org.joml.Vector3f;

import java.util.EnumSet;
import java.util.function.Predicate;

/**
 * CLIENT ONLY. One step of a moving part's animation: transforms the pose stack for this frame.
 *
 * <p>The pose stack is already at the part's slot in <b>model space</b>: origin = the slot's lower north-west
 * corner of a controller facing NORTH, 1 unit = 1 block (16 model pixels). Steps of a part run in the order they were
 * added, each on top of the previous one (like nesting transforms). Write your own as a lambda:
 *
 * <pre>{@code
 * (ctx, pose) -> pose.translate(0, Math.sin(ctx.visualCrankAngle()) * 2 / 16.0, 0) // 2 px bob
 * }</pre>
 *
 * Runs every frame, possibly off the main thread (Flywheel): only read {@code ctx}, never the world.
 */
@FunctionalInterface
public interface PartAnimation {
    void apply(EngineAnimationContext ctx, PoseStack pose);

    /** This animation only in the given states; otherwise the part keeps its rest pose for this step. */
    default PartAnimation onlyWhile(Predicate<EngineAnimationContext> condition) {
        return (ctx, pose) -> {
            if (condition.test(ctx)) {
                apply(ctx, pose);
            }
        };
    }

    // ---------------------------------------------------------------- ready-made steps

    /**
     * Turns with the crankshaft: angle = visual crank angle × {@code ratio} about {@code axis} through {@code pivot}
     * (model pixels). Ratio 1 = crank pulley, 0.5 = camshaft, 10 = a starter pinion on the flywheel ring gear;
     * negative = opposite direction.
     */
    static PartAnimation spinWithCrank(Vector3f pivotPx, Direction.Axis axis, float ratio) {
        return (ctx, pose) -> rotateAround(pose, pivotPx, axis, (float) (ctx.visualCrankAngle() * ratio));
    }

    /**
     * Slides back and forth along {@code axis} with the crank: offset = sin(visual crank angle × ratio + phase) ×
     * amplitude (model pixels). Inline-four pistons: phases 0, π, π, 0.
     */
    static PartAnimation slideWithCrank(Direction.Axis axis, float amplitudePx, float phaseRad, float ratio) {
        return (ctx, pose) -> {
            float offset = (float) (Math.sin(ctx.visualCrankAngle() * ratio + phaseRad) * amplitudePx / 16.0);
            translate(pose, axis, offset);
        };
    }

    /**
     * Moves by {@code distancePx} along {@code axis} over {@code seconds} after entering one of {@code states}, then
     * holds; back at rest in other states. E.g. a starter pinion engaging while cranking.
     */
    static PartAnimation easeInWhile(Direction.Axis axis, float distancePx, float seconds, EnumSet<EngineState> states) {
        return (ctx, pose) -> {
            if (states.contains(ctx.state())) {
                double t = seconds <= 0 ? 1 : Math.min(1, ctx.stateSeconds() / seconds);
                double eased = t * t * (3 - 2 * t); // smoothstep
                translate(pose, axis, (float) (eased * distancePx / 16.0));
            }
        };
    }

    // ---------------------------------------------------------------- helpers for custom steps

    /** Rotates {@code radians} about {@code axis} through {@code pivotPx} (model pixels). */
    static void rotateAround(PoseStack pose, Vector3f pivotPx, Direction.Axis axis, float radians) {
        float px = pivotPx.x() / 16.0F;
        float py = pivotPx.y() / 16.0F;
        float pz = pivotPx.z() / 16.0F;
        pose.translate(px, py, pz);
        pose.mulPose(switch (axis) {
            case X -> Axis.XP.rotation(radians);
            case Y -> Axis.YP.rotation(radians);
            case Z -> Axis.ZP.rotation(radians);
        });
        pose.translate(-px, -py, -pz);
    }

    /** Moves {@code blocks} along {@code axis} (1 block = 16 pixels). */
    static void translate(PoseStack pose, Direction.Axis axis, float blocks) {
        switch (axis) {
            case X -> pose.translate(blocks, 0, 0);
            case Y -> pose.translate(0, blocks, 0);
            case Z -> pose.translate(0, 0, blocks);
        }
    }
}
