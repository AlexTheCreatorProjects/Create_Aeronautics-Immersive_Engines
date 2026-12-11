package net.alexthecreator.immersive_engines.simulation.engine;

/**
 * External cooling loop (Prerelease6), pure and unit-tested. An engine with ports in the External Cooling group takes
 * <b>Coolant</b> in, heats it and gives it back as <b>Hot Coolant</b>; a Radiator multiblock turns Hot Coolant back into
 * Coolant. Pipes and pumps (Create) move the fluids between them.
 *
 * <ul>
 *   <li>Each mB of coolant carries {@value #JOULES_PER_MB} J from the engine to the radiator (≈ heating it by 55 K).</li>
 *   <li>Engine side: the loop takes {@code K·(T − T_coolant)} with K = {@value #ENGINE_W_PER_K} W/K and the coolant at
 *       ambient + {@value #COOLANT_ABOVE_AMBIENT_C} °C, on top of the engine's own cooling (I4: 140 W/K) — about 8 kW
 *       at 110 °C, enough to hold the I4 at full load. It only works while there is Coolant to take in <b>and</b> room
 *       for the Hot Coolant it gives back (≈ 2 mB per tick at that rate).</li>
 *   <li>Radiator: rejects up to {@value #RADIATOR_W} W, i.e. turns ≈ 2.5 mB of Hot Coolant per tick back into Coolant —
 *       one radiator per hard-working engine.</li>
 * </ul>
 */
public final class ExternalCooling {
    public static final double JOULES_PER_MB = 200.0;
    public static final double ENGINE_W_PER_K = 100.0;
    public static final double COOLANT_ABOVE_AMBIENT_C = 10.0;
    public static final double RADIATOR_W = 10_000.0;

    private ExternalCooling() {
    }

    /** Heat the loop would take from an engine at {@code engineC} (W, ≥ 0), with enough coolant available. */
    public static double engineDemandW(double engineC, double ambientC) {
        return Math.max(0, ENGINE_W_PER_K * (engineC - (ambientC + COOLANT_ABOVE_AMBIENT_C)));
    }

    /** Coolant (mB) needed to carry {@code joules}. */
    public static double coolantMbFor(double joules) {
        return joules / JOULES_PER_MB;
    }

    /** Hot Coolant (mB) a radiator can cool back per tick. */
    public static double radiatorMbPerTick() {
        return RADIATOR_W * EngineUnits.SECONDS_PER_TICK / JOULES_PER_MB;
    }
}
