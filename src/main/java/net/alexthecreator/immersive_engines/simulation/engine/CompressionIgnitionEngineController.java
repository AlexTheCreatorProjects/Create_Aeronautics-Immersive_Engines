package net.alexthecreator.immersive_engines.simulation.engine;

/**
 * Diesel (compression-ignition) engine (Prerelease11). Differences from {@link SparkIgnitionEngineController}, all in its
 * {@link EngineDefinition} except the governor:
 * <ul>
 *   <li>No throttle plate ({@code throttleFlowRpm = 0}): the lever sets the injected fuel quantity, torque follows it
 *       directly, and the (small) pumping loss does not depend on it, so it brakes little when the fuel is cut.</li>
 *   <li>All-speed governor (this class): the lever sets a target speed between idle and the start of the limiter band;
 *       the injection pump gives {@code idleBaseThrottle} at the target plus {@code idleGovernorGain} per unit of
 *       relative under-speed, up to full fuel. Unloaded it settles just below the target; loaded it holds the speed and
 *       gives full fuel when the load is more than it can carry (then it lugs down like any engine).</li>
 *   <li>Ignites by compression: fires from {@code minFiringRpm} on, without a spark.</li>
 * </ul>
 * The player's lever ({@link #throttle()}) stays the power demand the drivetrain sees (automatic gearboxes).
 */
public class CompressionIgnitionEngineController extends EngineController {
    public CompressionIgnitionEngineController(EngineDefinition definition) {
        super(definition);
    }

    @Override
    protected boolean ignitionPossible(double rpm, double temperatureC) {
        return rpm >= definition.minFiringRpm();
    }

    /** Lever → governed speed: idle at 0, the start of the limiter band at 1. */
    public double governedRpm() {
        double top = definition.redlineRpm() - definition.limiterBandRpm();
        return definition.idleRpm() + throttle() * (top - definition.idleRpm());
    }

    @Override
    protected double fuelOpening(double currentRpm) {
        double target = governedRpm();
        double underSpeed = (target - currentRpm) / target;
        return Math.min(1.0, Math.max(0.0, definition.idleBaseThrottle() + definition.idleGovernorGain() * underSpeed));
    }
}
