package net.alexthecreator.immersive_engines.api.drivetrain;

/**
 * Something with inertia and torque that is rigidly coupled to a drivetrain group: an engine or a consumer.
 * A block entity owns it ({@link DrivetrainMemberHost}); its block returns the {@link DrivetrainComponent} with {@code memberPos} from the block.
 * Called by the drivetrain solver once per tick in this order: {@link #beginStep()}, then for each sub-step
 * {@link #driveTorqueNm}, {@link #resistTorqueNm} and {@link #afterSubstep}, then {@link #endStep}.
 * Speeds are in the member's own frame (RPM at its port), torques in N·m, all ≥ 0.
 */
public interface RotatingMember {
    double inertiaKgM2();

    /** Current own speed, RPM. */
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

    /**
     * Speed this member can drive the shaft to at most, RPM (a clutch never pushes its output past the
     * speed its gears turn it). Infinite = no limit.
     */
    default double maxDrivenRpm() {
        return Double.POSITIVE_INFINITY;
    }

    /**
     * Power request of a driving member, 0..1 (an engine: its throttle while running, else 0); {@code NaN} for members that
     * do not drive. Read by automatic gearboxes for their shift points ({@code GearboxMath#upshiftRpm}).
     */
    default double powerDemand() {
        return Double.NaN;
    }

    /** The group could not be simulated this tick (unloaded / not ticking part, oversized network). */
    default void onFrozen(NetworkStatus reason) {
    }
}
