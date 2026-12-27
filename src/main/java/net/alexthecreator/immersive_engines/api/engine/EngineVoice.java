package net.alexthecreator.immersive_engines.api.engine;

/**
 * The character of an engine's live synthesized sound (used on the client by the engine synth). Pure numbers, so an
 * {@link EngineType} can carry one; use a preset ({@link #GASOLINE}, {@link #DIESEL}, ...) or tune your own.
 *
 * @param pulseDegrees     crank degrees an exhaust pulse lasts
 * @param headerMs         header pipe length as a delay (its resonance)
 * @param tailPipeMs       tail pipe delay
 * @param mufflerHz        muffler low-pass corner (lower = deeper, duller)
 * @param chamberHz        muffler chamber resonance (the boom)
 * @param chamberGain      how much boom
 * @param idlePulse        combustion pulse strength at no load (0..1; throttled petrol engines are weak at idle,
 *                         unthrottled diesels are not)
 * @param knock            combustion clatter at every firing (a diesel's hard, sudden pressure rise), loudest at light load
 * @param intakeBase       intake hiss without load
 * @param intakeLoad       extra intake hiss at full load
 * @param crankUnevenness  speed dip at every compression while cranking (higher compression = deeper)
 * @param runUnevenness    the same while running (idle lumpiness)
 * @param compressionPuff  the puff of a compression stroke without combustion
 * @param starterRatio     ring gear : pinion (starter motor speed per crank speed)
 * @param kind             what makes the sound: pistons (everything above), or an electric motor or
 *                         turbine voice (then only the starter values are used)
 */
public record EngineVoice(double pulseDegrees, double headerMs, double tailPipeMs, double mufflerHz, double chamberHz,
                    double chamberGain, double idlePulse, double knock, double intakeBase, double intakeLoad,
                    double crankUnevenness, double runUnevenness, double compressionPuff, double starterRatio,
                    Kind kind) {
    /** Sound source. */
    public enum Kind {
        PISTON,
        /** Motor tone and inverter whine rising with speed, louder under load. */
        ELECTRIC,
        /** Spool whine, fan buzz and an exhaust roar growing with speed. */
        TURBINE
    }

    /** Petrol inline-four. */
    public static final EngineVoice GASOLINE = new EngineVoice(120, 3.9, 10.7, 1100, 130, 0.35, 0.4, 0, 0.02, 0.06, 0.28, 0.025, 0.16, 12, Kind.PISTON);
    /** Diesel inline-four: clatter, deeper and lumpier, constant intake roar, heavy slow cranking. */
    public static final EngineVoice DIESEL = new EngineVoice(140, 4.6, 13.5, 750, 95, 0.5, 0.65, 1.0, 0.045, 0.015, 0.4, 0.045, 0.24, 10, Kind.PISTON);
    /**
     * Gigantic Marine Diesel: the diesel voice made heavier: longer pulses, bigger pipes, a deeper
     * muffler and chamber with more boom, stronger clatter and compression puffs, lumpier.
     */
    public static final EngineVoice MARINE_DIESEL = new EngineVoice(155, 7.0, 21.0, 480, 62, 0.75, 0.75, 1.2, 0.05, 0.02, 0.45, 0.06, 0.32, 10, Kind.PISTON);
    /** Electric Engine. */
    public static final EngineVoice ELECTRIC = new EngineVoice(140, 4.6, 13.5, 750, 95, 0.5, 0.65, 0, 0.045, 0.015, 0.4, 0.045, 0.24, 10, Kind.ELECTRIC);
    /** Turbofan. */
    public static final EngineVoice TURBINE = new EngineVoice(140, 4.6, 13.5, 750, 95, 0.5, 0.65, 0, 0.045, 0.015, 0.4, 0.045, 0.24, 8, Kind.TURBINE);
}
