package net.alexthecreator.immersive_engines.simulation.engine;

import java.util.Locale;

/**
 * Engine parts that wear individually (Prerelease12.7), shown and repaired one by one in the universal maintenance
 * screen. Ordinals are synced to that screen and used as button ids; names are saved: never reorder or rename.
 */
public enum EnginePart {
    /** Pistons, bearings, crank (the condition of earlier versions): torque, friction, seizing. */
    ENGINE_BLOCK,
    /** Pump, hoses, radiator core: how well the engine sheds heat. Worn fast when run close to overheating. */
    COOLING,
    /** Pumps, lines, injectors: power and fuel economy. Clogged faster by exhaust deposits. Combustion engines only. */
    FUEL_SYSTEM,
    /** Starter motor: cranking torque. Worn by cranking. Engines with an electric starter only. */
    STARTER;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
