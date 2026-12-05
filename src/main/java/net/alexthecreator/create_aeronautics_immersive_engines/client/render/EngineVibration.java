package net.alexthecreator.create_aeronautics_immersive_engines.client.render;

import net.alexthecreator.create_aeronautics_immersive_engines.simulation.engine.EngineState;
import org.joml.Vector3f;

/**
 * CLIENT ONLY, pure. Small body shake of a running engine (Stage 10 prototype, used only by the unified body). Driven
 * by the crank angle at the I4 firing rate (2 pulses per revolution); at real speeds this aliases into an irregular
 * jitter at the frame rate, which reads as vibration. Amplitude in blocks: idle 0.010 (≈ 0.16 px), full load 0.030.
 */
public final class EngineVibration {
    public static final float IDLE_AMPLITUDE = 0.010F;
    public static final float LOAD_AMPLITUDE = 0.020F;
    public static final float CRANKING_AMPLITUDE = 0.012F;

    private EngineVibration() {
    }

    public static float amplitude(EngineState state, double load) {
        return switch (state) {
            case RUNNING, STOPPING -> IDLE_AMPLITUDE + LOAD_AMPLITUDE * (float) Math.clamp(load, 0.0, 1.0);
            case CRANKING -> CRANKING_AMPLITUDE;
            default -> 0.0F;
        };
    }

    /** Writes the offset (blocks, world axes) into {@code out} and returns it. Each component is within ±amplitude. */
    public static Vector3f offset(EngineState state, double load, double crankAngle, Vector3f out) {
        float a = amplitude(state, load);
        if (a == 0.0F) {
            return out.zero();
        }
        double phase = crankAngle * 2.0;
        return out.set(a * 0.6F * (float) Math.sin(phase + 1.3),
                a * (float) Math.sin(phase),
                a * 0.4F * (float) Math.sin(phase * 0.5 + 0.4));
    }
}
