package net.alexthecreator.create_aeronautics_immersive_engines.simulation.propeller;

import net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.RotatingMember;

/**
 * Runtime state of a High-Speed Large Propeller as a drivetrain member (pure Java, no Minecraft/Sable classes).
 * Load torque, thrust and fatigue follow {@link PropellerMath}. Fatigue is accumulated per sub-step from the solved
 * speed, so it is independent of how often the block entity ticks.
 */
public final class PropellerRotor implements RotatingMember {
    private double rpm;
    private double fatigue;

    public double fatigue() {
        return fatigue;
    }

    public boolean isBroken() {
        return PropellerMath.isBroken(fatigue);
    }

    public double thrustPn() {
        return isBroken() ? 0 : PropellerMath.thrustPn(rpm);
    }

    public double airflowMs() {
        return isBroken() ? 0 : PropellerMath.airflowMs(rpm);
    }

    public double loadTorqueNm() {
        return PropellerMath.shaftResistTorqueNm(rpm);
    }

    public boolean isSpinning() {
        return rpm >= PropellerMath.ACTIVE_RPM && !isBroken();
    }

    /** Restores saved state (clamped). */
    public void load(double rpm, double fatigue) {
        this.rpm = Double.isFinite(rpm) ? Math.max(0, rpm) : 0;
        this.fatigue = Double.isFinite(fatigue) ? Math.max(0, fatigue) : 0;
    }

    // ---------------------------------------------------------------- RotatingMember

    @Override
    public double inertiaKgM2() {
        return PropellerMath.INERTIA_KG_M2;
    }

    @Override
    public double rpm() {
        return rpm;
    }

    @Override
    public boolean isAtRest() {
        return rpm == 0;
    }

    @Override
    public void beginStep() {
    }

    @Override
    public double driveTorqueNm(double currentRpm) {
        return 0;
    }

    @Override
    public double resistTorqueNm(double currentRpm) {
        return PropellerMath.shaftResistTorqueNm(currentRpm);
    }

    @Override
    public void afterSubstep(double rpmAfter, double dtSeconds, double shaftTorqueNm) {
        fatigue = PropellerMath.accumulateFatigue(fatigue, rpmAfter, dtSeconds);
    }

    @Override
    public void endStep(double finalRpm) {
        rpm = finalRpm < 0.5 ? 0 : finalRpm;
    }
}
