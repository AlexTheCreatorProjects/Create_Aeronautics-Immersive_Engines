package net.alexthecreator.create_aeronautics_immersive_engines.simulation.propeller;

/**
 * Pure numbers of one propeller type, as seen from the <b>input shaft</b> (what the IE-RPM drivetrain turns). The
 * formulas are those documented in {@link PropellerMath}; {@link #LARGE} is the High-Speed Large Propeller.
 *
 * <h2>Gigantic rotors ({@link #giganticRotor})</h2>
 * Scaled from the large propeller (radius {@link PropellerMath#LARGE_ROTOR_RADIUS_BLOCKS}) with the fixed-pitch
 * propeller laws T ∝ n²D⁴, Q ∝ n²D⁵ (same coefficients), s = R / R_large:
 * <ul>
 *   <li>The hub has a built-in reduction gear g = s^(5/3), chosen so the load torque seen at the input shaft is
 *       <i>identical</i> to the large propeller's at every input speed: an engine turns a gigantic rotor at the
 *       same input RPM and absorbs the same power. (Rotor speed = input / g: 10.1:1 for R = 16, 32:1 for R = 32.)</li>
 *   <li>Thrust at the same input speed (= same power) grows by s^(2/3) (×2.52 for 16 blocks, ×4 for 32), the
 *       momentum-theory result T ∝ (P·D)^(2/3): a bigger, slower disk moves more air more gently.</li>
 *   <li>Airflow (disk air speed) falls by s^(−2/3) (×0.40, ×0.25): Sable fades thrust as the ship's speed approaches
 *       the airflow, so gigantic rotors lift heavy, slow ships; small fast propellers suit fast ships.</li>
 *   <li>Rotor inertia scales with s⁴ (blade thickness not scaled), reflected through the gear: I_input = I·s⁴/g²
 *       = I·s^(2/3).</li>
 *   <li>Safe speed: the hub gearbox is rated at the same input speed as the large propeller.</li>
 * </ul>
 * Gameplay calibration derived from the large propeller, not a validated aerodynamic model.
 *
 * @param rotorSpeedRatio input RPM per rotor RPM (1 = direct drive)
 */
public record PropellerSpec(double designRpm, double designThrustPn, double designTorqueNm, double designAirflowMs,
                            double safeRpm, double thrustRpmCap, double bearingFrictionNm, double inertiaKgM2,
                            double rotorSpeedRatio) {

    public static final PropellerSpec LARGE = new PropellerSpec(PropellerMath.DESIGN_RPM, PropellerMath.DESIGN_THRUST_PN,
            PropellerMath.DESIGN_TORQUE_NM, PropellerMath.DESIGN_AIRFLOW_MS, PropellerMath.SAFE_RPM,
            PropellerMath.THRUST_RPM_CAP, PropellerMath.BEARING_FRICTION_NM, PropellerMath.INERTIA_KG_M2, 1.0);

    /**
     * Gigantic propeller hub with no rotor mounted: no thrust; bearing friction 6 N·m, hub-gear windage 10 N·m at
     * 5000 RPM and a light 0.1 kg·m² hub, so a free hub coasts from 5000 RPM to rest in ≈ 6 s (with 2 N·m and 0.2 kg·m²
     * it took almost a minute behind a gearbox freewheel). Costs ≈ 8 kW while driven at 5000 RPM.
     */
    public static final PropellerSpec HUB_ONLY = new PropellerSpec(PropellerMath.DESIGN_RPM, 0, 10.0, 0,
            PropellerMath.SAFE_RPM, PropellerMath.THRUST_RPM_CAP, 6.0, 0.1, 1.0);

    /** A gigantic rotor of {@code radiusBlocks}, scaled from {@link #LARGE} (see the class comment). */
    public static PropellerSpec giganticRotor(double radiusBlocks) {
        double s = radiusBlocks / PropellerMath.LARGE_ROTOR_RADIUS_BLOCKS;
        double s23 = Math.pow(s, 2.0 / 3.0);
        return new PropellerSpec(LARGE.designRpm, LARGE.designThrustPn * s23, LARGE.designTorqueNm,
                LARGE.designAirflowMs / s23, LARGE.safeRpm, LARGE.thrustRpmCap, LARGE.bearingFrictionNm,
                LARGE.inertiaKgM2 * s23, Math.pow(s, 5.0 / 3.0));
    }

    /** Thrust magnitude at this input speed, pN (≥ 0). */
    public double thrustPn(double rpm) {
        if (!(rpm > 0)) {
            return 0;
        }
        double n = Math.min(rpm, thrustRpmCap) / designRpm;
        return designThrustPn * n * n;
    }

    /** Aerodynamic load torque at the input shaft, N·m (≥ 0). */
    public double loadTorqueNm(double rpm) {
        if (!(rpm > 0)) {
            return 0;
        }
        double n = rpm / designRpm;
        return designTorqueNm * n * n;
    }

    /** Load plus bearing friction, N·m (0 at rest). */
    public double shaftResistTorqueNm(double rpm) {
        return rpm > 0 ? loadTorqueNm(rpm) + bearingFrictionNm : 0;
    }

    /** Air speed through the disk, m/s (≥ 0). */
    public double airflowMs(double rpm) {
        if (!(rpm > 0)) {
            return 0;
        }
        return designAirflowMs * Math.min(rpm, thrustRpmCap) / designRpm;
    }

    /** Fatigue after {@code dtSeconds} at input speed {@code rpm}; never decreases. */
    public double accumulateFatigue(double fatigue, double rpm, double dtSeconds) {
        if (!(dtSeconds > 0) || !(rpm >= PropellerMath.ACTIVE_RPM) || designThrustPn <= 0) {
            return fatigue; // stopped, or a bare hub (no blades to wear)
        }
        // Normal wear, proportional to speed (full speed lasts {@link PropellerMath#WEAR_LIFETIME_HOURS} of running).
        double wear = Math.min(rpm, safeRpm) / safeRpm * PropellerMath.FATIGUE_LIMIT / (PropellerMath.WEAR_LIFETIME_HOURS * 3600.0);
        double overspeed = rpm > safeRpm ? (rpm / safeRpm - 1.0) * PropellerMath.FATIGUE_RATE_PER_SECOND : 0;
        return fatigue + (wear + overspeed) * dtSeconds;
    }

    /** Rotor (blade) speed for an input speed, RPM. */
    public double rotorRpm(double inputRpm) {
        return inputRpm / rotorSpeedRatio;
    }
}
