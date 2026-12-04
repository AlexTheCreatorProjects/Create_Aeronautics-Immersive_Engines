package net.alexthecreator.create_aeronautics_immersive_engines.simulation.gearbox;

/**
 * Per-tick state of a gearbox's built-in clutch (pure, unit-tested). Call {@link #update} once per tick before both
 * networks are stepped; apply {@link #torqueOutNm()} as drive on the output and {@link #torqueInNm()} as resistance on
 * the input. The other torques on each side are estimated from last tick's accelerations minus the clutch torque applied
 * then (J·a = Q_other ∓ clutch); see {@link GearboxMath#couplingTorqueOutNm}.
 */
public final class ClutchCoupling {
    public enum State { OPEN, SLIPPING, LOCKED }

    private double torqueOutNm;
    private double ratio = 1.0;
    private double previousInputRpm;
    private double previousOutputRpm;

    public double update(double ratio, double inputRpm, double outputRpm, double jIn, double jOut, double dtSeconds,
                         double maxOutputRpm) {
        double toRad = Math.PI / 30.0;
        double aIn = (inputRpm - previousInputRpm) * toRad / dtSeconds;
        double aOut = (outputRpm - previousOutputRpm) * toRad / dtSeconds;
        double qInOther = jIn * aIn + this.ratio * torqueOutNm;
        double qOutOther = jOut * aOut - torqueOutNm;
        previousInputRpm = inputRpm;
        previousOutputRpm = outputRpm;
        this.ratio = ratio;
        torqueOutNm = GearboxMath.couplingTorqueOutNm(ratio, inputRpm, outputRpm, jIn, jOut, qInOther, qOutOther, dtSeconds, maxOutputRpm);
        return torqueOutNm;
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
        if (torqueOutNm <= 0) {
            return State.OPEN;
        }
        // While speeds change, the output trails by about one tick of acceleration: still "engaged", not slipping.
        return Math.abs(ratio * inputRpm - outputRpm) > Math.max(10.0, 0.03 * outputRpm) ? State.SLIPPING : State.LOCKED;
    }

    /** Clears the history (structure re-formed, speeds reset, or loaded from disk). */
    public void reset(double inputRpm, double outputRpm) {
        torqueOutNm = 0;
        previousInputRpm = inputRpm;
        previousOutputRpm = outputRpm;
    }
}
