package net.alexthecreator.create_aeronautics_immersive_engines.simulation.engine;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EngineRedstoneTest {
    @Test
    void startStopIsEdgeTriggeredWithABaseline() {
        EngineRedstone.StartStopEdge edge = new EngineRedstone.StartStopEdge();
        assertEquals(EngineRedstone.Action.NONE, edge.update(15), "first reading only sets the baseline");
        assertEquals(EngineRedstone.Action.NONE, edge.update(15), "steady signal does nothing");
        assertEquals(EngineRedstone.Action.NONE, edge.update(7), "level change while on is not an edge");
        assertEquals(EngineRedstone.Action.STOP, edge.update(0));
        assertEquals(EngineRedstone.Action.NONE, edge.update(0));
        assertEquals(EngineRedstone.Action.START, edge.update(3));
        assertEquals(EngineRedstone.Action.NONE, edge.update(-1), "port removed");
        assertEquals(EngineRedstone.Action.NONE, edge.update(0), "port re-added: baseline again");
    }

    @Test
    void restoredBaselineDoesNotFireOnReload() {
        EngineRedstone.StartStopEdge edge = new EngineRedstone.StartStopEdge();
        edge.restore(15);
        assertEquals(EngineRedstone.Action.NONE, edge.update(15));
        edge.restore(99);
        assertEquals(15, edge.last());
    }

    @Test
    void levels() {
        assertEquals(0.0, EngineRedstone.throttleFor(0));
        assertEquals(1.0, EngineRedstone.throttleFor(15));
        assertEquals(1.0, EngineRedstone.throttleFor(40));
        assertEquals(0, EngineRedstone.proportional(0, 6500));
        assertEquals(1, EngineRedstone.proportional(1, 6500), "any non-zero value shows at least 1");
        assertEquals(15, EngineRedstone.proportional(6500, 6500));
        assertEquals(15, EngineRedstone.proportional(9000, 6500));
        assertEquals(8, EngineRedstone.proportional(3250, 6500));
        assertEquals(0, EngineRedstone.fillLevel(0, 4000));
        assertEquals(1, EngineRedstone.fillLevel(1, 4000));
        assertEquals(15, EngineRedstone.fillLevel(4000, 4000));
    }
}
