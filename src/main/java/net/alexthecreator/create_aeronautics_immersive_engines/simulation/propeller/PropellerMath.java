package net.alexthecreator.create_aeronautics_immersive_engines.simulation.propeller;

/**
 * Pure model of the High-Speed Large Propeller (no Minecraft or Sable classes, unit-tested).
 *
 * <h2>Model</h2>
 * Fixed-pitch propeller laws (thrust and torque both scale with n², so absorbed power scales with n³):
 * <pre>
 *   T(n) = T_design · (min(n, n_cap) / n_design)²        thrust              [pN, Sable "pixel newton"]
 *   Q(n) = Q_design · (n / n_design)²                    shaft load torque   [N·m]
 *   P(n) = Q(n) · ω                                      absorbed power      [W]
 *   v(n) = v_design · n / n_design                       airflow             [m/s = blocks/s]
 * </pre>
 * The propeller is a load on the IE-RPM network like any other member: the engine(s) speed it up until their torque
 * equals Q(n). So the available mechanical power decides the speed it settles at, and the speed decides the thrust
 * (static thrust grows like P^(2/3)). There is no separate "power input": power is torque × speed through the solver.
 *
 * <h2>Units and calibration (gameplay, NOT a validated aerodynamic model)</h2>
 * Sable measures mass in kpg (1 kpg = one default block) and force in pN; default gravity is 11 m/s², so one default
 * block weighs 11 pN. Aeronautics' Andesite Propeller gives 256 pN at Create's 256 RPM. The design point here
 * (3000 pN at 5000 RPM, absorbing ≈ 52 kW) makes one I4 at full throttle worth roughly a dozen andesite propellers,
 * enough to lift a few hundred default blocks. Sable reduces the applied thrust when the ship's speed along the
 * thrust axis approaches the airflow and with air pressure (altitude); see {@code BlockEntityPropeller#getScaledThrust}.
 *
 * <h2>Overspeed</h2>
 * Above {@link #SAFE_RPM} the blades accumulate fatigue: dF/dt = (n / n_safe − 1) · {@link #FATIGUE_RATE_PER_SECOND}.
 * At {@link #FATIGUE_LIMIT} the propeller breaks. Fatigue never decays (it is permanent blade damage) and is saved.
 * Examples: 10 % over the limit breaks after 10 s, 20 % after 5 s, 1 % after 100 s (cumulative).
 */
public final class PropellerMath {
    /** Speed above which the blades take damage, IE-RPM. */
    public static final double SAFE_RPM = 6000;
    public static final double DESIGN_RPM = 5000;
    public static final double DESIGN_THRUST_PN = 3000;
    public static final double DESIGN_TORQUE_NM = 100;
    public static final double DESIGN_AIRFLOW_MS = 30;
    /** Thrust stops growing above this speed (bounds the force even if an overspeeding propeller has not broken yet). */
    public static final double THRUST_RPM_CAP = SAFE_RPM * 1.25;
    /**
     * Bearing and hub friction, N·m (constant while turning). Aerodynamic drag alone (∝ n²) almost vanishes at low speed,
     * so a free propeller took minutes to stop; with this (and the 0.4 kg·m² rotor) it coasts from 5000 RPM to rest in
     * ≈ 14 s and from 1000 RPM in ≈ 8 s. Costs ≈ 2 kW (4 %) at the design point.
     */
    public static final double BEARING_FRICTION_NM = 4.0;
    /** Rotor inertia, kg·m² (0.8 before Stage 7.1: too slow to spin down and too heavy for a running engine to take up). */
    public static final double INERTIA_KG_M2 = 0.4;
    /** Below this speed the propeller counts as stopped (no thrust, no particles/forces). */
    public static final double ACTIVE_RPM = 1.0;

    public static final double FATIGUE_RATE_PER_SECOND = 1.0;
    public static final double FATIGUE_LIMIT = 1.0;

    private PropellerMath() {
    }

    /** Thrust magnitude at this speed, pN (≥ 0). */
    public static double thrustPn(double rpm) {
        if (!(rpm > 0)) {
            return 0;
        }
        double n = Math.min(rpm, THRUST_RPM_CAP) / DESIGN_RPM;
        return DESIGN_THRUST_PN * n * n;
    }

    /** Total resisting torque on the shaft: aerodynamic load plus bearing friction, N·m (0 at rest). */
    public static double shaftResistTorqueNm(double rpm) {
        return rpm > 0 ? loadTorqueNm(rpm) + BEARING_FRICTION_NM : 0;
    }

    /** Aerodynamic load torque on the shaft at this speed, N·m (≥ 0). */
    public static double loadTorqueNm(double rpm) {
        if (!(rpm > 0)) {
            return 0;
        }
        double n = rpm / DESIGN_RPM;
        return DESIGN_TORQUE_NM * n * n;
    }

    /** Airflow speed through the disk at this speed, m/s (≥ 0). */
    public static double airflowMs(double rpm) {
        if (!(rpm > 0)) {
            return 0;
        }
        return DESIGN_AIRFLOW_MS * Math.min(rpm, THRUST_RPM_CAP) / DESIGN_RPM;
    }

    /** Fatigue after spending {@code dtSeconds} at {@code rpm}. Never decreases. */
    public static double accumulateFatigue(double fatigue, double rpm, double dtSeconds) {
        if (!(rpm > SAFE_RPM) || !(dtSeconds > 0)) {
            return fatigue;
        }
        return fatigue + (rpm / SAFE_RPM - 1.0) * FATIGUE_RATE_PER_SECOND * dtSeconds;
    }

    public static boolean isBroken(double fatigue) {
        return fatigue >= FATIGUE_LIMIT;
    }
}
