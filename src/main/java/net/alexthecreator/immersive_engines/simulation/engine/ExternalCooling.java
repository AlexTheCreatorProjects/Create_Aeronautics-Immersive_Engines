package net.alexthecreator.immersive_engines.simulation.engine;

import net.alexthecreator.immersive_engines.api.engine.EngineDefinition;
import net.alexthecreator.immersive_engines.api.engine.EngineUnits;

/**
 * External cooling loop, pure and unit-tested. An engine with ports in the External
 * Cooling group takes <b>Coolant</b> in, heats it and gives it back as <b>Hot Coolant</b>; a Radiator multiblock turns
 * Hot Coolant back into Coolant. Pipes and pumps (Create) move the fluids between them.
 *
 * <ul>
 *   <li>Each mB of coolant carries {@value #JOULES_PER_MB} J from the engine to the radiator.</li>
 *   <li>Engine side: the loop takes {@code K·(T − T_coolant)} with K = {@value #ENGINE_W_PER_K} W/K and the coolant at
 *       ambient + {@value #COOLANT_ABOVE_AMBIENT_C} °C, on top of the engine's own cooling (I4: 140 W/K) — about
 *       32 kW at 110 °C, so even an I4 with Turbocharger and 4 Insulation (≈ 25 kW of heat at full load) stays near
 *       75 °C. Scales with the engine temperature. It only works while there is Coolant to take in <b>and</b> room for
 *       the Hot Coolant it gives back.</li>
 *   <li>Radiator: rejects {@code K_r·(T_hot − T_ambient)·airflow} with K_r = {@value #RADIATOR_W_PER_K} W/K and the
 *       hot coolant at {@value #HOT_COOLANT_C} °C — 21 kW at 20 °C in still air (≈ 2.6 mB per tick), more in cold
 *       air or on a moving ship.</li>
 *   <li>Airflow (Sable): on a moving sub-level the air speed multiplies air-side cooling (the engine's own cooling and
 *       the radiator) by {@code 1 + min(v, }{@value #AIRFLOW_MAX_MS}{@code ) / }{@value #AIRFLOW_REF_MS} — × 2 at
 *       30 m/s, at most × 3.</li>
 * </ul>
 */
public final class ExternalCooling {
    public static final double JOULES_PER_MB = 400.0;
    public static final double ENGINE_W_PER_K = 400.0;
    public static final double COOLANT_ABOVE_AMBIENT_C = 10.0;
    public static final double HOT_COOLANT_C = 90.0;
    public static final double RADIATOR_W_PER_K = 300.0;
    public static final double AIRFLOW_REF_MS = 30.0;
    public static final double AIRFLOW_MAX_MS = 60.0;

    private ExternalCooling() {
    }

    /** Heat the loop would take from an engine at {@code engineC} (W, ≥ 0), with enough coolant available. */
    public static double engineDemandW(double engineC, double ambientC) {
        return engineDemandW(engineC, ambientC, 1.0);
    }

    /**
     * As above for an engine whose water jacket is {@code sizeScale} times an I4's ({@link #sizeScale}).
     */
    public static double engineDemandW(double engineC, double ambientC, double sizeScale) {
        return Math.max(0, ENGINE_W_PER_K * sizeScale * (engineC - (ambientC + COOLANT_ABOVE_AMBIENT_C)));
    }

    /**
     * How much larger an engine's coolant transfer is than an I4's: its own cooling over the I4 diesel's 160 W/K, never
     * below 1 (both I4s: 1).
     */
    public static double sizeScale(EngineDefinition definition) {
        return Math.max(1.0, definition.coolingWattsPerKelvin() / 160.0);
    }

    /** Coolant (mB) needed to carry {@code joules}. */
    public static double coolantMbFor(double joules) {
        return joules / JOULES_PER_MB;
    }

    /** Multiplier on air-side cooling for an air speed of {@code speedMs} (m/s, relative to the air); 1 at rest. */
    public static double airflowFactor(double speedMs) {
        if (!(speedMs > 0)) {
            return 1.0;
        }
        return 1.0 + Math.min(speedMs, AIRFLOW_MAX_MS) / AIRFLOW_REF_MS;
    }

    /** Heat a radiator can reject (W, ≥ 0) at this ambient temperature and airflow factor. */
    public static double radiatorW(double ambientC, double airflowFactor) {
        return Math.max(0, RADIATOR_W_PER_K * (HOT_COOLANT_C - ambientC)) * airflowFactor;
    }

    /** Hot Coolant (mB) a radiator can cool back per tick. */
    public static double radiatorMbPerTick(double ambientC, double airflowFactor) {
        return radiatorW(ambientC, airflowFactor) * EngineUnits.SECONDS_PER_TICK / JOULES_PER_MB;
    }
}
