package net.alexthecreator.create_aeronautics_immersive_engines.client.sound;

import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.config.IEClientConfig;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.engine.EngineDefinition;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.engine.EngineState;
import net.alexthecreator.create_aeronautics_immersive_engines.sound.IESounds;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * CLIENT ONLY. Engine sounds, driven purely by the server-synced state, RPM and load of each engine controller (no
 * client simulation). Two modes ({@link IEClientConfig#engineAudio()}):
 * <ul>
 *   <li><b>LIVE</b> (default): one {@link EngineSynthSound} per engine, synthesized in real time by
 *       {@link net.alexthecreator.create_aeronautics_immersive_engines.simulation.audio.InlineFourSynth} (starter, firing,
 *       coasting all come out of the same model).</li>
 *   <li><b>SAMPLES</b>: one {@link EngineLoopSound} per layer: starter while CRANKING; firing low/mid/high crossfaded by
 *       RPM in log space, louder under load; coast while the crank turns without firing. Catch / shutdown / stall
 *       one-shots are played here on the synced state changes (the live synth makes those sounds by itself).</li>
 * </ul>
 * Voices are created once and only change parameters each tick (no restarts). They stop when the engine is silent for
 * {@link #SILENT_TICKS_BEFORE_STOP}, when its block entity is removed or unloaded, when the level changes, or when the
 * player is out of range. A live voice whose stream starved (long game stall) is restarted. Attenuation is computed
 * here ({@link #distanceGain}) rather than by OpenAL's linear roll-off, which sounds far too loud too far away.
 * Fault and service one-shots are played by the server.
 */
public final class EngineSounds {
    /** Voices are released after this long at zero volume (keeps short silent gaps without restarting). */
    static final int SILENT_TICKS_BEFORE_STOP = 40;
    /** Audible range, blocks. */
    static final double RANGE = 48;
    /** Full volume within this distance, blocks. */
    private static final double NEAR = 3;
    /** Beyond this distance no voices are kept. */
    private static final double MAX_DISTANCE = RANGE + 8;
    /** A live voice that is not active this many ticks after it was started is restarted (stream starved). */
    private static final int RESTART_GRACE_TICKS = 10;

    private static final Map<BlockPos, Voice> ACTIVE = new HashMap<>();
    private static final Map<BlockPos, EngineState> LAST_STATE = new HashMap<>();

    /** The sounds of one engine. */
    private record Voice(IEClientConfig.EngineAudio mode, List<EngineLoopSound> loops, EngineSynthSound live, int[] age) {
        boolean finished() {
            if (live != null) {
                return live.isStopped();
            }
            return loops.isEmpty() || loops.stream().allMatch(EngineLoopSound::isStopped);
        }

        void release() {
            if (live != null) {
                live.release();
                Minecraft.getInstance().getSoundManager().stop(live);
            }
            loops.forEach(EngineLoopSound::release);
        }
    }

    private EngineSounds() {
    }

    /** From the controller's client tick. */
    public static void tick(EngineControllerBlockEntity engine) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || engine.getLevel() != mc.level) {
            return;
        }
        BlockPos pos = engine.getBlockPos();
        IEClientConfig.EngineAudio mode = IEClientConfig.engineAudio();
        playStateOneShot(engine, mode);
        Voice voice = ACTIVE.get(pos);
        if (voice != null) {
            voice.age()[0]++;
            boolean starved = voice.live() != null && voice.age()[0] > RESTART_GRACE_TICKS
                    && !mc.getSoundManager().isActive(voice.live());
            if (voice.mode() != mode || voice.finished() || starved) {
                voice.release();
                ACTIVE.remove(pos);
                voice = null;
            }
        }
        boolean audible = isAudible(engine) && mc.player.distanceToSqr(pos.getCenter()) < MAX_DISTANCE * MAX_DISTANCE;
        if (voice == null && audible) {
            ACTIVE.put(pos, start(engine, mode));
        }
    }

    /** From the controller's setRemoved on the client (broken, chunk unloaded, level left). */
    public static void stop(EngineControllerBlockEntity engine) {
        Voice voice = ACTIVE.remove(engine.getBlockPos());
        LAST_STATE.remove(engine.getBlockPos());
        if (voice != null) {
            voice.release();
        }
    }

    static boolean isAudible(EngineControllerBlockEntity engine) {
        return engine.getClientRpm() > 1 || engine.getClientState() == EngineState.CRANKING;
    }

    /**
     * Gain over distance: full within {@link #NEAR}, then falling steeply (≈ −15 dB at half range, ≈ −30 dB at three
     * quarters) to silence at {@link #RANGE}. Perceived loudness is logarithmic, so a linear gain sounds nearly as loud
     * at the edge as up close.
     */
    static double distanceGain(double distance) {
        if (distance <= NEAR) {
            return 1;
        }
        double u = Math.min(1, (distance - NEAR) / (RANGE - NEAR));
        return Math.pow(1 - u, 2.5);
    }

    static double distanceGain(EngineControllerBlockEntity engine) {
        var player = Minecraft.getInstance().player;
        return player == null ? 0 : distanceGain(Math.sqrt(player.distanceToSqr(engine.getBlockPos().getCenter())));
    }

    /** SAMPLES mode only: catch, shutdown and stall one-shots on synced state changes. A failed start makes no bang. */
    private static void playStateOneShot(EngineControllerBlockEntity engine, IEClientConfig.EngineAudio mode) {
        EngineState now = engine.getClientState();
        EngineState before = LAST_STATE.put(engine.getBlockPos(), now);
        if (before == null || before == now || mode != IEClientConfig.EngineAudio.SAMPLES) {
            return;
        }
        Supplier<SoundEvent> event = switch (now) {
            case RUNNING -> before == EngineState.CRANKING ? IESounds.ENGINE_CATCH : null;
            case STOPPING -> IESounds.ENGINE_SHUTDOWN;
            case STALLED -> before == EngineState.RUNNING ? IESounds.ENGINE_STALL : null;
            default -> null;
        };
        double gain = distanceGain(engine);
        if (event != null && gain > 0.01 && engine.getLevel() != null) {
            BlockPos pos = engine.getBlockPos();
            engine.getLevel().playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, event.get(),
                    SoundSource.BLOCKS, (float) (0.6 * gain * IEClientConfig.engineVolume()), 1F, false);
        }
    }

    private static Voice start(EngineControllerBlockEntity engine, IEClientConfig.EngineAudio mode) {
        Minecraft mc = Minecraft.getInstance();
        if (mode == IEClientConfig.EngineAudio.LIVE) {
            EngineSynthSound live = new EngineSynthSound(engine);
            mc.getSoundManager().play(live);
            return new Voice(mode, List.of(), live, new int[1]);
        }
        EngineDefinition def = engine.engine().definition();
        List<EngineLoopSound> sounds = new ArrayList<>(5);
        sounds.add(loop(engine, IESounds.ENGINE_STARTER, e -> starter(e)));
        sounds.add(loop(engine, IESounds.ENGINE_LOW, e -> firing(e, def, IESounds.LOW_BASE_RPM, Layer.LOW)));
        sounds.add(loop(engine, IESounds.ENGINE_MID, e -> firing(e, def, IESounds.MID_BASE_RPM, Layer.MID)));
        sounds.add(loop(engine, IESounds.ENGINE_HIGH, e -> firing(e, def, IESounds.HIGH_BASE_RPM, Layer.HIGH)));
        sounds.add(loop(engine, IESounds.ENGINE_COAST, e -> coast(e, def)));
        sounds.forEach(sound -> mc.getSoundManager().play(sound));
        return new Voice(mode, sounds, null, new int[1]);
    }

    private static EngineLoopSound loop(EngineControllerBlockEntity engine, Supplier<SoundEvent> event, EngineLoopSound.Mix mix) {
        return new EngineLoopSound(event.get(), engine, mix);
    }

    // ------------------------------------------------------------------ mixing (volume, pitch) per layer

    enum Layer { LOW, MID, HIGH }

    /** Crossfade points in RPM: LOW→MID and MID→HIGH (each layer stays within its 0.5–2 pitch range). */
    static final double LOW_MID_FROM = 1150, LOW_MID_TO = 1550, MID_HIGH_FROM = 3400, MID_HIGH_TO = 4600;

    static boolean isFiring(EngineControllerBlockEntity e, EngineDefinition def) {
        EngineState state = e.getClientState();
        return state == EngineState.RUNNING || (state == EngineState.CRANKING && e.getClientRpm() >= def.minFiringRpm());
    }

    static EngineLoopSound.Target starter(EngineControllerBlockEntity e) {
        if (e.getClientState() != EngineState.CRANKING) {
            return EngineLoopSound.Target.SILENT;
        }
        return new EngineLoopSound.Target(0.3F, (float) (0.85 + 0.35 * Math.min(1.0, e.getClientRpm() / 400.0)));
    }

    static EngineLoopSound.Target firing(EngineControllerBlockEntity e, EngineDefinition def, double baseRpm, Layer layer) {
        if (!isFiring(e, def)) {
            return EngineLoopSound.Target.SILENT;
        }
        double rpm = Math.max(def.minFiringRpm(), e.getClientRpm());
        double weight = layerWeight(rpm, layer);
        if (weight <= 0) {
            return new EngineLoopSound.Target(0F, pitch(rpm, baseRpm));
        }
        double load = e.getClientLoad();
        double volume = weight * (0.45 + 0.55 * load) * (layer == Layer.HIGH ? 1.0 : 0.95);
        return new EngineLoopSound.Target((float) volume, pitch(rpm, baseRpm));
    }

    static EngineLoopSound.Target coast(EngineControllerBlockEntity e, EngineDefinition def) {
        if (isFiring(e, def) || e.getClientState() == EngineState.CRANKING) {
            return EngineLoopSound.Target.SILENT;
        }
        double rpm = e.getClientRpm();
        double volume = 0.5 * Math.min(1.0, rpm / 900.0);
        return new EngineLoopSound.Target((float) volume, pitch(Math.max(rpm, 1300), IESounds.COAST_BASE_RPM));
    }

    /** Equal-power crossfade weights, in log-RPM between the fade points. */
    static double layerWeight(double rpm, Layer layer) {
        double a = fade(rpm, LOW_MID_FROM, LOW_MID_TO);   // 0 = low, 1 = mid
        double b = fade(rpm, MID_HIGH_FROM, MID_HIGH_TO); // 0 = mid, 1 = high
        return switch (layer) {
            case LOW -> Math.cos(a * Math.PI / 2);
            case MID -> Math.sin(a * Math.PI / 2) * Math.cos(b * Math.PI / 2);
            case HIGH -> Math.sin(b * Math.PI / 2);
        };
    }

    private static double fade(double rpm, double from, double to) {
        if (rpm <= from) {
            return 0;
        }
        if (rpm >= to) {
            return 1;
        }
        return Math.log(rpm / from) / Math.log(to / from);
    }

    private static float pitch(double rpm, double baseRpm) {
        return (float) Math.max(0.5, Math.min(2.0, rpm / baseRpm));
    }
}
