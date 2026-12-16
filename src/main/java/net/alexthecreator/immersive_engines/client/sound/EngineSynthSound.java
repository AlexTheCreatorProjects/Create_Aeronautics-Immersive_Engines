package net.alexthecreator.immersive_engines.client.sound;

import net.alexthecreator.immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.immersive_engines.config.IEClientConfig;
import net.alexthecreator.immersive_engines.simulation.engine.EngineState;
import net.alexthecreator.immersive_engines.sound.IESounds;
import net.alexthecreator.immersive_engines.simulation.audio.InlineFourSynth;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.sounds.SoundSource;

import java.util.concurrent.CompletableFuture;

/**
 * One live engine voice: a streamed sound whose audio comes from an {@link InlineFourSynth} instead of a file. Every
 * client tick it passes the synced RPM, load and state to the synth and sets the distance gain (attenuation is done here,
 * see {@link EngineSounds#distanceGain}, so OpenAL only pans).
 */
final class EngineSynthSound extends AbstractTickableSoundInstance {
    private final EngineControllerBlockEntity engine;
    private final InlineFourSynth synth;
    private int silentTicks;
    private final long createdNanos = System.nanoTime();
    private volatile EngineSynthStream stream;

    EngineSynthSound(EngineControllerBlockEntity engine) {
        super(IESounds.ENGINE_LIVE.get(), SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        this.engine = engine;
        this.synth = new InlineFourSynth(engine.getBlockPos().asLong(), engine.engineType().sound()); // per engine kind (Prerelease11.1)
        this.looping = false; // the stream never ends on its own
        this.delay = 0;
        this.attenuation = Attenuation.NONE;
        this.x = engine.getBlockPos().getX() + 0.5;
        this.y = engine.getBlockPos().getY() + 0.5;
        this.z = engine.getBlockPos().getZ() + 0.5;
        pushState();
        this.volume = targetVolume();
    }

    @Override
    public CompletableFuture<AudioStream> getStream(SoundBufferLibrary soundBuffers, Sound sound, boolean looping) {
        stream = new EngineSynthStream(synth);
        return CompletableFuture.completedFuture(stream);
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public void tick() {
        if (engine.isRemoved() || engine.getLevel() != Minecraft.getInstance().level) {
            stop();
            return;
        }
        pushState();
        volume = targetVolume();
        if (synth.isSilent() && !EngineSounds.isAudible(engine)) {
            if (++silentTicks > EngineSounds.SILENT_TICKS_BEFORE_STOP) {
                stop();
            }
        } else {
            silentTicks = 0;
        }
    }

    private void pushState() {
        EngineState state = engine.getClientState();
        boolean cranking = state == EngineState.CRANKING;
        boolean firing = EngineSounds.isFiring(engine, engine.engine().definition());
        synth.setTarget(engine.getClientRpm(), engine.getClientLoad(), firing, cranking);
    }

    private float targetVolume() {
        return (float) (EngineSounds.distanceGain(engine) * IEClientConfig.engineVolume() * engine.getClientSoundFactor()); // insulation upgrades
    }

    /**
     * True when the sound thread has not pulled audio for {@code nanos}: the OpenAL source stopped (stream starved
     * after a long stall) or never started. Measured on the stream itself rather than via SoundManager#isActive, because
     * Sable wraps sounds played inside a ship plot in its own delegate instance, so isActive(this) is always false there
     * (that made every engine voice on a ship restart twice a second: audible gaps and a reset firing pattern).
     */
    boolean isStarved(long nanos) {
        EngineSynthStream s = stream;
        long last = s == null ? 0 : s.lastReadNanos();
        return System.nanoTime() - (last == 0 ? createdNanos : last) > nanos;
    }

    void release() {
        stop();
    }
}
