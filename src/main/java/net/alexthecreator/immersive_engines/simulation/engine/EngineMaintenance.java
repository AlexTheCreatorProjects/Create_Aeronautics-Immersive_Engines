package net.alexthecreator.immersive_engines.simulation.engine;

/**
 * Engine condition (wear) and oil life: pure Java, owned by {@link EngineController}, persisted with its snapshot.
 * A gameplay model with plausible trends, not a tribology simulation.
 *
 * <h2>State</h2>
 * <ul>
 *   <li><b>Condition</b> c ∈ [0, 1]: 1 = new. Falls while the crank turns; restored by repair kits.</li>
 *   <li><b>Oil life</b> o ∈ [0, 1]: 1 = fresh oil. Falls while the crank turns; reset by an oil change.</li>
 * </ul>
 *
 * <h2>Rates (per second of crank rotation; nothing changes while the crank is at rest)</h2>
 * <pre>
 *   duty      = (0.25 + 0.75 · load) · clamp(rpm / peakTorqueRpm, 0.2, 1.6)       load = combustion torque / peak ∈ [0, 1]
 *   dc/dt     = −WEAR_PER_HOUR / 3600 · duty · oilFactor · heatFactor  −  overspeed term
 *   do/dt     = −OIL_PER_HOUR / 3600 · duty · (2 if hotter than HOT_C)
 *   oilFactor = 1 for o ≥ OIL_LOW; rises linearly to OIL_EMPTY_WEAR_FACTOR at o = 0
 *   heatFactor= 1 + HEAT_WEAR_PER_K · max(0, T − HOT_C)
 *   overspeed = OVERSPEED_WEAR_PER_SECOND · (rpm / redline − 1) / 0.1   while driven above the redline
 * </pre>
 * At full load and peak-torque speed a fresh engine lasts ≈ 40 h of running (condition 100 % → 0 %), and an oil fill
 * ≈ 4 h. With empty oil wear is 6× faster (≈ 7 h to ruin). Driven 10 % over the redline costs 1 % condition per second.
 * An overheat shutdown costs {@link #OVERHEAT_DAMAGE} once.
 *
 * <h2>Effects</h2>
 * <ul>
 *   <li>Torque (compression loss): × (0.75 + 0.25 · min(1, c / 0.5)) — full torque down to 50 % condition.</li>
 *   <li>Friction: × (1 + max(0, (0.5 − c) / 0.5)) — up to 2× at 0 %; × 1.3 more with empty oil. The extra friction
 *       work heats the engine. A worn engine also cranks slower and can fail to start.</li>
 *   <li>Condition 0 = <b>seized</b>: the engine faults, friction × {@link #SEIZED_FRICTION_FACTOR} brakes the
 *       drivetrain, and it cannot be started again until repaired to at least {@link #MIN_START_CONDITION}.</li>
 * </ul>
 */
public final class EngineMaintenance {
    public static final double WEAR_PER_HOUR = 0.025;
    public static final double OIL_PER_HOUR = 0.25;
    public static final double OIL_LOW = 0.2;
    public static final double OIL_EMPTY_WEAR_FACTOR = 6.0;
    public static final double OIL_EMPTY_FRICTION_FACTOR = 1.3;
    public static final double HOT_C = 110;
    public static final double HEAT_WEAR_PER_K = 0.2;
    public static final double OVERSPEED_WEAR_PER_SECOND = 0.01;
    public static final double OVERHEAT_DAMAGE = 0.05;
    public static final double SEIZED_FRICTION_FACTOR = 15.0;
    public static final double MIN_START_CONDITION = 0.1;
    /** Condition below which the GUI and the service report recommend a repair. */
    public static final double WORN = 0.3;
    /** One Engine Repair Kit restores this much condition. */
    public static final double REPAIR_KIT_AMOUNT = 0.25;
    /** Servicing (repair) is only possible at or below this engine temperature. */
    public static final double SERVICE_MAX_C = 60;

    private double condition = 1.0;
    private double oilLife = 1.0;

    /**
     * Advances wear for one tick of rotation.
     *
     * @param loadFraction combustion torque / peak torque, clamped to [0, 1]
     */
    public void update(double dtSeconds, double rpm, double loadFraction, double temperatureC, EngineDefinition def) {
        update(dtSeconds, rpm, loadFraction, temperatureC, def, 1.0);
    }

    /** As above with a wear multiplier (upgrades, e.g. the turbocharger), applied to wear and oil use. */
    public void update(double dtSeconds, double rpm, double loadFraction, double temperatureC, EngineDefinition def,
                       double wearFactor) {
        if (!(rpm > 0) || !(dtSeconds > 0)) {
            return;
        }
        double load = Math.max(0, Math.min(1, loadFraction));
        double duty = (0.25 + 0.75 * load) * Math.max(0.2, Math.min(1.6, rpm / def.peakTorqueRpm()));
        double heatFactor = 1 + HEAT_WEAR_PER_K * Math.max(0, temperatureC - HOT_C);
        double wear = WEAR_PER_HOUR / 3600.0 * duty * oilWearFactor() * heatFactor * wearFactor;
        if (rpm > def.redlineRpm()) {
            wear += OVERSPEED_WEAR_PER_SECOND * (rpm / def.redlineRpm() - 1) / 0.1;
        }
        condition = Math.max(0, condition - wear * dtSeconds);
        double oilUse = OIL_PER_HOUR / 3600.0 * duty * (temperatureC > HOT_C ? 2 : 1) * wearFactor;
        oilLife = Math.max(0, oilLife - oilUse * dtSeconds);
    }

    /** One-time damage of an overheat shutdown. */
    public void onOverheat() {
        condition = Math.max(0, condition - OVERHEAT_DAMAGE);
    }

    public double oilWearFactor() {
        if (oilLife >= OIL_LOW) {
            return 1.0;
        }
        return 1.0 + (OIL_EMPTY_WEAR_FACTOR - 1.0) * (1.0 - oilLife / OIL_LOW);
    }

    public double torqueFactor() {
        return 0.75 + 0.25 * Math.min(1.0, condition / 0.5);
    }

    public double frictionFactor() {
        if (isSeized()) {
            return SEIZED_FRICTION_FACTOR;
        }
        double wear = 1.0 + Math.max(0, (0.5 - condition) / 0.5);
        return oilLife <= 0 ? wear * OIL_EMPTY_FRICTION_FACTOR : wear;
    }

    public boolean isSeized() {
        return condition <= 0;
    }

    public boolean canStart() {
        return condition >= MIN_START_CONDITION;
    }

    public void changeOil() {
        oilLife = 1.0;
    }

    /** Adds condition (capped at 1). */
    public void repair(double amount) {
        condition = Math.min(1.0, condition + Math.max(0, amount));
    }

    public double condition() {
        return condition;
    }

    public double oilLife() {
        return oilLife;
    }

    public void restore(double condition, double oilLife) {
        this.condition = Double.isFinite(condition) ? Math.max(0, Math.min(1, condition)) : 1.0;
        this.oilLife = Double.isFinite(oilLife) ? Math.max(0, Math.min(1, oilLife)) : 1.0;
    }
}
