package net.alexthecreator.immersive_engines.api.engine;

import net.alexthecreator.immersive_engines.simulation.engine.EngineController;

/**
 * Engine operating states. Transitions (all decided server-side by {@link EngineController}):
 *
 * <pre>
 *  STOPPED ──start──► CRANKING ──rpm ≥ running threshold──► RUNNING
 *  STALLED ──start──►    │                                    │  │
 *  FAULTED ──start (cooled)─►                                 │  └─ rpm < stall threshold ──► STALLED
 *                        └─ crank timeout ──► STALLED         └─ temperature ≥ overheat ──► FAULTED
 *  CRANKING/RUNNING ──stop──► STOPPING ──rpm = 0──► STOPPED
 *  any ──structure lost──► STOPPED (immediately, rpm = 0)
 * </pre>
 * STALLED and FAULTED are "stopped with a reason": no combustion, the engine spins down and stays in that state
 * until the player starts it again (FAULTED only once cooled below the restart temperature).
 */
public enum EngineState {
    STOPPED,
    /** Starter engaged; the engine fires once above the minimum firing speed. */
    CRANKING,
    RUNNING,
    /** Combustion cut by the player; spinning down. */
    STOPPING,
    /** Stopped unexpectedly (failed start, too much load, out of fuel). */
    STALLED,
    /** Overheated; combustion cut until cooled. */
    FAULTED;

    public boolean isCombustionAllowed() {
        return this == CRANKING || this == RUNNING;
    }

    public boolean isActive() {
        return this == CRANKING || this == RUNNING || this == STOPPING;
    }
}
