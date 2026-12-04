package net.alexthecreator.create_aeronautics_immersive_engines.sound;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Sound events. Files and subtitles are mapped in {@code assets/<mod>/sounds.json}.
 * <ul>
 *   <li>Loops (client, {@code client/EngineSoundSet}, driven by the synced engine state, RPM and load):
 *       starter, three firing layers recorded at {@link #LOW_BASE_RPM}/{@link #MID_BASE_RPM}/{@link #HIGH_BASE_RPM}
 *       (crossfaded; pitch = rpm / base, which Minecraft limits to 0.5–2), and a mechanical coast layer.</li>
 *   <li>One-shots (played by the server on state changes and service actions).</li>
 * </ul>
 */
public final class IESounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, CreateAeronauticsImmersiveEngines.MOD_ID);

    /** Engine speed each firing loop was synthesised at (pitch 1.0). */
    public static final double LOW_BASE_RPM = 800;
    public static final double MID_BASE_RPM = 2400;
    public static final double HIGH_BASE_RPM = 4800;
    public static final double COAST_BASE_RPM = 2400;

    /** Live synthesized engine sound (streamed; its sounds.json file is only a silent stand-in). */
    public static final DeferredHolder<SoundEvent, SoundEvent> ENGINE_LIVE = register("engine_live");
    public static final DeferredHolder<SoundEvent, SoundEvent> ENGINE_STARTER = register("engine_starter");
    public static final DeferredHolder<SoundEvent, SoundEvent> ENGINE_LOW = register("engine_low");
    public static final DeferredHolder<SoundEvent, SoundEvent> ENGINE_MID = register("engine_mid");
    public static final DeferredHolder<SoundEvent, SoundEvent> ENGINE_HIGH = register("engine_high");
    public static final DeferredHolder<SoundEvent, SoundEvent> ENGINE_COAST = register("engine_coast");

    public static final DeferredHolder<SoundEvent, SoundEvent> ENGINE_CATCH = register("engine_catch");
    public static final DeferredHolder<SoundEvent, SoundEvent> ENGINE_SHUTDOWN = register("engine_shutdown");
    public static final DeferredHolder<SoundEvent, SoundEvent> ENGINE_STALL = register("engine_stall");
    public static final DeferredHolder<SoundEvent, SoundEvent> ENGINE_OVERHEAT = register("engine_overheat");
    public static final DeferredHolder<SoundEvent, SoundEvent> ENGINE_SEIZE = register("engine_seize");
    public static final DeferredHolder<SoundEvent, SoundEvent> SERVICE_OIL = register("service_oil");
    public static final DeferredHolder<SoundEvent, SoundEvent> SERVICE_REPAIR = register("service_repair");

    private IESounds() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(CreateAeronauticsImmersiveEngines.MOD_ID, name);
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(id));
    }

    public static void register(IEventBus eventBus) {
        SOUNDS.register(eventBus);
    }
}
