package net.alexthecreator.create_aeronautics_immersive_engines.client.render;

import net.alexthecreator.create_aeronautics_immersive_engines.simulation.engine.EngineState;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EngineVibrationTest {
    @Test
    void stillWhenNotTurningUnderItsOwnPower() {
        for (EngineState state : new EngineState[]{EngineState.STOPPED, EngineState.STALLED, EngineState.FAULTED}) {
            assertEquals(0.0F, EngineVibration.offset(state, 1.0, 3.0, new Vector3f(1, 1, 1)).length(), 0.0F, state.name());
        }
    }

    @Test
    void boundedAndGrowingWithLoad() {
        float idle = EngineVibration.amplitude(EngineState.RUNNING, 0.0);
        float full = EngineVibration.amplitude(EngineState.RUNNING, 1.0);
        assertTrue(full > idle && idle > 0);
        assertEquals(full, EngineVibration.amplitude(EngineState.RUNNING, 5.0), 1e-6F, "load is clamped");
        Vector3f v = new Vector3f();
        for (double crank = 0; crank < 50; crank += 0.37) {
            EngineVibration.offset(EngineState.RUNNING, 1.0, crank, v);
            assertTrue(Math.abs(v.x) <= full && Math.abs(v.y) <= full && Math.abs(v.z) <= full);
        }
        assertTrue(full < 1 / 16F, "stays below one model pixel");
    }
}
