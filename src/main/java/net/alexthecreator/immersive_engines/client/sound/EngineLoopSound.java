package net.alexthecreator.immersive_engines.client.sound;

import net.alexthecreator.immersive_engines.block.entity.EngineControllerBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.alexthecreator.immersive_engines.config.IEClientConfig;

/**
 * CLIENT ONLY. One looping layer of an engine's sound (see {@link EngineSounds}). Each tick it moves smoothly towards
 * the volume/pitch its {@link Mix} computes from the engine's synced state, so the 4-tick RPM sync does not step
 * audibly. Stops itself when the engine is removed, the level changes, or it has been silent for a while.
 */
public class EngineLoopSound extends AbstractTickableSoundInstance {
    /** Volume and pitch a layer should have right now. */
    public record Target(float volume, float pitch) {
        public static final Target SILENT = new Target(0F, 1F);
    }

    @FunctionalInterface
    public interface Mix {
        Target target(EngineControllerBlockEntity engine);
    }

    /** Fraction of the remaining difference applied per tick (≈ 150 ms time constant). */
    private static final float SMOOTHING = 0.3F;

    private final EngineControllerBlockEntity engine;
    private final Mix mix;
    private int silentTicks;
    private float mixVolume;

    public EngineLoopSound(SoundEvent event, EngineControllerBlockEntity engine, Mix mix) {
        super(event, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        this.engine = engine;
        this.mix = mix;
        this.looping = true;
        this.delay = 0;
        this.attenuation = Attenuation.NONE; // distance gain applied in tick (EngineSounds.distanceGain)
        this.x = engine.getBlockPos().getX() + 0.5;
        this.y = engine.getBlockPos().getY() + 0.5;
        this.z = engine.getBlockPos().getZ() + 0.5;
        Target start = mix.target(engine);
        this.volume = start.volume() * outputGain();
        this.pitch = start.pitch();
        this.mixVolume = start.volume();
    }

    @Override
    public boolean canStartSilent() {
        return true; // all layers start together; most are silent at first
    }

    @Override
    public void tick() {
        if (engine.isRemoved() || engine.getLevel() != Minecraft.getInstance().level) {
            stop();
            return;
        }
        Target target = mix.target(engine);
        mixVolume += (target.volume() - mixVolume) * SMOOTHING;
        volume = mixVolume * outputGain();
        pitch += (target.pitch() - pitch) * SMOOTHING;
        if (mixVolume < 0.003F && target.volume() == 0F) {
            mixVolume = 0F;
            volume = 0F;
            if (++silentTicks > EngineSounds.SILENT_TICKS_BEFORE_STOP && !EngineSounds.isAudible(engine)) {
                stop();
            }
        } else {
            silentTicks = 0;
        }
    }

    private float outputGain() {
        return (float) (EngineSounds.distanceGain(engine) * IEClientConfig.engineVolume()
                * engine.getClientSoundFactor()); // insulation upgrades
    }

    /** Stops the loop now (engine removed or unloaded). */
    void release() {
        stop();
    }
}
