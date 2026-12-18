package net.alexthecreator.immersive_engines.simulation.gearbox;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Pure gearbox mathematics (unit-tested). Rotation direction is not modelled, so every quantity is a magnitude.
 *
 * <h2>Convention</h2>
 * <b>Ratio r = output speed / input speed</b> (r &gt; 1 = overdrive/speeds up, r &lt; 1 = reduction). For a gear pair
 * r = driver teeth / driven teeth. Units: RPM (IE-RPM), NÂ·m, W.
 * <ul>
 *   <li>speed: n_out = r Â· n_in</li>
 *   <li>torque: Ï_out = (Ï_in â Ï_loss) / r</li>
 *   <li>power: P_out = P_in â P_loss, with P_loss = Ï_loss Â· Ï_in â¥ 0</li>
 * </ul>
 * Input and output are <b>separate drivetrain networks</b> joined by the gearbox's built-in clutch (below), so
 * changing the ratio never rebuilds a network or redistributes momentum. {@link #lossTorqueNm} is a resisting torque
 * on the input shaft.
 *
 * <h2>Built-in clutch: centrifugal, with freewheel</h2>
 * Each tick the gearbox computes one torque Ï_out on the output (and rÂ·Ï_out resisting on the input):
 * <ul>
 *   <li><b>Freewheel:</b> it only ever drives the output. If the output turns faster than r Â· input (engine slowing
 *       down or stopped, ratio lowered), Ï = 0 and the sides spin independently: a propeller coasts on its own and never
 *       keeps the engine turning.</li>
 *   <li><b>Centrifugal capacity:</b> at most {@link #clutchCapacityNm} on the input â 0 below
 *       {@value #CLUTCH_ENGAGE_RPM} input RPM, rising linearly to {@value #CLUTCH_RATED_NM} NÂ·m at
 *       {@value #CLUTCH_FULL_RPM}. An idling engine is not stalled by a heavy load; while the clutch slips the engine
 *       speeds the load up gradually.</li>
 *   <li><b>Speed governor:</b> if r Â· n_in exceeds the limit ({@link #guardRpm}: target for the CVT,
 *       {@link #OVERSPEED_GUARD} Ã target for the mechanical gearbox), the clutch slips just enough to hold the output
 *       at the limit (load feed-forward + proportional correction) instead of switching off and on.</li>
 *   <li><b>Heat:</b> slip power heats the clutch ({@link #CLUTCH_HEAT_LIMIT_J}, cooling {@link #CLUTCH_COOLING_W} W
 *       + {@link #CLUTCH_COOLING_PER_SECOND} of the heat per second). Overheated, it <b>seizes</b>: it grips with
 *       {@link #CLUTCH_SEIZED_NM} N·m at any speed and no longer governs, so an overload drags the engine down and can
 *       stall it, until the clutch has cooled to {@link #CLUTCH_RELEASE_FRACTION} of the limit. A slipping clutch
 *       protects the engine only for a while.</li>
 *   <li><b>Lock:</b> below capacity, the torque that keeps both sides at n_out = r Â· n_in ({@link #couplingTorqueOutNm}),
 *       from the other torques acting on each side (estimated from last tick) plus a correction of half the slip per tick.</li>
 * </ul>
 * Slip dissipates power (Ï_out Â· (rÂ·Ï_in â Ï_out) â¥ 0); the clutch never creates any.
 *
 * <h2>Loss model (choice and limits)</h2>
 * Per <i>meshing</i> stage a speed-dependent spin loss Ï = {@value #SPIN_LOSS_NM} NÂ·m + {@value #SPIN_LOSS_NM_PER_KRPM}
 * NÂ·m per 1000 input RPM (bearing drag + oil churning). A locked (direct) stage meshes no teeth and loses nothing. At
 * the I4's full-load speed (â 5250 RPM) that is â 0.7 kW per stage, â 1.2 % of its â 60 kW. Real mesh friction also
 * grows with transmitted torque; that part is <b>not</b> modelled because the rigid-group solver does not know which
 * members are downstream of a gearbox (the loss is the same at no load and full load). The loss is applied on the
 * input side, so it always removes power.
 *
 * <h2>Mechanical gearbox: compound two-stage selection</h2>
 * Two stages in series, each choosing one of {@link #STAGE_PAIRS} (or direct drive). The compound ratio set is the
 * de-duplicated products, built once ({@link #COMPOUND_RATIOS}); selection is a scan of that list (tens of entries),
 * so compound gearing is not computationally expensive. The best ratio minimises |ln(r / r_desired)|, ties going to
 * fewer meshing stages (less loss). A shift needs an improvement of more than {@link #SHIFT_HYSTERESIS} (log units)
 * and at least {@link #SHIFT_DWELL_TICKS} since the previous shift (no hunting when engine speed reacts to the shift).
 *
 * <h2>Advanced gearbox: CVT</h2>
 * Continuous ratio in [{@link #CVT_MIN_RATIO}, {@link #CVT_MAX_RATIO}], moved towards the desired ratio by at most
 * {@link #CVT_MAX_STEP} (log units) every {@link #CVT_UPDATE_TICKS} tick(s), deadband {@link #CVT_DEADBAND}. Loss equal to one
 * meshing stage (no extra operating loss; its only penalty is the crafting cost).
 *
 * <h2>Edge cases</h2>
 * <ul>
 *   <li>Target clamped to [0, {@link #MAX_TARGET_RPM}]. <b>Target 0 = neutral</b>: the clutch never drives (the
 *       limit is 0); the lowest ratio is selected.</li>
 *   <li>Governor: the mechanical gearbox's closest ratio is well within its limit, so there it only acts in transients
 *       (engine revving faster than the ratio follows) and protects e.g. propellers.</li>
 *   <li>Unreachable target: the closest end of the ratio range is used (saturation). If that is still too fast (CVT
 *       at 0.25 with a fast engine), the governor holds the target by slipping; the slip shows as clutch loss.</li>
 *   <li>Input below {@link #MIN_INPUT_RPM} (stopped/idle drivetrain): the current ratio is held, nothing shifts.</li>
 *   <li>Zero input: the clutch is open (below its engagement speed), the output freewheels.</li>
 * </ul>
 */
public final class GearboxMath {
    public static final double MIN_INPUT_RPM = 50;
    public static final int MAX_TARGET_RPM = 10_000;

    public static final double SPIN_LOSS_NM = 0.5;
    public static final double SPIN_LOSS_NM_PER_KRPM = 0.15;

    /** Minimum improvement in |ln(r/desired)| for a shift (â 4 %). */
    public static final double SHIFT_HYSTERESIS = 0.04;
    public static final int SHIFT_DWELL_TICKS = 20;

    public static final double CLUTCH_ENGAGE_RPM = 1000;
    public static final double CLUTCH_FULL_RPM = 2500;
    public static final double CLUTCH_RATED_NM = 250;
    /** Clutch heat (see {@link ClutchCoupling}): slip energy that seizes the clutch, J. */
    public static final double CLUTCH_HEAT_LIMIT_J = 200_000;
    /**
     * Cooling: constant part, W, plus {@link #CLUTCH_COOLING_PER_SECOND} of the stored heat per second. The heat settles
     * where slip power = cooling, i.e. at (P − {@link #CLUTCH_COOLING_W}) / rate: that must lie well above the limit for
     * a clutch slipping at its capacity behind an engine (Prerelease1: with 3 kW + 2 %/s, 8.4 kW of slip stalled at 90 %).
     */
    public static final double CLUTCH_COOLING_W = 1500;
    public static final double CLUTCH_COOLING_PER_SECOND = 0.005;
    /** A seized clutch frees itself once it has cooled to this fraction of the limit. */
    public static final double CLUTCH_RELEASE_FRACTION = 0.4;
    /** A seized clutch transmits up to this (input side) at any speed: in practice rigid, so the load reaches the engine. */
    public static final double CLUTCH_SEIZED_NM = 2000;
    /** Fraction of the current slip removed per tick by the lock torque. */
    public static final double LOCK_GAIN = 0.5;
    /** Output overrun (RPM) treated as "locked" rather than freewheeling (numerical tolerance). */
    public static final double FREEWHEEL_TOLERANCE_RPM = 0.5;

    public static final double CVT_MIN_RATIO = 0.25;
    public static final double CVT_MAX_RATIO = 4.0;
    /** Per update, log units: â 2.7Ã per second. Ratio changes are cheap (no network rebuild), so it updates every tick. */
    public static final double CVT_MAX_STEP = 0.05;
    public static final double CVT_DEADBAND = 0.005;
    public static final int CVT_UPDATE_TICKS = 1;
    /**
     * Shift points on the input (engine) speed, like an automatic gearbox with kickdown (Prerelease10.5): the ratio only goes
     * up while the input turns at least the upshift speed; below the downshift speed it goes down to the ratio that would
     * put the input back at that speed for the current output speed. Both scale with the power demand of the engines on the
     * input (their throttle, {@link net.alexthecreator.immersive_engines.simulation.drivetrain.RotatingMember#powerDemand}):
     * at full throttle near the I4's power band, at part throttle low (a cruising engine is slow on purpose). Without an
     * engine on the input (a gearbox behind another gearbox, a creative source) there are no shift points.
     * Without them the ratio went straight to target / input: at idle with a high target that is the top overdrive, the
     * engines then bogged at about 2200 RPM against the reflected load, and the centrifugal clutch slipped at ~20 kW until
     * it seized (2 I4 + large propeller).
     */
    public static final double UPSHIFT_RPM_IDLE = 2000;
    public static final double UPSHIFT_RPM_FULL = 5500;
    public static final double DOWNSHIFT_RPM_IDLE = 1500;
    public static final double DOWNSHIFT_RPM_FULL = 4500;
    /** Upshift speed for a power demand 0..1 ({@code NaN}: no engine on the input, 0 = no shift point). */
    public static double upshiftRpm(double demand) {
        return upshiftRpm(demand, ClutchMode.STANDARD);
    }

    /** As above, scaled for the clutch mode ({@link ClutchMode#shiftScale}). */
    public static double upshiftRpm(double demand, ClutchMode mode) {
        return shiftRpm(demand, UPSHIFT_RPM_IDLE, UPSHIFT_RPM_FULL) * mode.shiftScale();
    }

    /** Downshift speed for a power demand 0..1 ({@code NaN}: no engine on the input, 0 = no shift point). */
    public static double downshiftRpm(double demand) {
        return downshiftRpm(demand, ClutchMode.STANDARD);
    }

    /** As above, scaled for the clutch mode ({@link ClutchMode#shiftScale}). */
    public static double downshiftRpm(double demand, ClutchMode mode) {
        return shiftRpm(demand, DOWNSHIFT_RPM_IDLE, DOWNSHIFT_RPM_FULL) * mode.shiftScale();
    }

    private static double shiftRpm(double demand, double idle, double full) {
        if (Double.isNaN(demand)) {
            return 0;
        }
        double d = Math.max(0, Math.min(1, demand));
        return idle + (full - idle) * d;
    }

    /** Upshifts load the clutch (input side) to at most this fraction of {@link #CLUTCH_RATED_NM} at the current output torque. */
    public static final double UPSHIFT_CLUTCH_LOAD = 0.8;

    /** Mechanical gearbox: the clutch holds the output at most at this multiple of the target (see {@link #guardRpm}). */
    public static final double OVERSPEED_GUARD = 1.2;

    private GearboxMath() {
    }

    /** A gear pair: ratio = driver / driven. {@link #DIRECT} is a locked stage (no teeth in mesh). */
    public record GearPair(int driverTeeth, int drivenTeeth) {
        public double ratio() {
            return (double) driverTeeth / drivenTeeth;
        }

        public boolean isDirect() {
            return this == DIRECT;
        }

        public String label() {
            return isDirect() ? "direct" : driverTeeth + ":" + drivenTeeth;
        }
    }

    public static final GearPair DIRECT = new GearPair(1, 1);

    /** Choices per stage, index = stage selector value. 1/3 â¦ 3, incl. direct drive. */
    public static final List<GearPair> STAGE_PAIRS = List.of(
            new GearPair(16, 48), new GearPair(20, 40), new GearPair(24, 36), new GearPair(28, 35),
            DIRECT,
            new GearPair(35, 28), new GearPair(36, 24), new GearPair(40, 20), new GearPair(48, 16));

    /** One selectable compound ratio: stage indices into {@link #STAGE_PAIRS}. */
    public record CompoundRatio(int stage1, int stage2, double ratio, int meshingStages) {
        public GearPair first() {
            return STAGE_PAIRS.get(stage1);
        }

        public GearPair second() {
            return STAGE_PAIRS.get(stage2);
        }
    }

    /** Every distinct compound ratio, ascending. Built once. */
    public static final List<CompoundRatio> COMPOUND_RATIOS = buildCompoundRatios();

    private static List<CompoundRatio> buildCompoundRatios() {
        List<CompoundRatio> all = new ArrayList<>();
        for (int a = 0; a < STAGE_PAIRS.size(); a++) {
            for (int b = 0; b < STAGE_PAIRS.size(); b++) {
                GearPair pa = STAGE_PAIRS.get(a);
                GearPair pb = STAGE_PAIRS.get(b);
                int meshes = (pa.isDirect() ? 0 : 1) + (pb.isDirect() ? 0 : 1);
                all.add(new CompoundRatio(a, b, pa.ratio() * pb.ratio(), meshes));
            }
        }
        // Prefer fewer meshes, then the lower first-stage index, so the kept representative is deterministic.
        all.sort(Comparator.comparingDouble(CompoundRatio::ratio)
                .thenComparingInt(CompoundRatio::meshingStages)
                .thenComparingInt(CompoundRatio::stage1));
        List<CompoundRatio> distinct = new ArrayList<>();
        for (CompoundRatio r : all) {
            if (distinct.isEmpty() || !sameRatio(distinct.get(distinct.size() - 1).ratio(), r.ratio())) {
                distinct.add(r);
            }
        }
        return List.copyOf(distinct);
    }

    private static boolean sameRatio(double a, double b) {
        return Math.abs(a - b) <= 1e-9 * Math.max(a, b);
    }

    /** Index of the 1:1 (both stages direct) ratio. */
    public static int directIndex() {
        for (int i = 0; i < COMPOUND_RATIOS.size(); i++) {
            if (COMPOUND_RATIOS.get(i).meshingStages() == 0) {
                return i;
            }
        }
        throw new IllegalStateException("no direct ratio");
    }

    public static int clampTarget(int targetRpm) {
        return Math.max(0, Math.min(MAX_TARGET_RPM, targetRpm));
    }

    /**
     * Best compound ratio for the target, ignoring hysteresis. Returns {@code -1} when the input is too slow to decide.
     */
    public static int bestCompoundIndex(double inputRpm, int targetRpm) {
        if (!(inputRpm >= MIN_INPUT_RPM)) {
            return -1;
        }
        int target = clampTarget(targetRpm);
        if (target == 0) {
            return 0;
        }
        double desired = target / inputRpm;
        int best = 0;
        double bestError = Double.MAX_VALUE;
        for (int i = 0; i < COMPOUND_RATIOS.size(); i++) {
            CompoundRatio r = COMPOUND_RATIOS.get(i);
            double error = Math.abs(Math.log(r.ratio() / desired));
            boolean better = error < bestError - 1e-12
                    || (Math.abs(error - bestError) <= 1e-12 && r.meshingStages() < COMPOUND_RATIOS.get(best).meshingStages());
            if (better) {
                best = i;
                bestError = error;
            }
        }
        return best;
    }

    /**
     * Ratio the gearbox aims for: target / input, limited by the shift points: with a slipping clutch at most output /
     * input; upshifts only above {@link #upshiftRpm} and at most to output / {@link #downshiftRpm}; below
     * {@link #downshiftRpm} at most output / {@link #downshiftRpm} (a lugging engine gets a lower gear; at
     * standstill the lowest). Target 0 = the lowest ratio. Always &gt; 0. Input below {@link #MIN_INPUT_RPM}:
     * the current ratio.
     */
    public static double desiredRatio(double currentRatio, double inputRpm, double outputRpm, double outputTorqueNm, double demand,
                                      int targetRpm) {
        return desiredRatio(currentRatio, inputRpm, outputRpm, outputTorqueNm, demand, targetRpm, ClutchMode.STANDARD);
    }

    /** As above for a clutch mode (its capacity and shift points). */
    public static double desiredRatio(double currentRatio, double inputRpm, double outputRpm, double outputTorqueNm, double demand,
                                      int targetRpm, ClutchMode mode) {
        double up = upshiftRpm(demand, mode);
        double down = downshiftRpm(demand, mode);
        if (!(inputRpm >= MIN_INPUT_RPM)) {
            return currentRatio;
        }
        int target = clampTarget(targetRpm);
        double output = Math.max(0, outputRpm);
        double desired = target == 0 ? MIN_DESIRED_RATIO : target / inputRpm;
        if (isClutchSaturated(currentRatio, inputRpm, output, outputTorqueNm, mode)) {
            // Clutch slipping (output behind the gears: standstill, overload, governing): the ratio the output turns at, so
            // it can lock instead of turning engine power into clutch heat.
            desired = Math.min(desired, output / inputRpm);
        }
        if (desired > currentRatio) {
            // Upshift only with the engine above the upshift speed, and only so far that afterwards (locked: input =
            // output / ratio) it still turns above the downshift speed and the clutch carries at most
            // UPSHIFT_CLUTCH_LOAD of its rating. Input torque = r × output torque, and the output torque is assumed to grow with
            // the square of its speed (propellers; at a held engine speed the output speed grows with r): r³ · T / r0² ≤ limit.
            // Without that a big upshift (0.83 → 1.6) slipped at the clutch's capacity, shifted back and repeated until seized.
            double limit = Math.min(down > 0 ? output / down : Double.MAX_VALUE,
                    outputTorqueNm > 0 ? Math.cbrt(UPSHIFT_CLUTCH_LOAD * mode.ratedNm() * currentRatio * currentRatio / outputTorqueNm)
                            : Double.MAX_VALUE);
            desired = inputRpm < up ? currentRatio : Math.min(desired, Math.max(currentRatio, limit));
        }
        if (inputRpm < down) {
            desired = Math.min(desired, output / down);
        }
        return Math.max(MIN_DESIRED_RATIO, desired);
    }

    /**
     * Whether the clutch slips because it cannot carry more (open below its engagement speed, or transmitting its full
     * centrifugal capacity) while the output lags behind ratio × input. Judged by the torque, not by the speeds alone: right
     * after a ratio step the output always lags for a moment (a speed test made the CVT step back and forth: flicker).
     */
    public static boolean isClutchSaturated(double ratio, double inputRpm, double outputRpm, double outputTorqueNm) {
        return isClutchSaturated(ratio, inputRpm, outputRpm, outputTorqueNm, ClutchMode.STANDARD);
    }

    /** As above for a clutch mode. */
    public static boolean isClutchSaturated(double ratio, double inputRpm, double outputRpm, double outputTorqueNm, ClutchMode mode) {
        if (!(ratio * inputRpm - Math.max(0, outputRpm) > 1)) {
            return false;
        }
        double capacity = mode.capacityNm(inputRpm);
        return capacity <= 0 || ratio * Math.max(0, outputTorqueNm) >= SATURATED_LOAD * capacity;
    }

    /** Fraction of the clutch capacity that counts as saturated ({@link #isClutchSaturated}). */
    public static final double SATURATED_LOAD = 0.98;

    /** Floor for {@link #desiredRatio} (keeps the log distance finite; selects the lowest ratio). */
    private static final double MIN_DESIRED_RATIO = 1e-6;

    /** Nearest compound ratio to {@code desired}, ties to fewer meshing stages. */
    private static int nearestCompoundIndex(double desired) {
        int best = 0;
        double bestError = Double.MAX_VALUE;
        for (int i = 0; i < COMPOUND_RATIOS.size(); i++) {
            CompoundRatio r = COMPOUND_RATIOS.get(i);
            double error = Math.abs(Math.log(r.ratio() / desired));
            boolean better = error < bestError - 1e-12
                    || (Math.abs(error - bestError) <= 1e-12 && r.meshingStages() < COMPOUND_RATIOS.get(best).meshingStages());
            if (better) {
                best = i;
                bestError = error;
            }
        }
        return best;
    }

    /**
     * Shift decision of the mechanical gearbox with shift points ({@link #desiredRatio}) and hysteresis (dwell time is
     * handled by the caller): returns the new index, possibly {@code currentIndex}.
     */
    public static int selectCompoundIndex(double inputRpm, double outputRpm, double outputTorqueNm, double demand, int targetRpm,
                                          int currentIndex) {
        return selectCompoundIndex(inputRpm, outputRpm, outputTorqueNm, demand, targetRpm, currentIndex, ClutchMode.STANDARD);
    }

    /** As above for a clutch mode. */
    public static int selectCompoundIndex(double inputRpm, double outputRpm, double outputTorqueNm, double demand, int targetRpm,
                                          int currentIndex, ClutchMode mode) {
        if (!(inputRpm >= MIN_INPUT_RPM)) {
            return currentIndex;
        }
        double desired = desiredRatio(COMPOUND_RATIOS.get(currentIndex).ratio(), inputRpm, outputRpm, outputTorqueNm, demand, targetRpm, mode);
        double current = COMPOUND_RATIOS.get(currentIndex).ratio();
        if (desired < current && (inputRpm < downshiftRpm(demand, mode) || isClutchSaturated(current, inputRpm, outputRpm, outputTorqueNm, mode))) {
            // Forced downshift (lugging engine or slipping clutch): the next gear at or below the desired ratio, at once
            // (with the hysteresis a coarse gear step could leave the engine lugging for good).
            int below = 0;
            for (int i = 0; i < COMPOUND_RATIOS.size(); i++) {
                if (COMPOUND_RATIOS.get(i).ratio() <= desired * (1 + 1e-9)) {
                    below = i;
                }
            }
            return Math.min(below, currentIndex);
        }
        int best = nearestCompoundIndex(desired);
        if (best == currentIndex) {
            return currentIndex;
        }
        double currentError = Math.abs(Math.log(COMPOUND_RATIOS.get(currentIndex).ratio() / desired));
        double bestError = Math.abs(Math.log(COMPOUND_RATIOS.get(best).ratio() / desired));
        return bestError < currentError - SHIFT_HYSTERESIS ? best : currentIndex;
    }

    /**
     * Shift decision with hysteresis (dwell time is handled by the caller): returns the new index, possibly
     * {@code currentIndex}.
     */
    public static int selectCompoundIndex(double inputRpm, int targetRpm, int currentIndex) {
        int best = bestCompoundIndex(inputRpm, targetRpm);
        if (best < 0 || best == currentIndex) {
            return currentIndex;
        }
        int target = clampTarget(targetRpm);
        if (target == 0) {
            return best;
        }
        double desired = target / inputRpm;
        double currentError = Math.abs(Math.log(COMPOUND_RATIOS.get(currentIndex).ratio() / desired));
        double bestError = Math.abs(Math.log(COMPOUND_RATIOS.get(best).ratio() / desired));
        return bestError < currentError - SHIFT_HYSTERESIS ? best : currentIndex;
    }

    /** CVT: next ratio from the current one (see class doc and {@link #desiredRatio}). */
    public static double nextCvtRatio(double currentRatio, double inputRpm, double outputRpm, double outputTorqueNm, double demand,
                                      int targetRpm) {
        return nextCvtRatio(currentRatio, inputRpm, outputRpm, outputTorqueNm, demand, targetRpm, ClutchMode.STANDARD);
    }

    /** As above for a clutch mode. */
    public static double nextCvtRatio(double currentRatio, double inputRpm, double outputRpm, double outputTorqueNm, double demand,
                                      int targetRpm, ClutchMode mode) {
        if (!(inputRpm >= MIN_INPUT_RPM)) {
            return currentRatio;
        }
        double desired = clampCvt(desiredRatio(currentRatio, inputRpm, outputRpm, outputTorqueNm, demand, targetRpm, mode));
        double delta = Math.log(desired / currentRatio);
        if (Math.abs(delta) < CVT_DEADBAND) {
            return currentRatio;
        }
        double step = Math.max(-CVT_MAX_STEP, Math.min(CVT_MAX_STEP, delta));
        return clampCvt(currentRatio * Math.exp(step));
    }

    public static double clampCvt(double ratio) {
        return Math.max(CVT_MIN_RATIO, Math.min(CVT_MAX_RATIO, ratio));
    }

    /** Mechanical limit: {@link #OVERSPEED_GUARD} Ã target; 0 for target 0 (neutral). */
    public static double guardRpm(int targetRpm) {
        return OVERSPEED_GUARD * clampTarget(targetRpm);
    }

    /**
     * Output speed limit held by the clutch. CVT: the target itself (it only binds when the ratio range cannot reach
     * the target, e.g. a low target with a fast engine). Mechanical: {@link #OVERSPEED_GUARD} Ã target, so the nearest
     * fixed ratio is not fought by the clutch. 0 for target 0 (neutral).
     */
    public static double guardRpm(GearboxKind kind, int targetRpm) {
        return kind == GearboxKind.ADVANCED ? clampTarget(targetRpm) : guardRpm(targetRpm);
    }

    /** Torque the centrifugal clutch can transmit, referred to the input shaft, NÂ·m. */
    public static double clutchCapacityNm(double inputRpm) {
        return ClutchMode.STANDARD.capacityNm(inputRpm);
    }

    /**
     * Torque on the output for the next tick, NÂ·m, in [0, capacity / r].
     *
     * @param jIn        effective inertia of the input network at the input shaft, kgÂ·mÂ² (&gt; 0)
     * @param jOut       effective inertia of the output network at the output shaft, kgÂ·mÂ² (&gt; 0)
     * @param qInOther   net torque on the input side without the clutch (drive â resist), NÂ·m
     * @param qOutOther  net torque on the output side without the clutch, NÂ·m
     * @param dtSeconds  tick length
     * @param maxOutputRpm the clutch governs (slips to hold) the output at this speed if the gears would drive it faster
     *                   ({@link #guardRpm}); 0 = neutral
     */
    public static double couplingTorqueOutNm(double ratio, double inputRpm, double outputRpm, double jIn, double jOut,
                                             double qInOther, double qOutOther, double dtSeconds, double maxOutputRpm) {
        return couplingTorqueOutNm(ratio, inputRpm, outputRpm, jIn, jOut, qInOther, qOutOther, dtSeconds, maxOutputRpm,
                clutchCapacityNm(inputRpm));
    }

    /** As above with an explicit clutch capacity (input side, N·m), e.g. {@link #CLUTCH_SEIZED_NM} for a seized clutch. */
    public static double couplingTorqueOutNm(double ratio, double inputRpm, double outputRpm, double jIn, double jOut,
                                             double qInOther, double qOutOther, double dtSeconds, double maxOutputRpm,
                                             double capacityInNm) {
        double capacityOut = capacityInNm / ratio;
        double driveRpm = ratio * inputRpm;
        double slipRpm = driveRpm - outputRpm;
        if (!(capacityOut > 0) || !(maxOutputRpm > 0) || !(jIn > 0) || !(jOut > 0)) {
            return 0;
        }
        if (driveRpm > maxOutputRpm) {
            // Governor: the gears would drive the output past the limit (e.g. the CVT is at its lowest ratio and the
            // engine runs fast). The clutch slips just enough to hold the output at the limit: it carries the output's
            // load (feed-forward) plus a proportional correction. Smooth, instead of switching the drive off and on.
            double errorRad = (maxOutputRpm - outputRpm) * Math.PI / 30.0;
            double hold = jOut * LOCK_GAIN * errorRad / dtSeconds - qOutOther;
            return Math.max(0, Math.min(capacityOut, hold));
        }
        // Freewheel, decided for the end of the tick: with a slightly overrunning output (e.g. the CVT just stepped its
        // ratio down) the lock torque below is still positive (it carries the output's load while the output slows to the
        // drive speed) and the clutch stays engaged; only if the output would still overrun with no clutch torque is the
        // result ≤ 0, i.e. freewheeling. Returning 0 for any overrun left a light output network (e.g. between two
        // chained gearboxes) without drive for a whole tick: it dropped ~50 RPM under its load and was yanked back next
        // tick, every tick.
        double slipRad = slipRpm * Math.PI / 30.0;
        double lock = (ratio * qInOther / jIn - qOutOther / jOut + LOCK_GAIN * slipRad / dtSeconds)
                / (ratio * ratio / jIn + 1.0 / jOut);
        if (slipRpm < -FREEWHEEL_TOLERANCE_RPM) {
            // Overrunning: at most carry the output's own load (it slows to the drive speed and stays engaged), never
            // push it faster.
            lock = Math.min(lock, -qOutOther);
        }
        // Never more than what brings the output exactly to the limit within this tick (no overshoot past the limit,
        // e.g. when the clutch grabs hard while the engine is revving up).
        double toLimit = jOut * (maxOutputRpm - outputRpm) * Math.PI / 30.0 / dtSeconds - qOutOther;
        return Math.max(0, Math.min(capacityOut, Math.min(lock, toLimit)));
    }

    /** Spin loss on the input shaft, NÂ·m (â¥ 0). */
    public static double lossTorqueNm(int meshingStages, double inputRpm) {
        if (meshingStages <= 0 || !(inputRpm > 0)) {
            return 0;
        }
        return meshingStages * (SPIN_LOSS_NM + SPIN_LOSS_NM_PER_KRPM * inputRpm / 1000.0);
    }
}
