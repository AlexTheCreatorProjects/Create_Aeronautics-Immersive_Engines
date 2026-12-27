package net.alexthecreator.immersive_engines.api.engine;

import net.alexthecreator.immersive_engines.simulation.engine.CompressionIgnitionEngineController;
import net.alexthecreator.immersive_engines.simulation.engine.ElectricMotorController;
import net.alexthecreator.immersive_engines.simulation.engine.EngineController;
import net.alexthecreator.immersive_engines.simulation.engine.SparkIgnitionEngineController;

import java.util.function.Function;

/**
 * The built-in engine runtimes, for {@link EngineType.Builder#engine}. A runtime simulates one engine from its
 * {@link EngineDefinition}; pick the one that matches how the engine burns its fuel and tune it through the definition.
 */
public final class EngineRuntimes {
    /** Petrol-like: spark ignition, throttle plate, fires as soon as the starter turns it over. */
    public static final Function<EngineDefinition, EngineController> SPARK_IGNITION = SparkIgnitionEngineController::new;
    /** Diesel-like: compression ignition, governed speed, fires after an ignition delay that depends on its temperature. */
    public static final Function<EngineDefinition, EngineController> COMPRESSION_IGNITION = CompressionIgnitionEngineController::new;
    /** Electric motor: runs on its energy buffer (use {@link EngineType.Builder#electric}). */
    public static final Function<EngineDefinition, EngineController> ELECTRIC = ElectricMotorController::new;

    private EngineRuntimes() {
    }

    /** Compression ignition with a longer (or shorter) ignition delay, e.g. 3 for the Gigantic Marine Diesel. */
    public static Function<EngineDefinition, EngineController> compressionIgnition(double ignitionDelayScale) {
        return definition -> new CompressionIgnitionEngineController(definition, ignitionDelayScale);
    }
}
