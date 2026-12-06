package net.alexthecreator.create_aeronautics_immersive_engines.simulation.propeller;

import net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.RotatingMember;

/**
 * Runtime state of a propeller as a drivetrain member (pure Java, no Minecraft/Sable classes). Load torque, thrust
 * and fatigue follow its {@link PropellerSpec} (default: the large propeller). The gigantic propeller swaps the spec
 * when a rotor is mounted or removed (only allowed while stopped). Fatigue is accumulated per sub-step from the solved
 * speed, so it is independent of how often the block entity ticks.
 */
public final class PropellerRotor implements RotatingMember {
    private PropellerSpec spec;
    private double rpm;
    private double fatigue;

    public PropellerRotor() {
        this(PropellerSpec.LARGE);
    }

    public PropellerRotor(PropellerSpec spec) {
        this.spec = spec;
    }

    public PropellerSpec spec() {
        return spec;
    }

    /** Changes the propeller type (e.g. a gigantic rotor mounted). Speed and fatigue are kept; see {@link #setFatigue}. */
    public void setSpec(PropellerSpec spec) {
        this.spec = spec;
    }

    /** Sets blade fatigue (e.g. from a mounted rotor item's damage), clamped to ≥ 0. */
    public void setFatigue(double fatigue) {
        this.fatigue = Double.isFinite(fatigue) ? Math.max(0, fatigue) : 0;
    }

    /** Rotor (blade) speed, RPM; equals {@link #rpm()} unless the hub has a reduction gear. */
    public double rotorRpm() {
        return spec.rotorRpm(rpm);
    }

    public double fatigue() {
        return fatigue;
    }

    public boolean isBroken() {
        return PropellerMath.isBroken(fatigue);
    }

    public double thrustPn() {
        return isBroken() ? 0 : spec.thrustPn(rpm);
    }

    public double airflowMs() {
        return isBroken() ? 0 : spec.airflowMs(rpm);
    }

    public double loadTorqueNm() {
        return spec.shaftResistTorqueNm(rpm);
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
        return spec.inertiaKgM2();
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
        return spec.shaftResistTorqueNm(currentRpm);
    }

    @Override
    public void afterSubstep(double rpmAfter, double dtSeconds, double shaftTorqueNm) {
        fatigue = spec.accumulateFatigue(fatigue, rpmAfter, dtSeconds);
    }

    @Override
    public void endStep(double finalRpm) {
        rpm = finalRpm < 0.5 ? 0 : finalRpm;
    }
}
