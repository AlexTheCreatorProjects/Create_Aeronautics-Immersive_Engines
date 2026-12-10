package net.alexthecreator.immersive_engines.simulation.electric;

import net.alexthecreator.immersive_engines.simulation.engine.EngineUnits;

/**
 * Pure model of the engine-driven alternator: a regulated, rectified DC source driven by the high-speed drivetrain.
 * Network-independent and unit-tested; the Create: Power Grid glue lives in {@code compat/powergrid}.
 *
 * <p><b>Electrical side</b> (what the network sees between the + and − terminals): an EMF {@code E} behind an internal
 * resistance {@link #INTERNAL_OHM}, with a rectifier that only lets current flow out.
 * <ul>
 *   <li>{@code E = min(k·ω, NOMINAL_VOLTAGE)}: proportional to shaft speed until the regulator holds it at
 *       {@link #NOMINAL_VOLTAGE} V (the charging voltage of a 12 V system, so it charges Power Grid's acid battery and
 *       powers the engine's own 12 V starter circuit) from {@link #REGULATION_RPM} RPM on. Below that it produces less;
 *       a battery only charges once {@code E} exceeds its voltage (≈ {@code 12.6 / 14 × 1500} ≈ 1350 RPM).</li>
 *   <li>The internal resistance is chosen so that no load can ever take more than {@link #MAX_OUTPUT_W} W
 *       (maximum power transfer: E²/4R). Heavier loads pull the terminal voltage down; a short circuit burns the
 *       power in the alternator itself (heat).</li>
 *   <li>Rectifier: the circuit conducts only while it delivers current; a higher external voltage (a battery when the
 *       engine is slow or stopped) opens it — no reverse current, the alternator never turns into a motor.</li>
 * </ul>
 *
 * <p><b>Mechanical side:</b> generated power is {@code P = E·I} (load power plus the I²R copper loss). The shaft needs
 * {@code P / EFFICIENCY} (the rest: iron, friction and rectifier losses, also heat). As torque that is
 * {@code (E/ω)·I / η}: finite at any speed (E/ω ≤ k), proportional to the current, and exactly energy-conserving —
 * mechanical input = electrical output + all losses. An electrical demand above what the engine can deliver slows it
 * down and can stall it.
 */
public final class AlternatorModel {
    public static final double NOMINAL_VOLTAGE = 14.0;
    /** Shaft speed (IE-RPM) from which the regulator holds the nominal voltage. */
    public static final double REGULATION_RPM = 1500.0;
    /** EMF constant below regulation, V per rad/s. */
    public static final double K_V_PER_RAD_S = NOMINAL_VOLTAGE / EngineUnits.rpmToRadPerSec(REGULATION_RPM);
    public static final double MAX_OUTPUT_W = 1500.0;
    /** E²/4R = MAX_OUTPUT_W at nominal voltage: ≈ 0.033 Ω. */
    public static final double INTERNAL_OHM = NOMINAL_VOLTAGE * NOMINAL_VOLTAGE / (4 * MAX_OUTPUT_W);
    /** Resistance of the blocking rectifier (Power Grid's Device Connector uses the same 1000 Ω as "off"). */
    public static final double BLOCKING_OHM = 1000.0;
    /** Mechanical-to-electrical efficiency (iron, friction, rectifier). */
    public static final double EFFICIENCY = 0.8;
    /** The rectifier starts conducting once the EMF exceeds the terminal voltage by this much. */
    public static final double CONDUCT_MARGIN_V = 0.1;
    public static final double FRICTION_NM = 0.1;
    public static final double INERTIA_KG_M2 = 0.05;
    /** Heat the alternator sheds continuously before overheating (Power Grid thermal "max power"). */
    public static final double CONTINUOUS_HEAT_W = 450.0;
    public static final double THERMAL_MASS_J_PER_C = 2000.0;

    private AlternatorModel() {
    }

    /** Regulated EMF at a shaft speed, volts (≥ 0; direction of rotation does not matter). */
    public static double emf(double rpm) {
        return Math.min(NOMINAL_VOLTAGE, K_V_PER_RAD_S * EngineUnits.rpmToRadPerSec(Math.abs(rpm)));
    }

    /**
     * Rectifier state for the next tick.
     *
     * @param conducting      current state
     * @param emf             EMF for the next tick
     * @param terminalVoltage measured + minus − voltage (last solve)
     * @param outputCurrent   measured current leaving the + terminal (last solve; negative = flowing back in)
     */
    public static boolean conducting(boolean conducting, double emf, double terminalVoltage, double outputCurrent) {
        if (conducting) {
            return outputCurrent >= 0 && emf > 0;
        }
        return emf > terminalVoltage + CONDUCT_MARGIN_V;
    }

    /**
     * Powers of one solved tick.
     *
     * @param emf           EMF that was applied in that solve
     * @param outputCurrent current that flowed out of the + terminal (only counted while conducting and ≥ 0)
     */
    public static Powers powers(double emf, double outputCurrent) {
        double i = Math.max(0, outputCurrent);
        double generated = emf * i;                  // = load power + I²R
        double copper = i * i * INTERNAL_OHM;
        double mechanical = generated / EFFICIENCY;
        double heat = copper + (mechanical - generated);
        return new Powers(generated - copper, generated, mechanical, heat);
    }

    /**
     * Shaft torque for a solved tick: {@code (E/ω)·I/η}, using the speed the EMF was computed from ({@code emfRpm}),
     * so torque × ω = mechanical power exactly and it stays finite at low speed.
     */
    public static double torqueNm(double emf, double outputCurrent, double emfRpm) {
        double i = Math.max(0, outputCurrent);
        if (i == 0 || emf <= 0) {
            return 0;
        }
        double omega = EngineUnits.rpmToRadPerSec(Math.abs(emfRpm));
        double voltsPerRadS = omega > 1e-6 ? emf / omega : K_V_PER_RAD_S;
        return Math.min(voltsPerRadS, K_V_PER_RAD_S) * i / EFFICIENCY;
    }

    /**
     * @param loadW       power delivered to the network
     * @param generatedW  E·I (load + copper loss)
     * @param mechanicalW power taken from the shaft
     * @param heatW       everything that is not load power (copper + other losses)
     */
    public record Powers(double loadW, double generatedW, double mechanicalW, double heatW) {
    }
}
