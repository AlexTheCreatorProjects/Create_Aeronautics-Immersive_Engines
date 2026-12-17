package net.alexthecreator.immersive_engines.simulation.engine;

/**
 * Engine type definitions. Values are conservative first-pass gameplay numbers loosely inspired by a small
 * naturally aspirated 1.6 L inline-four; the model is NOT a realistic engine simulation (see EngineController).
 */
public final class EngineDefinitions {
    private EngineDefinitions() {
    }

    /**
     * Simple 4 Stroke I4 gasoline Engine. Resulting behavior:
     * idle ≈ 750–800 RPM; peak ≈ 140 N·m @ 4000 RPM; soft rev limiter 6200–6500 RPM.
     * Heavy crank/flywheel (1.2 kg·m², tuned after user feedback "should feel like a gas engine, not an electric
     * one"): start (cranking → RUNNING) ≈ 2.5 s at 100 FE/t; idle → ~5900 RPM at full throttle, unloaded, ≈ 6 s.
     * Closed-throttle pumping loss keeps the coast-down from full speed after "stop" at ≈ 12–13 s (as before).
     * Part throttle is air-flow limited (throttleFlowRpm = 6500), so the unloaded speed follows the throttle smoothly:
     * ≈ 1800 RPM at 10 %, ≈ 3400 at 20 %, ≈ 5300 at 40 %; idle ≈ 780 RPM.
     * Without a load (Stage 3) the engine only overcomes its own friction: full throttle settles near 6300 RPM with
     * ≈ 14 kW combustion power and ≈ 1.5–2 mB/s. Under full load (Stage 4+) it delivers up to ≈ 60–70 kW at
     * ≈ 7–8 mB/s. Idle stays below 0.4 mB/s (unit-tested).
     * Thermal steady states (ambient 20 °C): free-revving ≈ 50 °C, half power ≈ 83 °C, sustained full load would
     * exceed the 120 °C overheat limit after roughly 3–4 minutes (load arrives with the drivetrain in Stage 4).
     */
    public static final EngineDefinition GASOLINE_I4 = new EngineDefinition(
            800, 6500, 300, 250, 600, 350,
            140, 4000, 4500, 0.3,
            6500, 0.04, 0.3,
            8.0, 0.02,
            20.0, 12.0, 1.2,
            300, 0.74,
            60, 400, 100, 10, 100,
            0.3, 140, 24000,
            120, 90);

    /**
     * Simple 4 Stroke I4 Diesel Engine (Prerelease11), loosely a small 2 L turbo-less diesel: no throttle plate
     * (fuel-quantity control with an all-speed governor, {@link CompressionIgnitionEngineController}), lower revs
     * (idle 700, limiter from 4200, redline 4500), more torque low down (230 N·m @ 2000 RPM, flat curve), heavier crank,
     * stronger starter (compression; one full failed crank, 180 ticks × 100 FE, fits the 20 000 FE buffer; long cold cranking, see CompressionIgnitionEngineController), about 25 % less fuel per kWh than the gasoline I4 (BSFC 225 g/kWh, density 0.84),
     * little engine braking (constant pumping loss). Tuned values are checked in {@code DieselEngineTest}.
     */
    public static final EngineDefinition DIESEL_I4 = new EngineDefinition(
            700, 4500, 300, 200, 500, 350,
            230, 2000, 3200, 0.35,
            0, 0.10, 8.0,
            12.0, 0.05,
            8.0, 2.5, 1.6,
            225, 0.84,
            110, 350, 100, 20, 180,
            0.28, 160, 30000,
            120, 90);
}
