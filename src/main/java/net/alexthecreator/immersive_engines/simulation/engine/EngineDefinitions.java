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

    /**
     * Gigantic Marine Diesel (Prerelease12): a slow-running ship engine (8 cylinders in the structure). Very slow (idle 120,
     * governed up to 540, redline 600 RPM) with enormous torque (12 000 N·m @ 350 RPM, ≈ 500 kW): a gearbox in HEAVY_DUTY
     * clutch mode brings it to propeller speed (9× ≈ 4900 RPM). No starter: it must be turned past 60 RPM by the
     * drivetrain (another engine through a gearbox) and, being a big cold diesel, keeps needing that for a while (3× the
     * diesel ignition delay: ≈ 9 s at 20 °C). Huge resistance (300 N·m static, 12 N·m per rad/s, 250 N·m pumping) and
     * flywheel (300 kg·m²). About 38 mB/s at full power, and much heat (Prerelease12.3: 50 % of the fuel energy to the coolant, own cooling 600 W/K);
     * the rest needs several Radiators (its coolant transfer is 3.75× an I4's, see {@code ExternalCooling#sizeScale}).
     */
    public static final EngineDefinition GIGANTIC_MARINE_DIESEL = new EngineDefinition(
            120, 600, 60, 60, 100, 70,
            12_000, 350, 500, 0.4,
            0, 0.12, 6.0,
            300.0, 12.0,
            250.0, 150.0, 300.0,
            215, 0.84,
            0, 0, 0, 40, 600,
            0.50, 600, 600_000,
            120, 90);

    /**
     * Electric Engine (Prerelease12.5), a 3×3×3 motor: 200 N·m from standstill falling with speed (≈ 48 kW at
     * 3500 RPM), redline 6500, no idle (lever 0 = no torque), never stalls. Energy (Prerelease12.6): 1 FE =
     * 10 J, 92 % efficient; the engine type turns each fuel unit into 100 FE, so "BSFC" = 3.6 MJ / 1000 J / 0.92 = 3913
     * units per shaft kWh (≈ 260 FE/tick at 48 kW). Losses heat it a little.
     */
    public static final EngineDefinition ELECTRIC_MOTOR = new EngineDefinition(
            20, 6500, 300, 0, 10, 0,
            200, 0, 6000, 0.3,
            0, 0, 0,
            1.0, 0.01,
            0, 0, 0.15,
            3_913, 1.0,
            0, 0, 0, 0, 1,
            0.09, 250, 60_000,
            120, 90);

    /**
     * Turbofan (Prerelease12.5; airliner-like speeds since 12.6): the displayed RPM is the fan (N1) speed: idle 1000,
     * full power ≈ 4000, limiter from 4400, redline 4600; 400 N·m near the top (≈ 165 kW). A heavy spool (4 kg·m²): it
     * takes several seconds to light up and spool up, and long to run down. Electric starter. Its fan (thrust model in
     * {@code IEEngineTypes}) takes the power and makes the thrust. Thirsty (420 g/kWh); most heat leaves with the exhaust.
     */
    public static final EngineDefinition TURBOFAN = new EngineDefinition(
            1000, 4600, 200, 350, 700, 550,
            400, 3800, 3500, 0.25,
            4600, 0.10, 2.0,
            3.0, 0.01,
            2.0, 0.5, 4.0,
            420, 0.83,
            60, 1500, 150, 60, 900,
            0.15, 400, 80_000,
            130, 100);
}
