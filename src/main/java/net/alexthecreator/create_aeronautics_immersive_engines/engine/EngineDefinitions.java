package net.alexthecreator.create_aeronautics_immersive_engines.engine;

/**
 * Engine type definitions. Values are conservative first-pass gameplay numbers loosely inspired by a small
 * naturally aspirated 1.6 L inline-four; the model is NOT a realistic engine simulation (see EngineController).
 */
public final class EngineDefinitions {
    private EngineDefinitions() {
    }

    /**
     * Simple 4 Stroke I4 gasoline Engine. Resulting behavior (no external load):
     * idle ≈ 750–800 RPM, peak ≈ 140 N·m @ 4000 RPM (≈ 59 kW), rev limiter 6500 RPM; cranking takes ≈ 0.5–1 s
     * at 100 FE/t; idle burns well under 0.1 mB/s, full power about 7–8 mB/s.
     * Thermal steady states (ambient 20 °C): free-revving ≈ 50 °C, half power ≈ 83 °C, sustained full load would
     * exceed the 120 °C overheat limit after roughly 3–4 minutes (load arrives with the drivetrain in Stage 4).
     */
    public static final EngineDefinition GASOLINE_I4 = new EngineDefinition(
            800, 6500, 250, 600, 350,
            140, 4000, 4500, 0.3,
            0.1, 1.0,
            8.0, 0.02, 0.25,
            300, 0.74,
            60, 400, 100, 10, 100,
            0.3, 140, 24000,
            120, 90);
}
