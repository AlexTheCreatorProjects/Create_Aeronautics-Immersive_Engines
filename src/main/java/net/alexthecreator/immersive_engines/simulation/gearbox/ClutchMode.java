package net.alexthecreator.immersive_engines.simulation.gearbox;

/**
 * The gearbox's clutch setting, chosen by the player in the gearbox GUI (Prerelease12). Pure.
 * <ul>
 *   <li>{@link #STANDARD}: the centrifugal clutch for fast engines (the I4s): engages from
 *       {@value GearboxMath#CLUTCH_ENGAGE_RPM} input RPM, full {@value GearboxMath#CLUTCH_RATED_NM} N·m from
 *       {@value GearboxMath#CLUTCH_FULL_RPM}; shift points as in {@link GearboxMath#upshiftRpm}.</li>
 *   <li>{@link #HEAVY_DUTY}: for slow engines with enormous torque (the Gigantic Marine Diesel): engages from 150 input
 *       RPM, 15 000 N·m from 350; the shift points are scaled to 9 % (upshift 180–495, downshift 135–405 input RPM).
 *       Its heat limit and cooling grow with its rating, so it takes about as much abuse relative to its size. Behind a
 *       fast engine it would grab at idle: use STANDARD there.</li>
 * </ul>
 */
public enum ClutchMode {
    STANDARD(GearboxMath.CLUTCH_ENGAGE_RPM, GearboxMath.CLUTCH_FULL_RPM, GearboxMath.CLUTCH_RATED_NM, 1.0),
    HEAVY_DUTY(150, 350, 15_000, 0.09);

    private final double engageRpm;
    private final double fullRpm;
    private final double ratedNm;
    private final double shiftScale;

    ClutchMode(double engageRpm, double fullRpm, double ratedNm, double shiftScale) {
        this.engageRpm = engageRpm;
        this.fullRpm = fullRpm;
        this.ratedNm = ratedNm;
        this.shiftScale = shiftScale;
    }

    public double engageRpm() {
        return engageRpm;
    }

    public double fullRpm() {
        return fullRpm;
    }

    public double ratedNm() {
        return ratedNm;
    }

    /** Multiplier on the shift-point speeds. */
    public double shiftScale() {
        return shiftScale;
    }

    /** Multiplier on the clutch's heat limit, cooling and seized grip (its size relative to the standard clutch). */
    public double heatScale() {
        return ratedNm / GearboxMath.CLUTCH_RATED_NM;
    }

    /** Torque the clutch can transmit, referred to the input shaft, N·m: 0 below engagement, rising to the rating. */
    public double capacityNm(double inputRpm) {
        if (!(inputRpm > engageRpm)) {
            return 0;
        }
        return ratedNm * Math.min(1.0, (inputRpm - engageRpm) / (fullRpm - engageRpm));
    }

    public ClutchMode next() {
        return values()[(ordinal() + 1) % values().length];
    }

    public static ClutchMode byOrdinal(int ordinal) {
        return ordinal >= 0 && ordinal < values().length ? values()[ordinal] : STANDARD;
    }
}
