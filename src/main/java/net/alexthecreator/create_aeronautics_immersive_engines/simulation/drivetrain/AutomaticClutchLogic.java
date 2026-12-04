package net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain;

/**
 * Trip/reconnect rule and settings limits of the High-Speed Automatic Clutch (pure, unit-tested).
 *
 * <ul>
 *   <li><b>Trip</b>: while engaged, it disengages as soon as the speed through it exceeds the disengage speed.</li>
 *   <li><b>Reconnect</b>: while disengaged, it re-engages only when both sides are below the re-engage speed
 *       <i>and</i> it has been disengaged for at least {@link #MIN_DISENGAGED_TICKS}. The re-engage speed is always at
 *       least {@link #MIN_GAP_RPM} below the disengage speed; that gap plus the minimum off-time prevent chatter.</li>
 * </ul>
 * Both speeds are set by the player in the clutch GUI and validated by {@link #clampThreshold} / {@link #clampReconnect}.
 */
public final class AutomaticClutchLogic {
    public static final int MIN_DISENGAGED_TICKS = 20;
    public static final int MIN_THRESHOLD_RPM = 100;
    public static final int MAX_THRESHOLD_RPM = 10_000;
    public static final int MIN_GAP_RPM = 100;
    public static final int DEFAULT_THRESHOLD_RPM = 6_000;
    public static final int DEFAULT_RECONNECT_RPM = 5_400;

    private AutomaticClutchLogic() {
    }

    public static int clampThreshold(int rpm) {
        return Math.max(MIN_THRESHOLD_RPM, Math.min(MAX_THRESHOLD_RPM, rpm));
    }

    /** Re-engage speed: 0 .. threshold − {@link #MIN_GAP_RPM}. */
    public static int clampReconnect(int rpm, int thresholdRpm) {
        return Math.max(0, Math.min(thresholdRpm - MIN_GAP_RPM, rpm));
    }

    /**
     * @param engaged       current state
     * @param speedNegSide  last speed of the part at the axis' negative end (the whole clutch while engaged)
     * @param speedPosSide  last speed of the part at the positive end (ignored while engaged)
     * @param ticksInState  ticks since the last change
     * @return the new engaged state
     */
    public static boolean nextEngaged(boolean engaged, double speedNegSide, double speedPosSide, int ticksInState,
                                      double thresholdRpm, double reconnectBelowRpm) {
        if (engaged) {
            return speedNegSide <= thresholdRpm;
        }
        return ticksInState >= MIN_DISENGAGED_TICKS && Math.max(speedNegSide, speedPosSide) < reconnectBelowRpm;
    }
}
