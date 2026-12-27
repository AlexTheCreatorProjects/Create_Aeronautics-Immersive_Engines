package net.alexthecreator.immersive_engines.simulation.engine;

import net.alexthecreator.immersive_engines.api.engine.EngineDefinition;
import net.alexthecreator.immersive_engines.api.engine.EngineState;
import net.alexthecreator.immersive_engines.block.custom.EnginePortMode;

/**
 * Redstone behaviour of Engine Ports (pure, unit-tested). Signal levels are vanilla 0..15.
 *
 * <h2>Control</h2>
 * <ul>
 *   <li>Start/stop: <b>edge-triggered</b> on the strongest signal of all start/stop ports. A rising edge (0 → &gt;0)
 *       requests a start, a falling edge (&gt;0 → 0) a stop. A steady signal does nothing, so a failed start (no fuel)
 *       or a stall is not retried every tick, and the GUI/computer can still start or stop the engine in between.
 *       The last level is saved, so reloading does not fire an edge; the first reading after formation or after the
 *       first start/stop port appears only sets the baseline.</li>
 *   <li>Throttle: <b>level-based</b>, throttle = strongest signal / 15 while at least one throttle port is formed.
 *       Redstone then owns the throttle: GUI and computer throttle commands are refused.</li>
 * </ul>
 *
 * <h2>Output</h2>
 * See {@link EnginePortMode} for each channel's mapping. Levels are recomputed at most every
 * {@link #OUTPUT_INTERVAL_TICKS} and written only when they change.
 */
public final class EngineRedstone {
    public static final int OUTPUT_INTERVAL_TICKS = 4;

    private EngineRedstone() {
    }

    public enum Action { NONE, START, STOP }

    /** Rising/falling edge detection with a saved baseline. Level −1 = no start/stop port present. */
    public static final class StartStopEdge {
        private int last = -1;

        public Action update(int level) {
            int previous = last;
            last = level;
            if (level < 0 || previous < 0) {
                return Action.NONE; // no port, or first reading: baseline only
            }
            if (previous == 0 && level > 0) {
                return Action.START;
            }
            if (previous > 0 && level == 0) {
                return Action.STOP;
            }
            return Action.NONE;
        }

        public int last() {
            return last;
        }

        public void restore(int level) {
            last = Math.max(-1, Math.min(15, level));
        }

        public void reset() {
            last = -1;
        }
    }

    public static double throttleFor(int signal) {
        return Math.max(0, Math.min(15, signal)) / 15.0;
    }

    /** 0 for value ≤ 0, else ceil(15 · value / max) clamped to 1..15. */
    public static int proportional(double value, double max) {
        if (!(value > 0) || !(max > 0)) {
            return 0;
        }
        return (int) Math.max(1, Math.min(15, Math.ceil(15.0 * value / max)));
    }

    /** Like a comparator reading a container: 0 empty, else 1 + floor(14 · fill), so full = 15. */
    public static int fillLevel(int amount, int capacity) {
        if (amount <= 0 || capacity <= 0) {
            return 0;
        }
        return 1 + (int) Math.floor(14.0 * Math.min(1.0, (double) amount / capacity));
    }

    /** Output level of a redstone-output port mode (0 for other modes). Temperature: 0 at the ambient temperature, 15 at overheating. */
    public static int outputLevel(EnginePortMode mode, EngineState state, double rpm, double shaftTorqueNm,
                                  double temperatureC, double ambientC, int fuelMb, int fuelCapacityMb, EngineDefinition def) {
        return switch (mode) {
            case REDSTONE_OUTPUT_RUNNING -> state == EngineState.RUNNING ? 15 : 0;
            case REDSTONE_OUTPUT_RPM -> proportional(rpm, def.redlineRpm());
            case REDSTONE_OUTPUT_LOAD -> proportional(shaftTorqueNm, def.peakTorqueNm());
            case REDSTONE_OUTPUT_TEMPERATURE -> proportional(temperatureC - ambientC, def.overheatC() - ambientC);
            case REDSTONE_OUTPUT_FUEL -> fillLevel(fuelMb, fuelCapacityMb);
            default -> 0;
        };
    }
}
