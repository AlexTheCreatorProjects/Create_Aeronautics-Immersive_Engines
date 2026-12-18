package net.alexthecreator.immersive_engines.simulation.gearbox;

/** Ratio state machine of one gearbox, stepped once per server tick. Pure. */
public sealed interface RatioControl permits CompoundGearSelector, CvtRatioControl {
    /** Current (published) ratio, output speed / input speed. */
    double ratio();

    /** Stages with teeth in mesh, for the loss model. */
    int meshingStages();

    /**
     * Advances one tick ({@code outputRpm} and the clutch's output torque and the input engines' power demand (NaN: none) for the shift points, see {@link GearboxMath#desiredRatio}).
     *
     * @return true when {@link #ratio()} changed (the drivetrain topology must be rebuilt)
     */
    boolean tick(double inputRpm, double outputRpm, double outputTorqueNm, double demand, int targetRpm, ClutchMode mode);

    /** As above with the standard clutch. */
    default boolean tick(double inputRpm, double outputRpm, double outputTorqueNm, double demand, int targetRpm) {
        return tick(inputRpm, outputRpm, outputTorqueNm, demand, targetRpm, ClutchMode.STANDARD);
    }

    /** Persisted state as one number (compound index, or CVT ratio). */
    double saveState();

    void loadState(double state);
}
