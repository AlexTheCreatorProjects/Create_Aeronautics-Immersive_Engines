package net.alexthecreator.immersive_engines.simulation.engine;

import net.alexthecreator.immersive_engines.api.engine.EngineDefinition;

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
    /** Condition below which the screens show a part as worn. */
    public static final double WORN = 0.3;
    /** One Engine Repair Kit restores this much condition. */
    public static final double REPAIR_KIT_AMOUNT = 0.25;
    /** Servicing (repair) is only possible at or below this engine temperature. */
    public static final double SERVICE_MAX_C = 60;

    private double condition = 1.0;
    private double oilLife = 1.0;
    // the other parts and the exhaust deposits (0 = clean, 1 = fully sooted up)
    private double cooling = 1.0;
    private double fuelSystem = 1.0;
    private double starter = 1.0;
    private double deposits = 0.0;

    /** Base wear of the cooling and fuel systems relative to the engine block (per duty, see the class comment). */
    public static final double COOLING_WEAR_SHARE = 0.8;
    public static final double FUEL_SYSTEM_WEAR_SHARE = 1.0;
    /** Cooling wear per second at the overheat limit (from 0 at {@link #HOT_MARGIN_K} below it): 3 % a minute. */
    public static final double COOLING_HOT_WEAR_PER_SECOND = 0.03 / 60;
    public static final double HOT_MARGIN_K = 15;
    /** One overheat shutdown also costs the cooling system this much. */
    public static final double OVERHEAT_COOLING_DAMAGE = 0.1;
    /** Starter wear per second of cranking (≈ 3 min of cranking in all). */
    public static final double STARTER_WEAR_PER_SECOND = 1.0 / 180;
    /** Deposits build up from long low running (≈ 45 min of idling to the full amount) ... */
    public static final double DEPOSITS_PER_SECOND = 1.0 / (45 * 60);
    /** ... and burn off at high load and speed (≈ 90 s of hard running from full to clean). */
    public static final double DEPOSIT_BURN_OFF_PER_SECOND = 1.0 / 90;
    /** Low running: combustion load below this and speed below {@link #LOW_SPEED_FACTOR} × idle. */
    public static final double LOW_LOAD = 0.35;
    public static final double LOW_SPEED_FACTOR = 1.4;
    /** Burning off: load above this and speed above {@link #BURN_OFF_SPEED_FRACTION} × peak torque speed. */
    public static final double BURN_OFF_LOAD = 0.7;
    public static final double BURN_OFF_SPEED_FRACTION = 0.6;
    /** Full deposits cost this much torque and add this much fuel use. */
    public static final double DEPOSIT_TORQUE_LOSS = 0.12;
    public static final double DEPOSIT_EXTRA_FUEL = 0.15;

    /**
     * wear of the other parts and the deposits for one tick. {@code combustion}: the engine burns fuel
     * (no fuel system, oil or deposits on an electric motor); {@code cranking}: its starter turned it this tick.
     */
    public void updateParts(double dtSeconds, double rpm, double loadFraction, double temperatureC, EngineDefinition def,
                            double wearFactor, boolean combustion, boolean firing, boolean cranking) {
        if (!(dtSeconds > 0)) {
            return;
        }
        if (cranking) {
            starter = Math.max(0, starter - STARTER_WEAR_PER_SECOND * dtSeconds);
        }
        if (!(rpm > 0)) {
            return;
        }
        double load = Math.max(0, Math.min(1, loadFraction));
        double duty = (0.25 + 0.75 * load) * Math.max(0.2, Math.min(1.6, rpm / def.peakTorqueRpm()));
        double base = WEAR_PER_HOUR / 3600.0 * duty * wearFactor;
        double hot = Math.max(0, temperatureC - (def.overheatC() - HOT_MARGIN_K)) / HOT_MARGIN_K;
        cooling = Math.max(0, cooling - (base * COOLING_WEAR_SHARE + COOLING_HOT_WEAR_PER_SECOND * hot) * dtSeconds);
        if (!combustion) {
            return;
        }
        fuelSystem = Math.max(0, fuelSystem - base * FUEL_SYSTEM_WEAR_SHARE * (1 + 2 * deposits) * dtSeconds);
        if (firing && load < LOW_LOAD && rpm < LOW_SPEED_FACTOR * def.idleRpm()) {
            deposits = Math.min(1, deposits + DEPOSITS_PER_SECOND * dtSeconds);
        } else if (firing && load > BURN_OFF_LOAD && rpm > BURN_OFF_SPEED_FRACTION * def.peakTorqueRpm()) {
            deposits = Math.max(0, deposits - DEPOSIT_BURN_OFF_PER_SECOND * dtSeconds);
        }
    }

    /** Heat shedding: full down to 50 % cooling system, 40 % at 0. */
    public double coolingFactor() {
        return 0.4 + 0.6 * Math.min(1.0, cooling / 0.5);
    }

    /** Torque from the fuel system (full down to 50 %, 55 % at 0) and the deposits. */
    public double fuelTorqueFactor() {
        return (0.55 + 0.45 * Math.min(1.0, fuelSystem / 0.5)) * (1 - DEPOSIT_TORQUE_LOSS * deposits);
    }

    /** Extra fuel per work: a worn fuel system (up to +20 %) and deposits (up to +15 %). */
    public double fuelUseFactor() {
        return (1 + 0.2 * (1 - Math.min(1.0, fuelSystem / 0.5))) * (1 + DEPOSIT_EXTRA_FUEL * deposits);
    }

    /** Cranking torque: full down to 50 %, 25 % at 0 (a dead starter barely turns the engine). */
    public double starterFactor() {
        return 0.25 + 0.75 * Math.min(1.0, starter / 0.5);
    }

    public double part(EnginePart part) {
        return switch (part) {
            case ENGINE_BLOCK -> condition;
            case COOLING -> cooling;
            case FUEL_SYSTEM -> fuelSystem;
            case STARTER -> starter;
        };
    }

    /** Adds {@code amount} to one part (capped at 1). */
    public void repair(EnginePart part, double amount) {
        double a = Math.max(0, amount);
        switch (part) {
            case ENGINE_BLOCK -> condition = Math.min(1, condition + a);
            case COOLING -> cooling = Math.min(1, cooling + a);
            case FUEL_SYSTEM -> fuelSystem = Math.min(1, fuelSystem + a);
            case STARTER -> starter = Math.min(1, starter + a);
        }
    }

    public double deposits() {
        return deposits;
    }

    /** Restores the saved parts (missing values: new). */
    public void restoreParts(double cooling, double fuelSystem, double starter, double deposits) {
        this.cooling = unit(cooling, 1);
        this.fuelSystem = unit(fuelSystem, 1);
        this.starter = unit(starter, 1);
        this.deposits = unit(deposits, 0);
    }

    private static double unit(double v, double fallback) {
        return Double.isFinite(v) ? Math.max(0, Math.min(1, v)) : fallback;
    }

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
        cooling = Math.max(0, cooling - OVERHEAT_COOLING_DAMAGE);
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
