package net.alexthecreator.create_aeronautics_immersive_engines.client.sound;

import net.alexthecreator.create_aeronautics_immersive_engines.simulation.audio.InlineFourSynth;
import net.minecraft.client.sounds.AudioStream;
import org.lwjgl.BufferUtils;

import javax.sound.sampled.AudioFormat;
import java.nio.ByteBuffer;

/**
 * Endless 16-bit mono PCM stream rendered by an {@link InlineFourSynth}. Minecraft's streaming channel keeps 4 buffers
 * queued and refills them every tick on the sound thread; each read returns {@link #CHUNK_SAMPLES} (≈ 75 ms) whatever
 * size is asked for, so the sound follows the engine with ≈ 0.2–0.3 s delay instead of the default 4 s of 1-second
 * buffers. If the game stalls longer than the queue, OpenAL stops the source; {@link EngineSounds} notices that no buffer was
 * read for a while ({@link #lastReadNanos}) and restarts it.
 */
final class EngineSynthStream implements AudioStream {
    static final int CHUNK_SAMPLES = InlineFourSynth.SAMPLE_RATE * 75 / 1000;
    private static final AudioFormat FORMAT = new AudioFormat(InlineFourSynth.SAMPLE_RATE, 16, 1, true, false);

    private final InlineFourSynth synth;
    private final float[] samples = new float[CHUNK_SAMPLES];
    private volatile boolean closed;
    /** System.nanoTime of the last buffer handed to the sound thread (0 = none yet). */
    private volatile long lastReadNanos;

    EngineSynthStream(InlineFourSynth synth) {
        this.synth = synth;
    }

    @Override
    public AudioFormat getFormat() {
        return FORMAT;
    }

    @Override
    public ByteBuffer read(int size) {
        lastReadNanos = System.nanoTime();
        ByteBuffer buffer = BufferUtils.createByteBuffer(CHUNK_SAMPLES * 2); // native order, as OpenAL expects
        if (closed) {
            buffer.flip();
            return buffer; // empty: no more data
        }
        synth.render(samples);
        for (float s : samples) {
            buffer.putShort((short) Math.max(-32768, Math.min(32767, Math.round(s * 32767F))));
        }
        buffer.flip();
        return buffer;
    }

    long lastReadNanos() {
        return lastReadNanos;
    }

    @Override
    public void close() {
        closed = true;
    }
}
