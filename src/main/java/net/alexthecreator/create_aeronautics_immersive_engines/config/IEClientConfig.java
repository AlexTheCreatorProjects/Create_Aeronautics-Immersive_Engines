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

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("audio");
        ENGINE_AUDIO = b.comment("Engine sound: LIVE = synthesized in real time, SAMPLES = pre-rendered loops.")
                .defineEnum("engineAudio", EngineAudio.LIVE);
        ENGINE_VOLUME = b.comment("Volume of running engines (multiplies the Blocks volume slider).")
                .defineInRange("engineVolume", 0.8, 0.0, 1.0);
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
}
