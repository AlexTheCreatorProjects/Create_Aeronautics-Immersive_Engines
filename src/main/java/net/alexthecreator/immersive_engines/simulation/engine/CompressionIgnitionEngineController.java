package net.alexthecreator.immersive_engines.simulation.engine;

import net.alexthecreator.immersive_engines.api.engine.EngineDefinition;
import net.alexthecreator.immersive_engines.api.engine.EngineState;

/**
 * Diesel (compression-ignition) engine. Differences from {@link SparkIgnitionEngineController}, all in its
 * {@link EngineDefinition} except the governor:
 * <ul>
 *   <li>No throttle plate ({@code throttleFlowRpm = 0}): the lever sets the injected fuel quantity, torque follows it
 *       directly, and the (small) pumping loss does not depend on it, so it brakes little when the fuel is cut.</li>
 *   <li>All-speed governor (this class): the lever sets a target speed between idle and the start of the limiter band;
 *       the injection pump gives {@code idleBaseThrottle} at the target plus {@code idleGovernorGain} per unit of
 *       relative under-speed, up to full fuel. Unloaded it settles just below the target; loaded it holds the speed and
 *       gives full fuel when the load is more than it can carry (then it lugs down like any engine).</li>
 *   <li>Ignites by compression: fires from {@code minFiringRpm} on, without a spark, but only once cranking has heated
 *       the cylinders ({@link #ignitionDelayTicks}): 3 s at 20 °C, 5 s at 0 °C, 7 s in frost, ½ s warm.</li>
 * </ul>
 * The player's lever ({@link #throttle()}) stays the power demand the drivetrain sees (automatic gearboxes).
 */
public class CompressionIgnitionEngineController extends EngineController {
    /** Cranking ticks before the first firing at 20 °C. */
    public static final int COLD_IGNITION_TICKS = 60;
    /** ... from 70 °C (a warm engine). */
    public static final int WARM_IGNITION_TICKS = 10;
    /** ... at −20 °C and below (frost). */
    public static final int FROST_IGNITION_TICKS = 140;

    /** Multiplier on {@link #ignitionDelayTicks} (big engines need much longer to heat their cylinders). */
    private final double ignitionDelayScale;

    public CompressionIgnitionEngineController(EngineDefinition definition) {
        this(definition, 1.0);
    }

    public CompressionIgnitionEngineController(EngineDefinition definition, double ignitionDelayScale) {
        super(definition);
        this.ignitionDelayScale = ignitionDelayScale;
    }

    /** This engine's cranking ticks before the first firing at {@code temperatureC}. */
    public int ignitionDelayTicksFor(double temperatureC) {
        return (int) Math.round(ignitionDelayTicks(temperatureC) * ignitionDelayScale);
    }

    @Override
    protected boolean ignitionPossible(double rpm, double temperatureC) {
        return rpm >= definition.minFiringRpm()
                && (state() != EngineState.CRANKING || crankTicks() >= ignitionDelayTicksFor(temperatureC));
    }

    /**
     * Cranking ticks before the first firing (longer in the cold): {@value #WARM_IGNITION_TICKS}
     * from 70 °C, {@value #COLD_IGNITION_TICKS} at 20 °C, then 2 more per K colder, at most {@value #FROST_IGNITION_TICKS}
     * (−20 °C). NaN counts as cold.
     */
    public static int ignitionDelayTicks(double temperatureC) {
        if (Double.isNaN(temperatureC)) {
            return COLD_IGNITION_TICKS;
        }
        double ticks = temperatureC >= 20
                ? COLD_IGNITION_TICKS - (COLD_IGNITION_TICKS - WARM_IGNITION_TICKS) * Math.min(1, (temperatureC - 20) / 50)
                : Math.min(FROST_IGNITION_TICKS, COLD_IGNITION_TICKS + 2 * (20 - temperatureC));
        return (int) Math.round(ticks);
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
