package net.alexthecreator.create_aeronautics_immersive_engines.engine;

/**
 * Mechanical starting from another running engine through the drivetrain (to be driven in Stage 4).
 * The drivetrain applies a cranking torque each tick it is connected; while CRANKING the engine adds it to its
 * dynamics instead of (or in addition to) the electric starter. This is server-side physics input only — there is
 * no client path that sets RPM directly.
 */
public interface MechanicalStarterInput {
    /** Cranking torque supplied for the next tick, N·m (≥ 0). Must be re-applied every tick. */
    void applyCrankingTorqueNm(double torqueNm);
}
