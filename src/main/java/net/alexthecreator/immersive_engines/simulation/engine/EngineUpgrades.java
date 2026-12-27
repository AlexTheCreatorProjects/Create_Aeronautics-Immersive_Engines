package net.alexthecreator.immersive_engines.simulation.engine;

import net.alexthecreator.immersive_engines.api.engine.EngineUnits;
import net.alexthecreator.immersive_engines.api.engine.EngineUpgrade;

/**
 * The upgrades installed in one engine and what they do (pure, unit-tested). The controller has
 * {@link #SLOTS} upgrade slots, one upgrade type per slot, so at most three different types are installed at once
 * (e.g. 4 Insulation + Turbocharger + Air Cooling).
 *
 * <ul>
 *   <li><b>Insulation</b> (stacks to 4): engine sound × {@value #INSULATION_SOUND_FACTOR} per upgrade (4 → 52 %).
 *       Balancing: insulation also traps heat, cooling × (1 − {@value #INSULATION_COOLING_LOSS} per upgrade).</li>
 *   <li><b>Air Cooling</b> (1): passive cooling × {@value #AIR_COOLING_FACTOR}.</li>
 *   <li><b>Turbocharger</b> (1): combustion torque × (1 + {@value #TURBO_LOW_RPM_BOOST} × (1 − rpm/redline)), i.e.
 *       ≈ +22 % at idle fading to nothing at the redline. Fuel per unit of work × {@value #TURBO_PART_LOAD_FUEL} at
 *       part load (≤ {@value #TURBO_PART_LOAD} of peak torque) rising to × {@value #TURBO_FULL_LOAD_FUEL} at full load
 *       (≥ {@value #TURBO_FULL_LOAD}). Heat into the coolant × {@value #TURBO_HEAT_FACTOR}, wear ×
 *       {@value #TURBO_WEAR_FACTOR}. No own sound.</li>
 *   <li><b>Built-in Alternator</b> (1): while running a constant {@value #ALTERNATOR_SHAFT_W} W shaft load; ×
 *       {@value #ALTERNATOR_EFFICIENCY} of it recharges the starter buffer on the same physical scale as the wired
 *       12 V port (0.6 J per FE): 8 FE/tick, one typical start back in ≈ 15–20 s of running.</li>
 * </ul>
 */
public record EngineUpgrades(int insulation, boolean airCooling, boolean turbocharger, boolean alternator) {
    public static final int SLOTS = 3;
    public static final EngineUpgrades NONE = new EngineUpgrades(0, false, false, false);

    public static final double INSULATION_SOUND_FACTOR = 0.85;
    public static final double INSULATION_COOLING_LOSS = 0.04;
    public static final double AIR_COOLING_FACTOR = 1.5;
    public static final double TURBO_LOW_RPM_BOOST = 0.25;
    public static final double TURBO_PART_LOAD = 0.4;
    public static final double TURBO_FULL_LOAD = 0.8;
    public static final double TURBO_PART_LOAD_FUEL = 0.88;
    public static final double TURBO_FULL_LOAD_FUEL = 1.25;
    public static final double TURBO_HEAT_FACTOR = 1.15;
    public static final double TURBO_WEAR_FACTOR = 1.3;
    public static final double ALTERNATOR_SHAFT_W = 120.0;
    public static final double ALTERNATOR_EFFICIENCY = 0.8;
    /** Same scale as the wired 12 V starter circuit ({@code simulation/electric/StarterCircuit#JOULES_PER_FE}). */
    public static final double JOULES_PER_FE = 0.6;

    public EngineUpgrades {
        insulation = Math.max(0, Math.min(EngineUpgrade.INSULATION.maxCount(), insulation));
    }

    /** Multiplier on everything the engine sounds like (client volume). */
    public double soundFactor() {
        return Math.pow(INSULATION_SOUND_FACTOR, insulation);
    }

    /** Multiplier on the engine's cooling (W/K). */
    public double coolingFactor() {
        return (airCooling ? AIR_COOLING_FACTOR : 1.0) * (1.0 - INSULATION_COOLING_LOSS * insulation);
    }

    /** Multiplier on combustion torque at a speed. */
    public double torqueFactor(double rpm, double redlineRpm) {
        if (!turbocharger || redlineRpm <= 0) {
            return 1.0;
        }
        double low = Math.max(0, Math.min(1, 1.0 - rpm / redlineRpm));
        return 1.0 + TURBO_LOW_RPM_BOOST * low;
    }

    /** Multiplier on fuel per unit of combustion work, by load (combustion torque / peak torque). */
    public double fuelFactor(double loadFraction) {
        if (!turbocharger) {
            return 1.0;
        }
        double t = (loadFraction - TURBO_PART_LOAD) / (TURBO_FULL_LOAD - TURBO_PART_LOAD);
        t = Math.max(0, Math.min(1, t));
        return TURBO_PART_LOAD_FUEL + (TURBO_FULL_LOAD_FUEL - TURBO_PART_LOAD_FUEL) * t;
    }

    /** Multiplier on combustion heat into the coolant. */
    public double heatFactor() {
        return turbocharger ? TURBO_HEAT_FACTOR : 1.0;
    }

    /** Multiplier on wear and oil use. */
    public double wearFactor() {
        return turbocharger ? TURBO_WEAR_FACTOR : 1.0;
    }

    /** Shaft torque the built-in alternator takes at a speed (constant power, capped at low speed), N·m. */
    public double alternatorTorqueNm(double rpm, double idleRpm) {
        if (!alternator || rpm <= 0) {
            return 0;
        }
        double omega = EngineUnits.rpmToRadPerSec(Math.max(rpm, idleRpm));
        return ALTERNATOR_SHAFT_W / omega;
    }

    /** FE per tick the built-in alternator delivers to the starter buffer for a tick at {@code rpm}. */
    public double alternatorFePerTick(double rpm, double idleRpm) {
        if (!alternator || rpm <= 0) {
            return 0;
        }
        double shaftW = alternatorTorqueNm(rpm, idleRpm) * EngineUnits.rpmToRadPerSec(rpm);
        return shaftW * ALTERNATOR_EFFICIENCY * EngineUnits.SECONDS_PER_TICK / JOULES_PER_FE;
    }
}
