package net.alexthecreator.immersive_engines.api.engine;

import net.alexthecreator.immersive_engines.simulation.engine.EngineUpgrades;
import java.util.Locale;

/**
 * Engine upgrade types. Each is an item placed into one of the engine controller's
 * {@link EngineUpgrades#SLOTS} upgrade slots; one slot per type, at most {@link #maxCount()} of a type. The effects are
 * in {@link EngineUpgrades}. Serialized names are item ids (without "_upgrade") — never rename them.
 */
public enum EngineUpgrade {
    /** Quieter engine; stacks. */
    INSULATION(4),
    /** Stronger passive cooling. */
    AIR_COOLING(1),
    /** More low-speed torque; frugal at part load, thirsty at full load; hotter and more wear. */
    TURBOCHARGER(1),
    /** Constant small load that recharges the starter buffer while running. */
    ALTERNATOR(1);

    private final int maxCount;

    EngineUpgrade(int maxCount) {
        this.maxCount = maxCount;
    }

    public int maxCount() {
        return maxCount;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
