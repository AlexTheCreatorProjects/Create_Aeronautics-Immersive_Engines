package net.alexthecreator.create_aeronautics_immersive_engines.client;

import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.engine.EngineDefinition;
import net.alexthecreator.create_aeronautics_immersive_engines.engine.EngineState;
import net.alexthecreator.create_aeronautics_immersive_engines.sound.IESounds;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * CLIENT ONLY. Engine loop sounds, driven purely by the server-synced state, RPM and load of each engine controller
 * (no client simulation). One {@link EngineLoopSound} per layer and engine while the engine is audible:
 * <ul>
 *   <li>starter: while CRANKING;</li>
 *   <li>firing low/mid/high: while firing (RUNNING, or CRANKING once fast enough to fire); crossfaded by RPM in log
 *       space, louder under load;</li>
 *   <li>coast: mechanical noise while the crank turns without firing (stopping, stalled, driven while off).</li>
 * </ul>
 * Loops are created once and only change volume/pitch each tick (no restarts). They stop when the engine is silent for
 * {@link #SILENT_TICKS_BEFORE_STOP}, when its block entity is removed or unloaded, when the level changes, or when the
 * player is out of range. One-shots (catch, shutdown, stall, fault, service) are played by the server.
 */
public final class EngineSounds {
    /** Loops are released after this long at zero volume (keeps short silent gaps without restarting). */
    static final int SILENT_TICKS_BEFORE_STOP = 40;
    /** Beyond this distance no loops are kept (the sounds' attenuation distance is 48 blocks). */
    private static final double MAX_DISTANCE = 56;

    private static final Map<BlockPos, List<EngineLoopSound>> ACTIVE = new HashMap<>();

    private EngineSounds() {
    }

    /** From the controller's client tick. */
    public static void tick(EngineControllerBlockEntity engine) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || engine.getLevel() != mc.level) {
            return;
        }
        BlockPos pos = engine.getBlockPos();
        List<EngineLoopSound> sounds = ACTIVE.get(pos);
        if (sounds != null && (sounds.isEmpty() || sounds.stream().allMatch(EngineLoopSound::isStopped))) {
            ACTIVE.remove(pos);
            sounds = null;
        }
        boolean audible = isAudible(engine) && mc.player.distanceToSqr(pos.getCenter()) < MAX_DISTANCE * MAX_DISTANCE;
        if (sounds == null && audible) {
            sounds = start(engine);
            ACTIVE.put(pos, sounds);
        }
    }

    /** From the controller's setRemoved on the client (broken, chunk unloaded, level left). */
    public static void stop(EngineControllerBlockEntity engine) {
        List<EngineLoopSound> sounds = ACTIVE.remove(engine.getBlockPos());
        if (sounds != null) {
            sounds.forEach(EngineLoopSound::release);
        }
    }

    static boolean isAudible(EngineControllerBlockEntity engine) {
        return engine.getClientRpm() > 1 || engine.getClientState() == EngineState.CRANKING;
    }

    private static List<EngineLoopSound> start(EngineControllerBlockEntity engine) {
        EngineDefinition def = engine.engine().definition();
        List<EngineLoopSound> sounds = new ArrayList<>(5);
        sounds.add(loop(engine, IESounds.ENGINE_STARTER, e -> starter(e)));
        sounds.add(loop(engine, IESounds.ENGINE_LOW, e -> firing(e, def, IESounds.LOW_BASE_RPM, Layer.LOW)));
        sounds.add(loop(engine, IESounds.ENGINE_MID, e -> firing(e, def, IESounds.MID_BASE_RPM, Layer.MID)));
        sounds.add(loop(engine, IESounds.ENGINE_HIGH, e -> firing(e, def, IESounds.HIGH_BASE_RPM, Layer.HIGH)));
        sounds.add(loop(engine, IESounds.ENGINE_COAST, e -> coast(e, def)));
        Minecraft mc = Minecraft.getInstance();
        sounds.forEach(sound -> mc.getSoundManager().play(sound));
        return sounds;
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
        return new EngineLoopSound.Target(0.55F, (float) (0.85 + 0.35 * Math.min(1.0, e.getClientRpm() / 400.0)));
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
