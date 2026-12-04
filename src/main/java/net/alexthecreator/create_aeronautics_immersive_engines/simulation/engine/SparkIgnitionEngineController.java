package net.alexthecreator.create_aeronautics_immersive_engines.simulation.engine;

/**
 * Gasoline (spark-ignition) engine: fires whenever it turns fast enough and is fueled, regardless of temperature.
 * Used by the Simple 4 Stroke I4 gasoline Engine.
 */
public class SparkIgnitionEngineController extends EngineController {
    public SparkIgnitionEngineController(EngineDefinition definition) {
        super(definition);
    }

    @Override
    protected boolean ignitionPossible(double rpm, double temperatureC) {
        return rpm >= definition.minFiringRpm();
    }
}
