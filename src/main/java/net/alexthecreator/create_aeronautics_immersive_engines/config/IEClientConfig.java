package net.alexthecreator.create_aeronautics_immersive_engines.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Client-only settings ({@code config/create_aeronautics_immersive_engines-client.toml}). Read on the client only. */
public final class IEClientConfig {
    public enum EngineAudio {
        /** Real-time synthesized from the engine's speed, load and state (default). */
        LIVE,
        /** The older pre-rendered loops, crossfaded and pitched by RPM. */
        SAMPLES
    }

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.EnumValue<EngineAudio> ENGINE_AUDIO;
    public static final ModConfigSpec.DoubleValue ENGINE_VOLUME;
    public static final ModConfigSpec.BooleanValue FLYWHEEL_MOVING_PARTS;
    public static final ModConfigSpec.BooleanValue UNIFIED_ENGINE_PROTOTYPE;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("audio");
        ENGINE_AUDIO = b.comment("Engine sound: LIVE = synthesized in real time, SAMPLES = pre-rendered loops.")
                .defineEnum("engineAudio", EngineAudio.LIVE);
        ENGINE_VOLUME = b.comment("Volume of running engines (multiplies the Blocks volume slider).")
                .defineInRange("engineVolume", 0.8, 0.0, 1.0);
        b.pop();
        b.push("render");
        FLYWHEEL_MOVING_PARTS = b.comment("Draw engine moving parts with Flywheel (instanced, from Create) when its backend is on.",
                        "false = always use the plain block-entity renderer. Needs a restart.")
                .define("flywheelMovingParts", true);
        UNIFIED_ENGINE_PROTOTYPE = b.comment("EXPERIMENTAL (Stage 10 prototype): draw the whole formed I4 with Flywheel instead of chunk geometry,",
                        "with a small running vibration. Known issues: no breaking cracks on engine parts except the controller,",
                        "flat per-block lighting. Needs flywheelMovingParts and an active Flywheel backend. Needs a restart.")
                .define("unifiedEnginePrototype", false);
        b.pop();
        SPEC = b.build();
    }

    private IEClientConfig() {
    }

    public static EngineAudio engineAudio() {
        return SPEC.isLoaded() ? ENGINE_AUDIO.get() : EngineAudio.LIVE;
    }

    public static float engineVolume() {
        return SPEC.isLoaded() ? ENGINE_VOLUME.get().floatValue() : 0.7F;
    }

    public static boolean flywheelMovingParts() {
        return !SPEC.isLoaded() || FLYWHEEL_MOVING_PARTS.get();
    }

    public static boolean unifiedEnginePrototype() {
        return SPEC.isLoaded() && UNIFIED_ENGINE_PROTOTYPE.get() && FLYWHEEL_MOVING_PARTS.get();
    }
}
