package net.alexthecreator.create_aeronautics_immersive_engines.client.render.animation;

import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.engine.EngineState;

/**
 * CLIENT ONLY. Everything an engine part animation may depend on, for one frame. All values come from the engine
 * controller's synced client copy (state, RPM, load) — animations never affect the simulation.
 *
 * @param crankAngle       true crankshaft angle, radians (grows continuously; wraps every 1000 turns)
 * @param visualCrankAngle crank angle slowed by the engine's visual speed factor, radians. <b>Use this one</b> for
 *                         motion that follows the crank: real crank speeds (13–110 rev/s) strobe at normal frame
 *                         rates. Parts that use it stay in step with each other.
 * @param state            synced engine state (CRANKING, RUNNING, …)
 * @param stateSeconds     seconds since {@code state} last changed (interpolated); e.g. ease a starter pinion in
 * @param rpm              synced crank speed
 * @param load             combustion torque / peak torque, 0..1
 * @param partialTick      frame interpolation, 0..1
 */
public record EngineAnimationContext(double crankAngle, double visualCrankAngle, EngineState state,
                                     double stateSeconds, double rpm, double load, float partialTick) {

    public static EngineAnimationContext of(EngineControllerBlockEntity engine, float partialTick, float visualSpeedFactor) {
        double crank = engine.getCrankAngle(partialTick);
        return new EngineAnimationContext(crank, crank * visualSpeedFactor, engine.getClientState(),
                engine.getClientStateSeconds(partialTick), engine.getClientRpm(), engine.getClientLoad(), partialTick);
    }

    public boolean isCranking() {
        return state == EngineState.CRANKING;
    }

    public boolean isRunning() {
        return state == EngineState.RUNNING;
    }

    /** CRANKING, RUNNING or STOPPING. */
    public boolean isActive() {
        return state.isActive();
    }
}
