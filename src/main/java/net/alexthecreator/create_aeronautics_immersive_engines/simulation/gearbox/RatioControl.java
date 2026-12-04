package net.alexthecreator.create_aeronautics_immersive_engines.simulation.gearbox;

/** Ratio state machine of one gearbox, stepped once per server tick. Pure. */
public sealed interface RatioControl permits CompoundGearSelector, CvtRatioControl {
    /** Current (published) ratio, output speed / input speed. */
    double ratio();

    /** Stages with teeth in mesh, for the loss model. */
    int meshingStages();

    /**
     * Advances one tick.
     *
     * @return true when {@link #ratio()} changed (the drivetrain topology must be rebuilt)
     */
    boolean tick(double inputRpm, int targetRpm);

    /** Persisted state as one number (compound index, or CVT ratio). */
    double saveState();

    void loadState(double state);
}
