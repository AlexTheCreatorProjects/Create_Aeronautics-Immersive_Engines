package net.alexthecreator.create_aeronautics_immersive_engines.network;

/**
 * Trip/reconnect rule of the High-Speed Automatic Clutch (pure, unit-tested).
 *
 * <ul>
 *   <li><b>Trip</b>: while engaged, it disengages as soon as the speed through it exceeds the threshold.</li>
 *   <li><b>Reconnect</b>: while disengaged, it re-engages only when both sides are below
 *       threshold × (1 − {@link #HYSTERESIS}) <i>and</i> it has been disengaged for at least
 *       {@link #MIN_DISENGAGED_TICKS}. The speed band plus the minimum off-time prevent chatter around the threshold.</li>
 * </ul>
 */
public final class AutomaticClutchLogic {
    public static final double HYSTERESIS = 0.10;
    public static final int MIN_DISENGAGED_TICKS = 20;
    public static final int MIN_THRESHOLD_RPM = 500;
    public static final int MAX_THRESHOLD_RPM = 10_000;
    public static final int THRESHOLD_STEP_RPM = 500;
    public static final int DEFAULT_THRESHOLD_RPM = 6_000;

    private AutomaticClutchLogic() {
    }

    /** Reconnect speed for a threshold, IE-RPM. */
    public static double reconnectBelowRpm(double thresholdRpm) {
        return thresholdRpm * (1.0 - HYSTERESIS);
    }

    /**
     * @param engaged          current state
     * @param speedNegSide     last speed of the part at the axis' negative end (the whole clutch while engaged)
     * @param speedPosSide     last speed of the part at the positive end (ignored while engaged)
     * @param ticksInState     ticks since the last change
     * @return the new engaged state
     */
    public static boolean nextEngaged(boolean engaged, double speedNegSide, double speedPosSide, int ticksInState, double thresholdRpm) {
        if (engaged) {
            return speedNegSide <= thresholdRpm;
        }
        return ticksInState >= MIN_DISENGAGED_TICKS
                && Math.max(speedNegSide, speedPosSide) < reconnectBelowRpm(thresholdRpm);
    }

    /** Next threshold when cycling with right-click (wraps around). */
    public static int cycleThreshold(int current, boolean down) {
        int next = current + (down ? -THRESHOLD_STEP_RPM : THRESHOLD_STEP_RPM);
        if (next > MAX_THRESHOLD_RPM) {
            return MIN_THRESHOLD_RPM;
        }
        if (next < MIN_THRESHOLD_RPM) {
            return MAX_THRESHOLD_RPM;
        }
        return next;
    }
}
