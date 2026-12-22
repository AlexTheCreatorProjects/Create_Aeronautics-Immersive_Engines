package net.alexthecreator.immersive_engines.simulation.gearbox;

/**
 * Per-tick state of a gearbox's built-in clutch (pure, unit-tested). Call {@link #update} once per tick before both
 * networks are stepped; apply {@link #torqueOutNm()} as drive on the output and {@link #torqueInNm()} as resistance on
 * the input. The other torques on each side are estimated from last tick's accelerations minus the clutch torque applied
 * then (J·a = Q_other ∓ clutch); see {@link GearboxMath#couplingTorqueOutNm}.
 */
public final class ClutchCoupling {
    /** SEIZED: overheated, gripping solid (see {@link GearboxMath#CLUTCH_HEAT_LIMIT_J}). Ordinals are synced to the GUI. */
    public enum State { OPEN, SLIPPING, LOCKED, SEIZED }

    private double torqueOutNm;
    private double ratio = 1.0;
    private double previousInputRpm;
    private double previousOutputRpm;
    /** Smoothed estimates of the other torques on each side (see {@link #ESTIMATE_SMOOTHING}). */
    private double qInOtherFiltered;
    private double qOutOtherFiltered;
    /** Stored slip heat, J, and whether the clutch is seized (both saved by the gearbox). */
    private double heatJ;
    private boolean seized;
    /** Clutch size (Prerelease12, the gearbox's clutch mode): capacity, heat limit, cooling, seized grip. */
    private ClutchMode mode = ClutchMode.STANDARD;

    public void setMode(ClutchMode mode) {
        this.mode = mode;
    }

    public ClutchMode mode() {
        return mode;
    }

    /**
     * Weight of the newest estimate of the other torques (exponential smoothing). The estimate is J·a from last tick,
     * which also contains last tick's correction (and, between two chained gearboxes, the other clutch's changing torque);
     * taken raw on a light network it over-corrects every tick and the speed flips up and down each tick (reported as
     * flashing numbers between chained gearboxes). Smoothing removes that tick-to-tick feedback; steady torques still
     * pass through within a few ticks.
     */
    static final double ESTIMATE_SMOOTHING = 0.35;

    private double previousJIn;
    private double previousJOut;

    private static boolean inertiaJumped(double j, double previous) {
        return previous > 0 && (j > 2 * previous || j < 0.5 * previous);
    }

    public double update(double ratio, double inputRpm, double outputRpm, double jIn, double jOut, double dtSeconds,
                         double maxOutputRpm) {
        double toRad = Math.PI / 30.0;
        if (inertiaJumped(jIn, previousJIn) || inertiaJumped(jOut, previousJOut)) {
            // the network changed (e.g. a manual clutch toggled): last tick's load estimates belong to another network
            qInOtherFiltered = 0;
            qOutOtherFiltered = 0;
            previousInputRpm = inputRpm;
            previousOutputRpm = outputRpm;
        }
        previousJIn = jIn;
        previousJOut = jOut;
        double aIn = (inputRpm - previousInputRpm) * toRad / dtSeconds;
        double aOut = (outputRpm - previousOutputRpm) * toRad / dtSeconds;
        qInOtherFiltered += ESTIMATE_SMOOTHING * (jIn * aIn + this.ratio * torqueOutNm - qInOtherFiltered);
        qOutOtherFiltered += ESTIMATE_SMOOTHING * (jOut * aOut - torqueOutNm - qOutOtherFiltered);
        double qInOther = qInOtherFiltered;
        double qOutOther = qOutOtherFiltered;
        previousInputRpm = inputRpm;
        previousOutputRpm = outputRpm;
        this.ratio = ratio;
        if (seized) {
            // Seized: grips at any speed and does not govern (only the freewheel still lets an overrunning output go).
            torqueOutNm = GearboxMath.couplingTorqueOutNm(ratio, inputRpm, outputRpm, jIn, jOut, qInOther, qOutOther, dtSeconds,
                    1e9, GearboxMath.CLUTCH_SEIZED_NM * mode.heatScale());
        } else {
            torqueOutNm = GearboxMath.couplingTorqueOutNm(ratio, inputRpm, outputRpm, jIn, jOut, qInOther, qOutOther, dtSeconds, maxOutputRpm,
                    mode.capacityNm(inputRpm));
        }
        // Prerelease12.6: a seized clutch is welded, it makes no slip heat and only cools (it could sit at the limit for ever
        // when its grip kept fighting a disconnected output, e.g. a manual clutch opened behind it)
        updateHeat(seized ? 0 : slipLossW(inputRpm, outputRpm), dtSeconds);
        return torqueOutNm;
    }

    /** Adds slip heat, removes cooling, seizes at the limit and releases once cool (see {@link GearboxMath}). */
    void updateHeat(double slipW, double dtSeconds) {
        heatJ += (slipW - GearboxMath.CLUTCH_COOLING_W * mode.heatScale() - GearboxMath.CLUTCH_COOLING_PER_SECOND * heatJ) * dtSeconds;
        heatJ = Math.max(0, heatJ);
        if (heatJ >= heatLimitJ()) {
            seized = true;
        } else if (seized && heatJ <= GearboxMath.CLUTCH_RELEASE_FRACTION * heatLimitJ()) {
            seized = false;
        }
    }

    /** Slip energy that seizes this clutch, J (scaled with its mode). */
    public double heatLimitJ() {
        return GearboxMath.CLUTCH_HEAT_LIMIT_J * mode.heatScale();
    }

    public double heatJ() {
        return heatJ;
    }

    /** Heat as a fraction of the seizing limit, 0..1. */
    public double heatFraction() {
        return Math.min(1.0, heatJ / heatLimitJ());
    }

    public boolean isSeized() {
        return seized;
    }

    /** Restores saved heat (after {@link #reset}, which keeps the heat anyway). */
    public void restoreHeat(double heatJ, boolean seized) {
        this.heatJ = Math.max(0, heatJ);
        this.seized = seized;
    }

    /** Torque on the output side this tick, N·m (≥ 0). */
    public double torqueOutNm() {
        return torqueOutNm;
    }

    /** Reaction torque on the input side this tick, N·m (≥ 0). */
    public double torqueInNm() {
        return ratio * torqueOutNm;
    }

    public double ratio() {
        return ratio;
    }

    /** Slip power, W (≥ 0 while transmitting). */
    public double slipLossW(double inputRpm, double outputRpm) {
        return torqueOutNm * Math.max(0, ratio * inputRpm - outputRpm) * Math.PI / 30.0;
    }

    public State state(double inputRpm, double outputRpm) {
        if (seized) {
            return State.SEIZED;
        }
        if (torqueOutNm <= 0) {
            return State.OPEN;
        }
        // While speeds change, the output trails by about one tick of acceleration: still "engaged", not slipping.
        return Math.abs(ratio * inputRpm - outputRpm) > Math.max(10.0, 0.03 * outputRpm) ? State.SLIPPING : State.LOCKED;
    }

    /** Clears the history (structure re-formed, speeds reset, or loaded from disk). The heat stays (it cools on its own). */
    public void reset(double inputRpm, double outputRpm) {
        torqueOutNm = 0;
        previousInputRpm = inputRpm;
        previousOutputRpm = outputRpm;
        qInOtherFiltered = 0;
        qOutOtherFiltered = 0;
    }
}
