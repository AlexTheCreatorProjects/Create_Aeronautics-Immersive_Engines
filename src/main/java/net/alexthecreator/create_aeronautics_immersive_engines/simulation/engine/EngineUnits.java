package net.alexthecreator.create_aeronautics_immersive_engines.simulation.engine;

/**
 * Units and conversions used by the engine simulation. Everything inside the simulation is SI-based:
 *
 * <ul>
 *   <li><b>Speed</b>: RPM (revolutions per minute) for display and limits; angular velocity ω in rad/s for physics.
 *       ω = RPM · 2π / 60.</li>
 *   <li><b>Torque</b>: N·m. <b>Power</b>: W (P = τ · ω), shown as kW.</li>
 *   <li><b>Moment of inertia</b>: kg·m². Angular acceleration α = τ_net / J.</li>
 *   <li><b>Fuel</b>: mB, treated as 1 mB = 1 mL. Fuel use follows brake-specific fuel consumption (BSFC, g/kWh)
 *       applied to combustion work, divided by fuel density (g/mL).</li>
 *   <li><b>Temperature</b>: °C. Heat in J, heat flow in W, heat capacity in J/K, cooling in W/K.</li>
 *   <li><b>Electric energy</b>: FE (NeoForge energy). FE is <i>not</i> converted to joules: the starter's FE cost per
 *       tick is a gameplay parameter of the engine definition, independent of its mechanical torque.</li>
 *   <li><b>Time</b>: one game tick = {@link #SECONDS_PER_TICK} s (20 ticks per second).</li>
 * </ul>
 */
public final class EngineUnits {
    private EngineUnits() {
    }

    public static final double SECONDS_PER_TICK = 0.05;
    public static final double JOULES_PER_KWH = 3.6e6;

    public static double rpmToRadPerSec(double rpm) {
        return rpm * 2.0 * Math.PI / 60.0;
    }

    public static double radPerSecToRpm(double omega) {
        return omega * 60.0 / (2.0 * Math.PI);
    }

    /** P = τ · ω */
    public static double powerWatts(double torqueNm, double rpm) {
        return torqueNm * rpmToRadPerSec(rpm);
    }
}
