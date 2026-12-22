package net.alexthecreator.immersive_engines.simulation.engine;

/**
 * Fan of an engine without shaft output (Prerelease12.5, the Turbofan): it loads the engine and makes thrust, both
 * growing with the square of the speed, like a propeller. Pure.
 *
 * @param designRpm       speed of the design point
 * @param designThrustPn  thrust at the design point (Sable force units, like the propellers)
 * @param designTorqueNm  torque the fan takes at the design point
 * @param designAirflowMs jet speed at the design point (for Sable's airflow scaling: no thrust once the ship flies faster)
 */
public record ThrustModel(double designRpm, double designThrustPn, double designTorqueNm, double designAirflowMs) {
    public ThrustModel {
        if (!(designRpm > 0 && designThrustPn > 0 && designTorqueNm > 0 && designAirflowMs > 0)) {
            throw new IllegalArgumentException("thrust model values must be positive");
        }
    }

    private double square(double rpm) {
        double x = Math.max(0, rpm) / designRpm;
        return x * x;
    }

    public double loadTorqueNm(double rpm) {
        return designTorqueNm * square(rpm);
    }

    public double thrustPn(double rpm) {
        return designThrustPn * square(rpm);
    }

    public double airflowMs(double rpm) {
        return designAirflowMs * Math.max(0, rpm) / designRpm;
    }
}
