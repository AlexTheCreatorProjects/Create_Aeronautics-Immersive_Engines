package net.alexthecreator.immersive_engines.simulation.audio;

import java.util.Random;

/**
 * Real-time engine sound for a 4-stroke inline-four (petrol or diesel: {@link Voice}), synthesized sample by sample from the crank motion. Pure Java (no
 * Minecraft classes): the client feeds it the synced engine state ({@link #setTarget}) and an audio stream pulls samples
 * ({@link #render}). Nothing is a recording.
 *
 * <h2>Model</h2>
 * <ol>
 *   <li><b>Crank:</b> the crank angle advances with the (smoothed) speed. While the starter cranks, the speed dips at
 *       every compression stroke (the "rur-rur-rur" of a cranking engine); running it is nearly even.</li>
 *   <li><b>Events:</b> one cylinder reaches top dead centre every 180° of crank, firing order 1-3-4-2. A firing cylinder
 *       blows down a pressure pulse whose strength follows the load (cylinder pressure); without combustion (cranking,
 *       coasting, limiter cut) only a weak compression puff is left. Cylinders differ slightly and every cycle varies a
 *       little, which gives the engine its uneven, mechanical character.</li>
 *   <li><b>Pulse:</b> the exhaust valve is open ≈ 120° of crank, so the pulse gets shorter as the engine speeds up,
 *       with a burst of turbulence noise on top.</li>
 *   <li><b>Exhaust:</b> header and tail pipe are feedback delay lines (comb filters: the pipe's acoustic resonances),
 *       followed by a muffler (low-pass), a chamber resonance and DC removal.</li>
 *   <li><b>Extras:</b> intake hiss on the intake strokes, quiet valve-train ticks, and the starter motor (armature hum,
 *       pinion mesh whine and brush noise) whose speed follows the crank through the ring gear.</li>
 *   <li>Diesel clatter: a short band-limited knock after each firing ({@link Voice#knock}).</li>
 *   <li>Soft saturation and an overall gain.</li>
 * </ol>
 * Thread use: {@link #setTarget} from the game thread, {@link #render} from the sound thread (the targets are
 * volatile; all other state belongs to the rendering thread).
 */
public final class InlineFourSynth {
    public static final int SAMPLE_RATE = 44_100;

    private static final double TWO_PI = Math.PI * 2;
    /** Firing order 1-3-4-2: the cylinder index (0-based) reaching TDC at 0°, 180°, 360°, 540°. */
    private static final int[] FIRING_ORDER = {0, 2, 3, 1};
    /** Per-cylinder pulse strength (manufacturing spread). */
    private static final double[] CYLINDER_GAIN = {1.0, 0.92, 1.06, 0.96};
    /** Starter pinion teeth (the ring-gear ratio is in the {@link Voice}). */
    private static final double PINION_TEETH = 9;
    private static final double OUTPUT_GAIN = 0.55;

    /**
     * The character of one engine kind (Prerelease11.1). Pure numbers, so an {@code EngineType} can carry one.
     *
     * @param pulseDegrees     crank degrees an exhaust pulse lasts
     * @param headerMs         header pipe length as a delay (its resonance)
     * @param tailPipeMs       tail pipe delay
     * @param mufflerHz        muffler low-pass corner (lower = deeper, duller)
     * @param chamberHz        muffler chamber resonance (the boom)
     * @param chamberGain      how much boom
     * @param idlePulse        combustion pulse strength at no load (0..1; throttled petrol engines are weak at idle,
     *                         unthrottled diesels are not)
     * @param knock            combustion clatter at every firing (a diesel's hard, sudden pressure rise), loudest at light load
     * @param intakeBase       intake hiss without load
     * @param intakeLoad       extra intake hiss at full load
     * @param crankUnevenness  speed dip at every compression while cranking (higher compression = deeper)
     * @param runUnevenness    the same while running (idle lumpiness)
     * @param compressionPuff  the puff of a compression stroke without combustion
     * @param starterRatio     ring gear : pinion (starter motor speed per crank speed)
     * @param kind             what makes the sound (Prerelease12.5): pistons (everything above), or an electric motor or
     *                         turbine voice (then only the starter values are used)
     */
    public record Voice(double pulseDegrees, double headerMs, double tailPipeMs, double mufflerHz, double chamberHz,
                        double chamberGain, double idlePulse, double knock, double intakeBase, double intakeLoad,
                        double crankUnevenness, double runUnevenness, double compressionPuff, double starterRatio,
                        Kind kind) {
        /** Sound source (Prerelease12.5). */
        public enum Kind {
            PISTON,
            /** Motor tone and inverter whine rising with speed, louder under load. */
            ELECTRIC,
            /** Spool whine, fan buzz and an exhaust roar growing with speed. */
            TURBINE
        }

        /** Petrol inline-four. */
        public static final Voice GASOLINE = new Voice(120, 3.9, 10.7, 1100, 130, 0.35, 0.4, 0, 0.02, 0.06, 0.28, 0.025, 0.16, 12, Kind.PISTON);
        /** Diesel inline-four: clatter, deeper and lumpier, constant intake roar, heavy slow cranking. */
        public static final Voice DIESEL = new Voice(140, 4.6, 13.5, 750, 95, 0.5, 0.65, 1.0, 0.045, 0.015, 0.4, 0.045, 0.24, 10, Kind.PISTON);
        /**
         * Gigantic Marine Diesel (Prerelease12.4): the diesel voice made heavier: longer pulses, bigger pipes, a deeper
         * muffler and chamber with more boom, stronger clatter and compression puffs, lumpier.
         */
        public static final Voice MARINE_DIESEL = new Voice(155, 7.0, 21.0, 480, 62, 0.75, 0.75, 1.2, 0.05, 0.02, 0.45, 0.06, 0.32, 10, Kind.PISTON);
        /** Electric Engine (Prerelease12.5). */
        public static final Voice ELECTRIC = new Voice(140, 4.6, 13.5, 750, 95, 0.5, 0.65, 0, 0.045, 0.015, 0.4, 0.045, 0.24, 10, Kind.ELECTRIC);
        /** Turbofan (Prerelease12.5). */
        public static final Voice TURBINE = new Voice(140, 4.6, 13.5, 750, 95, 0.5, 0.65, 0, 0.045, 0.015, 0.4, 0.045, 0.24, 8, Kind.TURBINE);
    }

    private final Voice voice;

    // ---- targets from the game thread
    private volatile double targetRpm;
    private volatile double targetLoad;
    private volatile boolean firing;
    private volatile boolean cranking;

    // ---- smoothed state (sound thread)
    private double rpm;
    private double load;
    private double starterLevel;
    private double firingLevel;
    private double cycleDeg; // 0..720
    private final Random random;

    // pulse generators (two may overlap at very low speed)
    private final double[] pulseAge = {1, 1};     // 0..1 within the pulse, ≥ 1 = idle
    private final double[] pulseStep = new double[2];
    private final double[] pulseAmp = new double[2];
    private final double[] pulseNoise = new double[2];
    private int nextPulse;

    // exhaust system
    private final DelayComb header;
    private final DelayComb tailPipe;
    private final Biquad muffler;
    private final Biquad chamber;
    private final Biquad knockBand = Biquad.bandPass(2900, 1.6);
    private final Biquad knockBody = Biquad.bandPass(950, 2.5);
    private double knockEnv;
    private final Biquad intakeBand = Biquad.bandPass(1400, 1.2);
    private final Biquad tickBand = Biquad.bandPass(3600, 6);
    private final Biquad meshBand = Biquad.bandPass(1, 4);
    private double dcIn, dcOut;
    private double tickEnv;
    private double motorPhase, meshPhase;

    public InlineFourSynth(long seed) {
        this(seed, Voice.GASOLINE);
    }

    public InlineFourSynth(long seed, Voice voice) {
        this.random = new Random(seed);
        this.voice = voice;
        this.header = new DelayComb(ms(voice.headerMs()), 0.42, 2600);
        this.tailPipe = new DelayComb(ms(voice.tailPipeMs()), 0.33, 1500);
        this.muffler = Biquad.lowPass(voice.mufflerHz(), 0.6);
        this.chamber = Biquad.bandPass(voice.chamberHz(), 2.2);
    }

    /** Game thread: the engine state to follow. {@code load} = combustion torque / peak, 0..1. */
    public void setTarget(double rpm, double load, boolean firing, boolean cranking) {
        this.targetRpm = Math.max(0, rpm);
        this.targetLoad = Math.max(0, Math.min(1, load));
        this.firing = firing;
        this.cranking = cranking;
    }

    /** Whether the synth currently makes (practically) no sound. */
    public boolean isSilent() {
        return rpm < 5 && targetRpm < 5 && starterLevel < 0.01;
    }

    /** Sound thread: renders {@code out.length} samples in [-1, 1]. */
    public void render(float[] out) {
        double goalRpm = targetRpm;
        double goalLoad = targetLoad;
        boolean goalFiring = firing;
        boolean goalCranking = cranking;
        // one-pole smoothing: ≈ 60 ms on speed, ≈ 90 ms on load, ≈ 40 ms on the starter / firing switches
        double kRpm = 1 - Math.exp(-1.0 / (0.06 * SAMPLE_RATE));
        double kLoad = 1 - Math.exp(-1.0 / (0.09 * SAMPLE_RATE));
        double kSwitch = 1 - Math.exp(-1.0 / (0.04 * SAMPLE_RATE));
        for (int i = 0; i < out.length; i++) {
            rpm += (goalRpm - rpm) * kRpm;
            load += (goalLoad - load) * kLoad;
            starterLevel += ((goalCranking ? 1 : 0) - starterLevel) * kSwitch;
            firingLevel += ((goalFiring ? 1 : 0) - firingLevel) * kSwitch;
            out[i] = (float) sample();
        }
    }

    private double sample() {
        if (voice.kind() == Voice.Kind.ELECTRIC) {
            return Math.tanh(electricSample() * 0.5) * OUTPUT_GAIN; // Prerelease12.6: much quieter than a combustion engine
        }
        if (voice.kind() == Voice.Kind.TURBINE) {
            return Math.tanh(turbineSample() * 0.55) * OUTPUT_GAIN;
        }
        // ---- crank motion: compression strokes slow the crank while cranking (strong) and slightly while running
        double compressionPhase = Math.toRadians(cycleDeg) * 4; // 4 compressions per 720°
        double unevenness = voice.crankUnevenness() * starterLevel + voice.runUnevenness() * (1 - starterLevel);
        double instantRpm = rpm * (1 - unevenness * Math.cos(compressionPhase));
        double degPerSample = instantRpm / 60.0 * 360.0 / SAMPLE_RATE;
        double before = cycleDeg;
        cycleDeg += degPerSample;
        if (cycleDeg >= 720) {
            cycleDeg -= 720;
        }
        int slotBefore = (int) (before / 180);
        int slotAfter = (int) (cycleDeg / 180);
        if (slotAfter != slotBefore && rpm > 5) {
            triggerCylinder(FIRING_ORDER[slotAfter % 4], degPerSample);
        }

        // ---- pulses
        double x = 0;
        for (int p = 0; p < 2; p++) {
            if (pulseAge[p] >= 1) {
                continue;
            }
            double u = pulseAge[p];
            double shape = Math.sqrt(u) * (1 - u) * (1 - u) * 2.6; // fast rise, slower blow-down, peak ≈ 1
            double turbulence = random.nextGaussian() * Math.exp(-u * 5) * pulseNoise[p];
            x += pulseAmp[p] * (shape + turbulence);
            pulseAge[p] += pulseStep[p];
        }

        // ---- exhaust system
        double y = header.process(x);
        y = tailPipe.process(y);
        double muffled = muffler.process(y);
        double boom = chamber.process(y) * voice.chamberGain();
        double exhaust = muffled + boom;
        // DC blocker (pressure pulses are all positive)
        double dc = exhaust - dcIn + 0.995 * dcOut;
        dcIn = exhaust;
        dcOut = dc;
        exhaust = dc;

        // ---- intake: hiss on the two intake strokes that are open at any time (louder with throttle / load)
        double intakeOpen = 0.5 + 0.5 * Math.sin(Math.toRadians(cycleDeg) * 4 + 1.0);
        double rpmNorm = Math.min(1.5, rpm / 6000.0);
        double intake = intakeBand.process(random.nextGaussian()) * intakeOpen * (voice.intakeBase() + voice.intakeLoad() * load) * rpmNorm * firingLevel;

        // ---- valve train: a soft tick at every 45° (16 valves / 720°), quiet
        if ((int) (before / 45) != (int) (cycleDeg / 45) && rpm > 50) {
            tickEnv = 1;
        }
        double ticks = tickBand.process(random.nextGaussian() * tickEnv) * 0.05 * Math.min(1, rpm / 2500.0);
        tickEnv *= 0.93;

        // ---- combustion clatter (diesel): a short, hard knock right after each firing
        double knock = 0;
        if (knockEnv > 1e-4) {
            double n = random.nextGaussian() * knockEnv;
            knock = (knockBand.process(n) * 0.9 + knockBody.process(n) * 0.5) * 0.22;
            knockEnv *= 0.965;
        }

        // ---- starter motor (its speed follows the crank through the ring gear)
        double starter = 0;
        if (starterLevel > 0.001) {
            double motorHz = instantRpm * voice.starterRatio() / 60.0;
            motorPhase += TWO_PI * motorHz * 2 / SAMPLE_RATE; // 2-pole armature hum
            meshPhase += TWO_PI * motorHz * PINION_TEETH / SAMPLE_RATE;
            if (motorPhase > TWO_PI) {
                motorPhase -= TWO_PI;
            }
            if (meshPhase > TWO_PI) {
                meshPhase -= TWO_PI;
            }
            meshBand.setBandPass(Math.max(80, motorHz * PINION_TEETH), 4);
            double hum = Math.sin(motorPhase) + 0.35 * Math.sin(2 * motorPhase);
            double mesh = meshBand.process(Math.signum(Math.sin(meshPhase)) + 0.6 * random.nextGaussian());
            double brush = random.nextGaussian() * 0.25;
            starter = starterLevel * (0.035 * hum + 0.06 * mesh + 0.012 * brush);
        }

        double mix = exhaust + intake + ticks + knock + starter;
        return Math.tanh(mix * 1.4) * OUTPUT_GAIN;
    }

    // ------------------------------------------------------------------ electric and turbine voices (Prerelease12.5)

    private double phaseA, phaseB, phaseC;
    private double noiseLow, noiseLow2;
    private final Biquad hissBand = Biquad.bandPass(6500, 1.5);
    private final Biquad rumbleBand = Biquad.bandPass(70, 1.2);

    private double advance(double phase, double hz) {
        phase += TWO_PI * hz / SAMPLE_RATE;
        return phase > TWO_PI ? phase - TWO_PI : phase;
    }

    private static double onePole(double cutoffHz) {
        return 1 - Math.exp(-TWO_PI * Math.min(cutoffHz, SAMPLE_RATE * 0.45) / SAMPLE_RATE);
    }

    /** Electric motor: pole tone and its harmonics, an inverter whine a fifth above, a little hiss and air noise. */
    private double electricSample() {
        double on = firingLevel;
        double speed = Math.min(1, rpm / 300.0);
        double pole = Math.max(30, rpm / 60.0 * 8);
        phaseA = advance(phaseA, pole);
        phaseB = advance(phaseB, pole * 1.5 + 900);
        phaseC = advance(phaseC, 100);
        double drive = 0.25 + 0.75 * load;
        double tone = (Math.sin(phaseA) + 0.35 * Math.sin(2 * phaseA) + 0.15 * Math.sin(3 * phaseA)) * 0.09 * drive * speed;
        double whine = Math.sin(phaseB) * 0.035 * drive * speed;
        double hum = Math.sin(phaseC) * 0.015;
        double hiss = hissBand.process(random.nextGaussian()) * 0.02 * drive;
        noiseLow += (random.nextGaussian() - noiseLow) * onePole(150 + rpm * 0.3);
        double air = noiseLow * 0.25 * Math.min(1, rpm / 6000.0);
        return on * (tone + whine + hum + hiss) + air;
    }

    /** Turbine: compressor whine, fan buzz, combustion rumble and an exhaust roar growing with the square of the speed. */
    private double turbineSample() {
        double n = Math.min(1.2, rpm / 4_000.0); // fan (N1) speed, full power ≈ 4000
        phaseA = advance(phaseA, rpm / 60.0 * 40);  // compressor blades (core spins faster than the fan)
        phaseB = advance(phaseB, rpm / 60.0 * 3.2); // fan, geared down
        double whine = Math.sin(phaseA) * 0.05 * Math.min(1, rpm / 600.0);
        double buzz = (Math.sin(phaseB) + 0.4 * Math.sin(2 * phaseB) + 0.2 * Math.sin(3 * phaseB)) * 0.08 * n;
        noiseLow += (random.nextGaussian() - noiseLow) * onePole(250 + rpm * 0.22);
        noiseLow2 += (noiseLow - noiseLow2) * onePole(180 + rpm * 0.12);
        double roar = noiseLow2 * 3.2 * n * n * (0.45 + 0.55 * load) * (0.3 + 0.7 * firingLevel);
        double rumble = rumbleBand.process(random.nextGaussian()) * 0.35 * firingLevel * (0.3 + 0.7 * load);
        double starterWhine = 0;
        if (starterLevel > 0.001) {
            motorPhase = advance(motorPhase, rpm * voice.starterRatio() / 60.0 * 2);
            starterWhine = starterLevel * 0.04 * Math.sin(motorPhase);
        }
        return whine + buzz + roar + rumble + starterWhine;
    }

    private void triggerCylinder(int cylinder, double degPerSample) {
        double combustion = firingLevel * (voice.idlePulse() + (1 - voice.idlePulse()) * load);
        double compression = voice.compressionPuff(); // air pushed out without combustion (cranking, coasting, limiter cut)
        double amp = Math.max(combustion, compression * (1 - 0.6 * firingLevel));
        amp *= CYLINDER_GAIN[cylinder] * (1 + 0.07 * random.nextGaussian());
        // louder at speed, but less than linearly (more, shorter pulses carry the energy)
        amp *= 0.55 + 0.45 * Math.min(1.5, rpm / 3000.0);
        int p = nextPulse;
        nextPulse = (nextPulse + 1) % 2;
        pulseAge[p] = 0;
        pulseStep[p] = degPerSample / voice.pulseDegrees();
        pulseAmp[p] = amp;
        pulseNoise[p] = 0.25 + 0.35 * firingLevel;
        if (voice.knock() > 0 && firingLevel > 0.5) {
            knockEnv = voice.knock() * firingLevel * (1 - 0.45 * load) * CYLINDER_GAIN[cylinder] * (1 + 0.15 * random.nextGaussian());
        }
    }

    private static int ms(double millis) {
        return (int) Math.round(millis / 1000.0 * SAMPLE_RATE);
    }

    // ------------------------------------------------------------------ DSP building blocks

    /** Feedback comb with a low-pass in the loop: a pipe whose end reflects the pulse back, losing highs each pass. */
    private static final class DelayComb {
        private final double[] line;
        private final double feedback;
        private final double lowPassK;
        private double lowPass;
        private int index;

        DelayComb(int samples, double feedback, double cutoffHz) {
            this.line = new double[Math.max(1, samples)];
            this.feedback = feedback;
            this.lowPassK = 1 - Math.exp(-TWO_PI * cutoffHz / SAMPLE_RATE);
        }

        double process(double in) {
            double delayed = line[index];
            lowPass += (delayed - lowPass) * lowPassK;
            double out = in + feedback * lowPass;
            line[index] = out;
            index = (index + 1) % line.length;
            return out;
        }
    }

    /** RBJ biquad (direct form I). */
    private static final class Biquad {
        private double b0, b1, b2, a1, a2;
        private double x1, x2, y1, y2;

        static Biquad lowPass(double hz, double q) {
            Biquad f = new Biquad();
            double w = TWO_PI * hz / SAMPLE_RATE, alpha = Math.sin(w) / (2 * q), cos = Math.cos(w), a0 = 1 + alpha;
            f.b0 = (1 - cos) / 2 / a0;
            f.b1 = (1 - cos) / a0;
            f.b2 = f.b0;
            f.a1 = -2 * cos / a0;
            f.a2 = (1 - alpha) / a0;
            return f;
        }

        static Biquad bandPass(double hz, double q) {
            Biquad f = new Biquad();
            f.setBandPass(hz, q);
            return f;
        }

        /** Constant 0 dB peak gain band-pass. */
        void setBandPass(double hz, double q) {
            double w = TWO_PI * Math.min(hz, SAMPLE_RATE * 0.45) / SAMPLE_RATE, alpha = Math.sin(w) / (2 * q), a0 = 1 + alpha;
            b0 = alpha / a0;
            b1 = 0;
            b2 = -alpha / a0;
            a1 = -2 * Math.cos(w) / a0;
            a2 = (1 - alpha) / a0;
        }

        double process(double x) {
            double y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2;
            x2 = x1;
            x1 = x;
            y2 = y1;
            y1 = y;
            return y;
        }
    }
}
