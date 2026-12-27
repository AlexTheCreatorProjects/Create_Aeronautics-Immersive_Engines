package net.alexthecreator.immersive_engines.simulation.engine;

import net.alexthecreator.immersive_engines.api.engine.EngineNotice;

/**
 * What the world provides to an engine for one tick. Implemented by the controller block entity (server side) and by
 * fakes in unit tests. Keeps the simulation free of Minecraft types.
 */
public interface EngineEnvironment {
    /**
     * Drains up to {@code amountMb} of valid fuel.
     *
     * @param simulate if true, only report how much could be drained
     * @return amount actually (or, when simulating, possibly) drained in mB
     */
    int drainFuel(int amountMb, boolean simulate);

    /** Extracts up to {@code amountFe} for the electric starter; same contract as {@link #drainFuel}. */
    int extractStarterEnergy(int amountFe, boolean simulate);

    /** Puts energy into the starter buffer (built-in alternator upgrade); returns what was accepted. */
    default int receiveStarterEnergy(int amountFe) {
        return 0;
    }

    /**
     * External cooling: takes up to {@code amountMb} of Coolant from the engine's cold side and puts the
     * same amount of Hot Coolant into its hot side; returns how much moved (limited by Coolant and Hot Coolant room).
     */
    default int circulateCoolant(int amountMb) {
        return 0;
    }

    /**
     * Air speed past the engine, m/s: on a moving Sable sub-level its speed relative to the air, else 0.
     * Multiplies the engine's own (air-side) cooling via {@link ExternalCooling#airflowFactor}.
     */
    default double airSpeedMs() {
        return 0;
    }

    /**
     * True when the fuel store holds a fluid this engine does not burn ({@link #drainFuel} then gives nothing): the engine
     * reports {@link EngineNotice#WRONG_FUEL} instead of "no fuel".
     */
    default boolean fuelMismatch() {
        return false;
    }

    /** Ambient temperature for cooling. */
    double ambientTemperatureC();

    /**
     * takes {@code demandMb} of intake air (optional, other mods' air) and returns the share supplied,
     * 0..1. Default: none (the engine breathes on its own).
     */
    default double supplyIntakeAir(double demandMb) {
        return 0;
    }

    /** Exhaust gas made this tick, mB (optional, other mods' exhaust fluid). Default: vented. */
    default void emitExhaust(double mb) {
    }
}
