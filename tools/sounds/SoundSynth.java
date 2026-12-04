import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Procedural sound synthesis for Create Aeronautics: Immersive Engines. Dev tool, not part of the mod.
 *
 * <pre>
 *   java tools/sounds/SoundSynth.java &lt;output dir&gt;
 * </pre>
 * Writes 48 kHz 16-bit mono WAV files: {@code engine/*.wav} and {@code service/*.wav}. Minecraft needs Ogg Vorbis, so
 * encode them afterwards (e.g. {@code oggenc -q 6 file.wav}) into
 * {@code src/main/resources/assets/create_aeronautics_immersive_engines/sounds/...}.
 *
 * <h2>How the engine sound is made</h2>
 * An engine is mostly heard through its exhaust. A 4-stroke inline-four fires twice per crank revolution (firing
 * frequency = rpm / 60 × 2), in the order 1-3-4-2. Each firing is a pressure pulse (fast rise, exponential decay) plus
 * a burst of noise. Cylinders differ slightly and every cycle varies a little (that "lope" makes it sound mechanical
 * instead of synthetic). The pulses then pass through the exhaust: resonant band-pass filters for the pipe modes and a
 * low-pass for the muffler. Valve-train ticks (short high clicks) and intake hiss are added, and a gentle saturation
 * glues it together.
 *
 * <h2>Seamless loops</h2>
 * A loop is an exact whole number of engine cycles at its base speed. The excitation is built for one loop, then the
 * filter chain processes it three times in a row and the middle copy is kept: the filters are then in their periodic
 * steady state, so the loop's end flows into its start without a click.
 *
 * <p>The game crossfades three firing loops by RPM and pitches each (rpm / base speed, limited to 0.5–2 by Minecraft),
 * see {@code client/EngineSounds}. Base speeds: low 800, mid 2400, high 4800 RPM; coast 2400 RPM.
 */
public class SoundSynth {
    static final int RATE = 48_000;

    public static void main(String[] args) throws IOException {
        File out = new File(args.length > 0 ? args[0] : "build/sounds");
        File engine = new File(out, "engine");
        File service = new File(out, "service");
        engine.mkdirs();
        service.mkdirs();

        write(new File(engine, "low.wav"), normalizeRms(firingLoop(800, 16, 1, 101), -15, -1.5));
        write(new File(engine, "mid.wav"), normalizeRms(firingLoop(2400, 48, 2, 202), -15, -1.5));
        write(new File(engine, "high.wav"), normalizeRms(firingLoop(4800, 96, 3, 303), -15, -1.5));
        write(new File(engine, "coast.wav"), normalizeRms(coastLoop(2400, 48, 404), -19, -3));
        write(new File(engine, "starter.wav"), normalizeRms(starterLoop(505), -16, -2));

        write(new File(engine, "catch.wav"), normalizePeak(engineCatch(606), -1));
        write(new File(engine, "shutdown.wav"), normalizePeak(shutdown(707), -2));
        write(new File(engine, "stall.wav"), normalizePeak(stall(808), -1.5));
        write(new File(engine, "overheat.wav"), normalizePeak(overheat(909), -2));
        write(new File(engine, "seize.wav"), normalizePeak(seize(1010), -1));
        write(new File(service, "oil.wav"), normalizePeak(oilPour(1111), -3));
        write(new File(service, "repair.wav"), normalizePeak(saturate(normalizePeak(ratchet(1212), 0), 3.0), -3));
        System.out.println("Wrote sounds to " + out.getAbsolutePath());
    }

    // =====================================================================================================
    // Engine model: firing events → exhaust
    // =====================================================================================================

    /** Character of one exhaust "voice" (the three layers differ: deeper and lumpier at idle, raspier at speed). */
    record Voice(double pulseDecayMs, double noiseAmount, double noiseDecayMs, double mufflerHz, double[] pipeHz,
                 double[] pipeGain, double pipeQ, double cylinderSpread, double cycleJitter, double tickLevel,
                 double intakeLevel, double drive) {
    }

    static Voice voice(int layer) {
        return switch (layer) {
            case 1 -> new Voice(9.0, 0.30, 7.0, 750, new double[]{70, 140, 260, 520}, new double[]{1.0, 0.7, 0.35, 0.15},
                    3.0, 0.10, 0.06, 0.018, 0.020, 1.6);
            case 2 -> new Voice(5.0, 0.38, 4.5, 1500, new double[]{95, 190, 380, 760, 1400}, new double[]{0.9, 0.8, 0.5, 0.25, 0.12},
                    3.5, 0.07, 0.04, 0.022, 0.045, 1.9);
            default -> new Voice(3.0, 0.50, 3.0, 2600, new double[]{120, 250, 500, 1000, 1900}, new double[]{0.7, 0.8, 0.6, 0.35, 0.2},
                    4.0, 0.05, 0.03, 0.028, 0.08, 2.3);
        };
    }

    /** Fixed per-cylinder strength (firing order 1-3-4-2): real engines are never perfectly balanced. */
    static final double[] CYLINDER = {1.0, 0.92, 1.06, 0.96};

    /** Seamless firing loop: {@code cycles} engine cycles (720° each) at {@code rpm}. */
    static double[] firingLoop(double rpm, int cycles, int layer, long seed) {
        Voice v = voice(layer);
        Random r = new Random(seed);
        int cycleSamples = (int) Math.round(RATE * 120.0 / rpm);
        int n = cycleSamples * cycles;
        double[] pulses = new double[n];
        double[] noise = new double[n];
        double[] ticks = new double[n];
        double firingPeriod = cycleSamples / 4.0;
        for (int c = 0; c < cycles; c++) {
            double cycleGain = 1 + v.cycleJitter() * r.nextGaussian();
            for (int k = 0; k < 4; k++) {
                double t0 = c * cycleSamples + k * firingPeriod + r.nextGaussian() * 0.004 * firingPeriod;
                double amp = CYLINDER[k] * cycleGain * (1 + v.cylinderSpread() * r.nextGaussian() * 0.5);
                addPulse(pulses, t0, amp, v.pulseDecayMs(), true);
                addNoiseBurst(noise, t0, amp * v.noiseAmount(), v.noiseDecayMs(), r, true);
                // valve train: an opening and a closing tick per firing, very short and bright
                addClick(ticks, t0 + firingPeriod * 0.31, v.tickLevel() * (0.7 + 0.3 * r.nextDouble()), r, true);
                addClick(ticks, t0 + firingPeriod * 0.78, v.tickLevel() * 0.6 * (0.7 + 0.3 * r.nextDouble()), r, true);
            }
        }
        return periodicRender(pulses, noise, ticks, rpm, v, r.nextLong());
    }

    /** Exhaust chain over {@code copies} back-to-back copies of the excitation (3 for seamless loops, 1 for one-shots). */
    static double[] exhaust(double[] pulses, double[] noise, double[] ticks, double rpm, Voice v, long seed, int copies) {
        int n = pulses.length * copies;
        double[] p = tile(pulses, copies);
        double[] nz = tile(noise, copies);
        double[] tk = tile(ticks, copies);
        Random r = new Random(seed);

        // Pipe resonances (parallel band-passes) + the direct pulse, then the muffler.
        double[] direct = lowpass(p, v.mufflerHz() * 1.4, 0.7);
        double[] sum = scale(direct, 0.35);
        for (int i = 0; i < v.pipeHz().length; i++) {
            double[] band = bandpass(add(p, scale(nz, 0.6)), v.pipeHz()[i], v.pipeQ());
            sum = add(sum, scale(band, v.pipeGain()[i]));
        }
        double[] hiss = bandpass(nz, v.mufflerHz() * 1.2, 0.8);
        sum = add(sum, scale(hiss, 0.25));
        sum = lowpass(sum, v.mufflerHz(), 0.6);
        sum = lowpass(sum, v.mufflerHz() * 1.8, 0.7);

        // Intake: steady filtered noise, breathing with the firing frequency.
        double firingHz = rpm / 60.0 * 2.0;
        int one = pulses.length; // noise is generated for one copy and repeated, so loops stay periodic
        double[] intakeOne = new double[one];
        for (int i = 0; i < one; i++) {
            double ph = 2 * Math.PI * firingHz * i / RATE;
            intakeOne[i] = r.nextGaussian() * (1 + 0.5 * Math.sin(ph));
        }
        double[] intake = tile(intakeOne, copies);
        intake = bandpass(intake, 900 + rpm * 0.25, 0.7);
        sum = add(sum, scale(intake, v.intakeLevel()));

        // Valve-train ticks with a little metallic ring.
        double[] clicks = add(bandpass(tk, 3200, 2.5), scale(bandpass(tk, 5400, 4), 0.6));
        sum = add(sum, clicks);

        // Glue: gentle saturation, then remove DC/subsonics.
        sum = saturate(normalizePeak(sum, -3), v.drive());
        sum = highpass(sum, 22, 0.7);
        return sum;
    }

    static double[] periodicRender(double[] pulses, double[] noise, double[] ticks, double rpm, Voice v, long seed) {
        int n = pulses.length;
        double[] all = exhaust(pulses, noise, ticks, rpm, v, seed, 3);
        double[] mid = new double[n];
        System.arraycopy(all, n, mid, 0, n);
        return mid;
    }

    /** Coast loop: crank turning without combustion — pumping whoosh, valve train, gear whine. */
    static double[] coastLoop(double rpm, int cycles, long seed) {
        Random r = new Random(seed);
        int cycleSamples = (int) Math.round(RATE * 120.0 / rpm);
        int n = cycleSamples * cycles;
        double firingPeriod = cycleSamples / 4.0;
        double[] pulses = new double[n];
        double[] noise = new double[n];
        double[] ticks = new double[n];
        for (int c = 0; c < cycles; c++) {
            for (int k = 0; k < 4; k++) {
                double t0 = c * cycleSamples + k * firingPeriod;
                // compression/expansion only: a soft, slow pressure swell instead of a bang
                addPulse(pulses, t0, 0.18 * CYLINDER[k], 14, true);
                addNoiseBurst(noise, t0, 0.06, 10, r, true);
                addClick(ticks, t0 + firingPeriod * 0.31, 0.035, r, true);
                addClick(ticks, t0 + firingPeriod * 0.78, 0.025, r, true);
            }
        }
        Voice v = new Voice(14, 0.3, 10, 900, new double[]{80, 160, 320}, new double[]{0.6, 0.4, 0.2}, 2.5, 0, 0, 0, 0.05, 1.2);
        double[] base = periodicRender(pulses, noise, ticks, rpm, v, seed);
        // timing-gear whine (periodic: an integer number of periods per loop)
        double whineHz = rpm / 60.0 * 23; // 23 teeth
        double loopSeconds = (double) n / RATE;
        whineHz = Math.round(whineHz * loopSeconds) / loopSeconds;
        for (int i = 0; i < n; i++) {
            double t = (double) i / RATE;
            base[i] += 0.012 * Math.sin(2 * Math.PI * whineHz * t) + 0.005 * Math.sin(2 * Math.PI * whineHz * 2 * t);
        }
        return base;
    }

    /** Electric starter cranking a cold engine (~220 RPM): motor whine that sags at every compression stroke. */
    static double[] starterLoop(long seed) {
        Random r = new Random(seed);
        double crankRpm = 220;
        int cycleSamples = (int) Math.round(RATE * 120.0 / crankRpm);
        int cycles = 4;
        int n = cycleSamples * cycles;
        int copies = 3;
        double[] motor = new double[n * copies];
        double[] thumps = new double[n];
        double compressionsPerSample = 4.0 / cycleSamples;
        // motor speed sags just before each compression peak and recovers after it. The phase increments are scaled so
        // one loop holds a whole number of whine cycles (no click at the loop point).
        double[] sagAt = new double[n];
        double[] step = new double[n];
        double total = 0;
        for (int j = 0; j < n; j++) {
            double comp = (j * compressionsPerSample) % 1.0;           // 0..1 within a compression
            sagAt[j] = Math.exp(-Math.pow((comp - 0.55) / 0.12, 2));   // load of the compression stroke
            step[j] = 2 * Math.PI * 260 * (1 - 0.18 * sagAt[j]) / RATE; // motor armature whine
            total += step[j];
        }
        double fit = Math.round(total / (2 * Math.PI)) * 2 * Math.PI / total;
        double[] brushNoise = new double[n];
        for (int j = 0; j < n; j++) {
            brushNoise[j] = r.nextGaussian() * 0.12;
        }
        double phase = 0;
        for (int i = 0; i < n * copies; i++) {
            int j = i % n;
            double sag = sagAt[j];
            phase += step[j] * fit;
            double brush = brushNoise[j];
            double tone = Math.sin(phase) + 0.45 * Math.sin(2 * phase + 0.3) + 0.25 * Math.sin(3 * phase + 1.1)
                    + 0.12 * Math.sin(5 * phase);
            motor[i] = (tone * 0.5 + brush) * (0.75 + 0.25 * sag);
        }
        motor = bandpass(motor, 700, 0.5);
        double[] gearOne = new double[n]; // pinion meshing rattle: bright, gritty (periodic per loop)
        double meshHz = Math.round(260 * 9 * n / (double) RATE) * RATE / (double) n;
        for (int i = 0; i < n; i++) {
            gearOne[i] = r.nextGaussian() * (0.5 + 0.5 * Math.sin(2 * Math.PI * meshHz * i / RATE));
        }
        double[] gear = tile(gearOne, copies);
        gear = bandpass(gear, 3500, 1.5);
        for (int c = 0; c < cycles; c++) {
            for (int k = 0; k < 4; k++) {
                double t0 = c * cycleSamples + (k + 0.6) * cycleSamples / 4.0;
                addPulse(thumps, t0, 0.5 * CYLINDER[k], 35, true);
            }
        }
        double[] chuff = lowpass(lowpass(tile(thumps, copies), 160, 0.8), 220, 0.7);
        double[] all = add(add(scale(normalizePeak(motor, -6), 1.0), scale(gear, 0.05)), scale(normalizePeak(chuff, -6), 0.9));
        all = highpass(saturate(all, 1.3), 30, 0.7);
        double[] mid = new double[n];
        System.arraycopy(all, n, mid, 0, n);
        return mid;
    }

    // =====================================================================================================
    // One-shots
    // =====================================================================================================

    /** Renders firing events at an rpm curve (rpm(t) in RPM, misfire chance per event) through a firing voice. */
    static double[] engineRun(double seconds, java.util.function.DoubleUnaryOperator rpmAt,
                              java.util.function.DoubleUnaryOperator gainAt, double misfire, int layer, Random r) {
        Voice v = voice(layer);
        int n = (int) (seconds * RATE);
        double[] pulses = new double[n];
        double[] noise = new double[n];
        double[] ticks = new double[n];
        double t = 0.02;
        int k = 0;
        while (t < seconds) {
            double rpm = Math.max(60, rpmAt.applyAsDouble(t));
            double period = 30.0 / rpm; // seconds between firings
            double g = gainAt.applyAsDouble(t);
            if (g > 0.01 && r.nextDouble() >= misfire) {
                double amp = g * CYLINDER[k % 4] * (1 + 0.12 * r.nextGaussian());
                addPulse(pulses, t * RATE, amp, v.pulseDecayMs() * 1.3, false);
                addNoiseBurst(noise, t * RATE, amp * v.noiseAmount(), v.noiseDecayMs(), r, false);
            }
            addClick(ticks, (t + period * 0.31) * RATE, v.tickLevel() * Math.min(1, rpm / 600), r, false);
            t += period * (1 + 0.03 * r.nextGaussian());
            k++;
        }
        return exhaust(pulses, noise, ticks, 900, v, r.nextLong(), 1);
    }

    static double[] engineCatch(long seed) {
        Random r = new Random(seed);
        double seconds = 1.6;
        // first sputtery firings during cranking, then it catches and flares to ~1400 RPM before settling
        double[] run = engineRun(seconds,
                t -> t < 0.25 ? 260 + 400 * t : t < 0.55 ? 360 + 3500 * (t - 0.25) : 1400 - 900 * Math.min(1, (t - 0.55) / 0.6),
                t -> (t < 0.25 ? 0.55 : t < 0.7 ? 1.0 : 1.0 - 0.75 * Math.min(1, (t - 0.7) / 0.9)),
                0.25, 1, r);
        // misfires only in the first part: re-render the flare part cleanly by mixing a second run
        double[] clean = engineRun(seconds, t -> t < 0.25 ? 300 : 360 + 3000 * Math.min(0.35, t - 0.25),
                t -> t < 0.3 ? 0 : Math.max(0, 0.8 - 0.6 * (t - 0.3)), 0.0, 1, r);
        double[] intake = gasp(seconds, 0.3, 0.35, r); // throttle-body gasp when it catches
        double[] out = add(add(run, scale(clean, 0.6)), scale(intake, 0.25));
        return fade(out, 0.005, 0.25);
    }

    static double[] shutdown(long seed) {
        Random r = new Random(seed);
        double seconds = 1.7;
        double[] run = engineRun(0.9, t -> 800 - 500 * t, t -> Math.max(0, 0.7 - 1.1 * t), 0.35, 1, r);
        double[] out = pad(run, seconds);
        out = add(out, shift(clunk(0.5, 90, 0.9, r), 0.55)); // engine rocks back on its mounts
        out = add(out, shift(scale(hissBurst(0.6, 2500, r), 0.08), 0.6));
        return fade(out, 0.004, 0.3);
    }

    static double[] stall(long seed) {
        Random r = new Random(seed);
        double seconds = 1.5;
        // lugging: the rpm sinks, firings get uneven, a cough, then it dies with a shudder
        double[] run = engineRun(1.0, t -> 650 - 450 * t, t -> t < 0.7 ? 1.0 : Math.max(0, 1.0 - (t - 0.7) * 3), 0.3, 1, r);
        double[] out = pad(run, seconds);
        out = add(out, shift(scale(backfire(r), 0.9), 0.62));
        out = add(out, shift(clunk(0.6, 70, 1.0, r), 0.85));
        return fade(out, 0.004, 0.25);
    }

    static double[] overheat(long seed) {
        Random r = new Random(seed);
        double seconds = 2.6;
        int n = (int) (seconds * RATE);
        double[] steam = new double[n];
        for (int i = 0; i < n; i++) {
            double t = (double) i / RATE;
            double env = Math.min(1, t / 0.15) * Math.exp(-Math.max(0, t - 0.6) / 0.9);
            steam[i] = r.nextGaussian() * env * (1 + 0.25 * Math.sin(2 * Math.PI * 7 * t + r.nextGaussian() * 0.2));
        }
        steam = add(highpass(bandpass(steam, 4200, 0.6), 1500, 0.7), scale(bandpass(steam, 9000, 1.0), 0.5));
        double[] boil = new double[n];
        for (double t = 0.1; t < seconds - 0.2; t += 0.02 + r.nextDouble() * 0.08) {
            addBubble(boil, t, 180 + r.nextDouble() * 260, 0.25 + r.nextDouble() * 0.35, r);
        }
        double[] out = add(scale(steam, 0.9), scale(boil, 0.5));
        out = add(out, shift(ping(1700, 0.35, r), 0.05));   // thermal ping of the hot block
        out = add(out, shift(ping(2300, 0.25, r), 0.9));
        return fade(out, 0.002, 0.5);
    }

    static double[] seize(long seed) {
        Random r = new Random(seed);
        double seconds = 2.2;
        int n = (int) (seconds * RATE);
        double[] out = new double[n];
        // the bang: inharmonic metal partials (a heavy steel part), plus a thud
        double[] partials = {173, 389, 612, 1041, 1563, 2277, 3170};
        double[] decays = {0.9, 0.6, 0.45, 0.3, 0.22, 0.15, 0.1};
        for (int i = 0; i < n; i++) {
            double t = (double) i / RATE;
            double s = 0;
            for (int p = 0; p < partials.length; p++) {
                s += Math.sin(2 * Math.PI * partials[p] * t * (1 - 0.002 * t)) * Math.exp(-t / decays[p]) / (1 + p * 0.4);
            }
            out[i] = s * 0.5;
        }
        out = add(out, clunk(1.2, 55, 1.4, r));
        // grinding: scraping noise whose grain rate falls as the crank is dragged to a halt
        double[] grind = new double[n];
        double t = 0.05;
        while (t < 1.4) {
            double rate = 90 * (1 - t / 1.5);
            addNoiseBurst(grind, t * RATE, 0.6 * (1 - t / 1.5), 6, r, false);
            t += 1.0 / Math.max(8, rate) * (0.7 + 0.6 * r.nextDouble());
        }
        grind = add(bandpass(grind, 1800, 1.2), scale(bandpass(grind, 3400, 2), 0.7));
        out = add(out, scale(grind, 0.8));
        return fade(saturate(normalizePeak(out, -2), 1.4), 0.001, 0.4);
    }

    static double[] oilPour(long seed) {
        Random r = new Random(seed);
        double seconds = 1.8;
        int n = (int) (seconds * RATE);
        double[] flow = new double[n];
        for (int i = 0; i < n; i++) {
            double t = (double) i / RATE;
            double env = Math.min(1, t / 0.1) * Math.min(1, (seconds - t) / 0.3);
            flow[i] = r.nextGaussian() * env;
        }
        flow = lowpass(bandpass(flow, 600, 0.7), 1400, 0.7);
        double[] glug = new double[n];
        for (double t = 0.08; t < seconds - 0.35; t += 0.11 + r.nextDouble() * 0.07) {
            addBubble(glug, t, 140 + r.nextDouble() * 90, 0.9, r);   // the bottle "glugs" as air enters
            if (r.nextDouble() < 0.6) {
                addBubble(glug, t + 0.02 + r.nextDouble() * 0.03, 420 + r.nextDouble() * 400, 0.35, r);
            }
        }
        return fade(add(scale(flow, 0.25), glug), 0.005, 0.3);
    }

    static double[] ratchet(long seed) {
        Random r = new Random(seed);
        double seconds = 1.4;
        int n = (int) (seconds * RATE);
        double[] out = new double[n];
        // two strokes of a ratchet wrench (pawl clicks), then the tool is set down
        double t = 0.03;
        for (int stroke = 0; stroke < 2; stroke++) {
            int clicks = 7 + r.nextInt(3);
            for (int c = 0; c < clicks; c++) {
                double[] click = metalClick(0.7 + 0.3 * r.nextDouble(), r);
                out = add(out, shift(click, t, n));
                t += 0.032 + r.nextDouble() * 0.01;
            }
            t += 0.22;
        }
        out = add(out, shift(clank(r), t + 0.05, n));
        return fade(out, 0.001, 0.15);
    }

    // =====================================================================================================
    // Building blocks
    // =====================================================================================================

    /** Exhaust pressure pulse: fast rise, exponential decay. {@code wrap}: periodic buffer (loops). */
    static void addPulse(double[] buf, double t0, double amp, double decayMs, boolean wrap) {
        double tauRise = 0.35e-3 * RATE;
        double tauDecay = decayMs * 1e-3 * RATE;
        int len = (int) (tauDecay * 7);
        int start = (int) Math.floor(t0);
        double frac = t0 - start;
        for (int i = 0; i < len; i++) {
            double x = i - frac;
            if (x < 0) {
                continue;
            }
            double v = amp * (Math.exp(-x / tauDecay) - Math.exp(-x / tauRise));
            put(buf, start + i, v, wrap);
        }
    }

    static void addNoiseBurst(double[] buf, double t0, double amp, double decayMs, Random r, boolean wrap) {
        double tau = decayMs * 1e-3 * RATE;
        int len = (int) (tau * 6);
        int start = (int) Math.round(t0);
        for (int i = 0; i < len; i++) {
            put(buf, start + i, amp * r.nextGaussian() * Math.exp(-i / tau), wrap);
        }
    }

    static void addClick(double[] buf, double t0, double amp, Random r, boolean wrap) {
        int start = (int) Math.round(t0);
        int len = (int) (0.0012 * RATE);
        for (int i = 0; i < len; i++) {
            put(buf, start + i, amp * r.nextGaussian() * Math.exp(-i / (0.00025 * RATE)), wrap);
        }
    }

    /** A bubble: a sine whose pitch rises as it closes, with a fast decay (Minnaert resonance). */
    static void addBubble(double[] buf, double t0, double hz, double amp, Random r) {
        int start = (int) (t0 * RATE);
        double tau = (0.02 + 0.03 * r.nextDouble()) * RATE * (300 / Math.max(150, hz));
        double ph = 0;
        for (int i = 0; i < tau * 6 && start + i < buf.length; i++) {
            double f = hz * (1 + 1.6 * i / (tau * 6));
            ph += 2 * Math.PI * f / RATE;
            double attack = Math.min(1, i / (0.002 * RATE));
            buf[start + i] += amp * Math.sin(ph) * Math.exp(-i / tau) * attack;
        }
    }

    static void put(double[] buf, int i, double v, boolean wrap) {
        if (wrap) {
            buf[Math.floorMod(i, buf.length)] += v;
        } else if (i >= 0 && i < buf.length) {
            buf[i] += v;
        }
    }

    static double[] clunk(double amp, double hz, double seconds, Random r) {
        int n = (int) (seconds * RATE);
        double[] out = new double[n];
        for (int i = 0; i < n; i++) {
            double t = (double) i / RATE;
            double body = Math.sin(2 * Math.PI * hz * t * (1 - 0.15 * t)) * Math.exp(-t / 0.12);
            double knock = r.nextGaussian() * Math.exp(-t / 0.008);
            out[i] = amp * (body + 0.5 * knock);
        }
        return lowpass(out, 900, 0.7);
    }

    static double[] backfire(Random r) {
        int n = (int) (0.4 * RATE);
        double[] out = new double[n];
        for (int i = 0; i < n; i++) {
            double t = (double) i / RATE;
            out[i] = r.nextGaussian() * Math.exp(-t / 0.018) + 1.5 * Math.sin(2 * Math.PI * 85 * t) * Math.exp(-t / 0.05);
        }
        return add(lowpass(out, 1200, 0.7), scale(bandpass(out, 180, 2), 0.8));
    }

    static double[] gasp(double seconds, double at, double length, Random r) {
        int n = (int) (seconds * RATE);
        double[] out = new double[n];
        for (int i = 0; i < n; i++) {
            double t = (double) i / RATE - at;
            if (t < 0 || t > length) {
                continue;
            }
            out[i] = r.nextGaussian() * Math.sin(Math.PI * t / length);
        }
        return bandpass(out, 1100, 0.8);
    }

    static double[] hissBurst(double seconds, double hz, Random r) {
        int n = (int) (seconds * RATE);
        double[] out = new double[n];
        for (int i = 0; i < n; i++) {
            double t = (double) i / RATE;
            out[i] = r.nextGaussian() * Math.exp(-t / (seconds / 3));
        }
        return bandpass(out, hz, 0.8);
    }

    static double[] ping(double hz, double amp, Random r) {
        int n = (int) (0.6 * RATE);
        double[] out = new double[n];
        for (int i = 0; i < n; i++) {
            double t = (double) i / RATE;
            out[i] = amp * (Math.sin(2 * Math.PI * hz * t) + 0.4 * Math.sin(2 * Math.PI * hz * 2.76 * t)) * Math.exp(-t / 0.12)
                    * Math.min(1, t / 0.0005);
        }
        return out;
    }

    static double[] metalClick(double amp, Random r) {
        int n = (int) (0.05 * RATE);
        double[] out = new double[n];
        for (int i = 0; i < n; i++) {
            double t = (double) i / RATE;
            out[i] = amp * (r.nextGaussian() * Math.exp(-t / 0.0007)
                    + 0.35 * Math.sin(2 * Math.PI * 4100 * t) * Math.exp(-t / 0.006)
                    + 0.2 * Math.sin(2 * Math.PI * 6900 * t) * Math.exp(-t / 0.004));
        }
        return highpass(out, 1200, 0.7);
    }

    static double[] clank(Random r) {
        int n = (int) (0.5 * RATE);
        double[] out = new double[n];
        double[] f = {520, 1230, 1870, 2950};
        for (int i = 0; i < n; i++) {
            double t = (double) i / RATE;
            double s = r.nextGaussian() * Math.exp(-t / 0.002);
            for (int p = 0; p < f.length; p++) {
                s += 0.4 * Math.sin(2 * Math.PI * f[p] * t) * Math.exp(-t / (0.09 / (p + 1)));
            }
            out[i] = 0.7 * s;
        }
        return out;
    }

    // ----- RBJ biquads (one pass over the whole buffer) -----

    static double[] biquad(double[] x, double b0, double b1, double b2, double a0, double a1, double a2) {
        double[] y = new double[x.length];
        double x1 = 0, x2 = 0, y1 = 0, y2 = 0;
        b0 /= a0; b1 /= a0; b2 /= a0; a1 /= a0; a2 /= a0;
        for (int i = 0; i < x.length; i++) {
            double v = b0 * x[i] + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2;
            x2 = x1; x1 = x[i]; y2 = y1; y1 = v;
            y[i] = v;
        }
        return y;
    }

    static double[] lowpass(double[] x, double hz, double q) {
        double w = 2 * Math.PI * Math.min(hz, RATE * 0.45) / RATE, c = Math.cos(w), a = Math.sin(w) / (2 * q);
        return biquad(x, (1 - c) / 2, 1 - c, (1 - c) / 2, 1 + a, -2 * c, 1 - a);
    }

    static double[] highpass(double[] x, double hz, double q) {
        double w = 2 * Math.PI * hz / RATE, c = Math.cos(w), a = Math.sin(w) / (2 * q);
        return biquad(x, (1 + c) / 2, -(1 + c), (1 + c) / 2, 1 + a, -2 * c, 1 - a);
    }

    /** Band-pass with 0 dB peak gain. */
    static double[] bandpass(double[] x, double hz, double q) {
        double w = 2 * Math.PI * Math.min(hz, RATE * 0.45) / RATE, c = Math.cos(w), a = Math.sin(w) / (2 * q);
        return biquad(x, a, 0, -a, 1 + a, -2 * c, 1 - a);
    }

    // ----- buffer utilities -----

    static double[] tile(double[] x, int copies) {
        double[] y = new double[x.length * copies];
        for (int c = 0; c < copies; c++) {
            System.arraycopy(x, 0, y, c * x.length, x.length);
        }
        return y;
    }

    static double[] add(double[] a, double[] b) {
        double[] y = new double[Math.max(a.length, b.length)];
        for (int i = 0; i < y.length; i++) {
            y[i] = (i < a.length ? a[i] : 0) + (i < b.length ? b[i] : 0);
        }
        return y;
    }

    static double[] scale(double[] a, double k) {
        double[] y = new double[a.length];
        for (int i = 0; i < a.length; i++) {
            y[i] = a[i] * k;
        }
        return y;
    }

    static double[] pad(double[] a, double seconds) {
        double[] y = new double[Math.max(a.length, (int) (seconds * RATE))];
        System.arraycopy(a, 0, y, 0, a.length);
        return y;
    }

    static double[] shift(double[] a, double seconds) {
        int off = (int) (seconds * RATE);
        double[] y = new double[a.length + off];
        System.arraycopy(a, 0, y, off, a.length);
        return y;
    }

    static double[] shift(double[] a, double seconds, int length) {
        int off = (int) (seconds * RATE);
        double[] y = new double[length];
        for (int i = 0; i < a.length && off + i < length; i++) {
            y[off + i] = a[i];
        }
        return y;
    }

    static double[] saturate(double[] a, double drive) {
        double[] y = new double[a.length];
        double norm = Math.tanh(drive);
        for (int i = 0; i < a.length; i++) {
            y[i] = Math.tanh(a[i] * drive) / norm;
        }
        return y;
    }

    static double[] fade(double[] a, double inSeconds, double outSeconds) {
        double[] y = a.clone();
        int in = (int) (inSeconds * RATE), out = (int) (outSeconds * RATE);
        for (int i = 0; i < in && i < y.length; i++) {
            y[i] *= (double) i / in;
        }
        for (int i = 0; i < out && i < y.length; i++) {
            y[y.length - 1 - i] *= (double) i / out;
        }
        return y;
    }

    static double peak(double[] a) {
        double p = 0;
        for (double v : a) {
            p = Math.max(p, Math.abs(v));
        }
        return p;
    }

    static double rms(double[] a) {
        double s = 0;
        for (double v : a) {
            s += v * v;
        }
        return Math.sqrt(s / Math.max(1, a.length));
    }

    static double[] normalizePeak(double[] a, double peakDb) {
        double p = peak(a);
        return p == 0 ? a : scale(a, Math.pow(10, peakDb / 20) / p);
    }

    /** Loudness match of the loops: RMS target, then a peak ceiling (soft-limited, never hard-clipped). */
    static double[] normalizeRms(double[] a, double rmsDb, double peakDb) {
        double[] y = scale(a, Math.pow(10, rmsDb / 20) / Math.max(1e-9, rms(a)));
        double ceiling = Math.pow(10, peakDb / 20);
        if (peak(y) > ceiling) {
            for (int i = 0; i < y.length; i++) {
                y[i] = ceiling * Math.tanh(y[i] / ceiling);
            }
        }
        return y;
    }

    static void write(File file, double[] samples) throws IOException {
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        for (double s : samples) {
            int v = (int) Math.round(Math.max(-1, Math.min(1, s)) * 32767);
            data.write(v & 0xFF);
            data.write((v >> 8) & 0xFF);
        }
        byte[] pcm = data.toByteArray();
        try (DataOutputStream out = new DataOutputStream(new FileOutputStream(file))) {
            out.writeBytes("RIFF");
            out.writeInt(Integer.reverseBytes(36 + pcm.length));
            out.writeBytes("WAVEfmt ");
            out.writeInt(Integer.reverseBytes(16));
            out.writeShort(Short.reverseBytes((short) 1));
            out.writeShort(Short.reverseBytes((short) 1));
            out.writeInt(Integer.reverseBytes(RATE));
            out.writeInt(Integer.reverseBytes(RATE * 2));
            out.writeShort(Short.reverseBytes((short) 2));
            out.writeShort(Short.reverseBytes((short) 16));
            out.writeBytes("data");
            out.writeInt(Integer.reverseBytes(pcm.length));
            out.write(pcm);
        }
        System.out.printf("%-14s %6.2f s  peak %5.1f dBFS  rms %5.1f dBFS%n", file.getName(), samples.length / (double) RATE,
                20 * Math.log10(Math.max(1e-9, peak(samples))), 20 * Math.log10(Math.max(1e-9, rms(samples))));
    }
}
