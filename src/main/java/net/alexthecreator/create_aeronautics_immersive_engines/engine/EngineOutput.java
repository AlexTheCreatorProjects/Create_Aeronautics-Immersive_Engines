package net.alexthecreator.create_aeronautics_immersive_engines.engine;

/**
 * Mechanical output of an engine, for the IE-RPM drivetrain (Stage 4). The drivetrain reads speed/torque and reports
 * the load torque it applies; the engine responds to that load on its next tick.
 */
public interface EngineOutput {
    /** Current crankshaft speed in RPM (0 when stopped or when the structure is invalid). */
    double outputRpm();

    /** Net torque the engine can currently deliver at its shaft (combustion minus friction, ≥ 0), N·m. */
    double availableTorqueNm();

    /** {@link #availableTorqueNm()} × ω, W. */
    double availablePowerW();

    /** Load torque applied by the drivetrain (≥ 0), N·m. Reset to 0 if nothing sets it. */
    void setLoadTorqueNm(double loadTorqueNm);
}
