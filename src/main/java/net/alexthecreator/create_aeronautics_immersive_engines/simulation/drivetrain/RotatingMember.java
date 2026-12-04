package net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain;

/**
 * Something with inertia and torque that is rigidly coupled to a drivetrain group: an engine or a consumer.
 * Called by {@link DrivetrainSolver} once per tick in this order: {@link #beginStep()}, then for each sub-step
 * {@link #driveTorqueNm}, {@link #resistTorqueNm} and {@link #afterSubstep}, then {@link #endStep}.
 * Speeds are in the member's own frame (IE-RPM at its port), torques in N·m, all ≥ 0.
 */
public interface RotatingMember {
    double inertiaKgM2();

    /** Current own speed, IE-RPM. */
    double rpm();

    /** True when stepping this member alone would change nothing (stopped, cooled down, no input pending). */
    boolean isAtRest();

    /** Start of a tick: reserve per-tick resources (fuel, starter energy). */
    void beginStep();

    /** Torque driving the shaft at this speed (combustion, starter). */
    double driveTorqueNm(double rpm);

    /** Torque resisting rotation at this speed (friction, pumping, brake load). 0 when not turning. */
    double resistTorqueNm(double rpm);

    /**
     * End of a sub-step.
     *
     * @param rpmAfter      own speed after the sub-step
     * @param dtSeconds     sub-step length
     * @param shaftTorqueNm torque this member delivered into the drivetrain (negative = it was driven by it)
     */
    void afterSubstep(double rpmAfter, double dtSeconds, double shaftTorqueNm);

    /** End of a tick: the final own speed. */
    void endStep(double rpm);

    /** The group could not be simulated this tick (unloaded / not ticking part, oversized network). */
    default void onFrozen(HighSpeedNetwork.Status reason) {
    }
}
