package net.alexthecreator.create_aeronautics_immersive_engines.simulation.audio;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class InlineFourSynthTest {
    private static final int SECOND = InlineFourSynth.SAMPLE_RATE;

    /** RMS (linear) of {@code seconds} after settling for one second in the given state. */
    private static double rms(double rpm, double load, boolean firing, boolean cranking, double seconds) {
        InlineFourSynth synth = new InlineFourSynth(7);
        synth.setTarget(rpm, load, firing, cranking);
        synth.render(new float[SECOND]);
        float[] out = new float[(int) (SECOND * seconds)];
        synth.render(out);
        double sum = 0;
        for (float f : out) {
            assertTrue(Float.isFinite(f), "non-finite sample");
            assertTrue(Math.abs(f) <= 1, "sample out of range: " + f);
            sum += f * f;
        }
        return Math.sqrt(sum / out.length);
    }

    @Test
    void silentAtRest() {
        InlineFourSynth synth = new InlineFourSynth(1);
        synth.setTarget(0, 0, false, false);
        float[] out = new float[SECOND];
        synth.render(out);
        for (float f : out) {
            assertEquals(0F, f, 1e-6F);
        }
        assertTrue(synth.isSilent());
    }

    @Test
    void loudnessFollowsTheEngine() {
        double crank = rms(230, 0, false, true, 1);
        double idle = rms(800, 0.08, true, false, 1);
        double cruise = rms(3000, 0.35, true, false, 1);
        double full = rms(5500, 1, true, false, 1);
        double coast = rms(1500, 0, false, false, 1);
        assertTrue(full > 3 * idle, "full " + full + " idle " + idle);
        assertTrue(cruise > idle && full > cruise, "cruise " + cruise);
        assertTrue(crank < 1.5 * idle, "the starter must not be louder than the idling engine: crank " + crank + " idle " + idle);
        assertTrue(coast < cruise, "coasting without combustion is quieter: " + coast);
        assertTrue(full < 0.5, "headroom: " + full);
    }

    @Test
    void sameSeedSameSound() {
        InlineFourSynth a = new InlineFourSynth(42), b = new InlineFourSynth(42);
        a.setTarget(2000, 0.5, true, false);
        b.setTarget(2000, 0.5, true, false);
        float[] x = new float[4096], y = new float[4096];
        a.render(x);
        b.render(y);
        assertArrayEquals(x, y);
    }

    @Test
    void decaysToSilenceAfterShutdown() {
        InlineFourSynth synth = new InlineFourSynth(3);
        synth.setTarget(800, 0.1, true, false);
        synth.render(new float[SECOND]);
        synth.setTarget(0, 0, false, false);
        synth.render(new float[SECOND * 2]);
        assertTrue(synth.isSilent());
        float[] tail = new float[SECOND / 10];
        synth.render(tail);
        for (float f : tail) {
            assertTrue(Math.abs(f) < 1e-3, "tail " + f);
        }
    }
}
