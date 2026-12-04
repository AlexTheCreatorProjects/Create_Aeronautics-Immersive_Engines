package net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AutomaticClutchLogicTest {
    private static final double T = 4000;
    private static final double R = 3600;

    @Test
    void staysEngagedUpToTheThresholdAndTripsAboveIt() {
        assertTrue(AutomaticClutchLogic.nextEngaged(true, 4000, 0, 5, T, R));
        assertFalse(AutomaticClutchLogic.nextEngaged(true, 4001, 0, 5, T, R));
    }

    @Test
    void reconnectNeedsReengageSpeedAndMinimumOffTime() {
        int minOff = AutomaticClutchLogic.MIN_DISENGAGED_TICKS;
        assertFalse(AutomaticClutchLogic.nextEngaged(false, 3900, 0, minOff, T, R), "between the two speeds");
        assertFalse(AutomaticClutchLogic.nextEngaged(false, 3000, 0, minOff - 1, T, R), "too soon");
        assertTrue(AutomaticClutchLogic.nextEngaged(false, 3599, 3000, minOff, T, R));
        assertFalse(AutomaticClutchLogic.nextEngaged(false, 1000, 3700, minOff, T, R), "either side still fast");
    }

    @Test
    void doesNotChatterAroundTheThreshold() {
        boolean engaged = true;
        int changes = 0;
        int inState = 100;
        for (int tick = 0; tick < 400; tick++) {
            double speed = T + (tick % 2 == 0 ? 50 : -50);
            boolean next = AutomaticClutchLogic.nextEngaged(engaged, speed, speed, inState, T, R);
            inState = next != engaged ? 0 : inState + 1;
            changes += next != engaged ? 1 : 0;
            engaged = next;
        }
        assertEquals(1, changes);
        assertFalse(engaged);
    }

    @Test
    void typedValuesAreClamped() {
        assertEquals(AutomaticClutchLogic.MAX_THRESHOLD_RPM, AutomaticClutchLogic.clampThreshold(99_999));
        assertEquals(AutomaticClutchLogic.MIN_THRESHOLD_RPM, AutomaticClutchLogic.clampThreshold(0));
        assertEquals(2900, AutomaticClutchLogic.clampReconnect(5000, 3000), "re-engage must stay below the disengage speed");
        assertEquals(0, AutomaticClutchLogic.clampReconnect(-5, 3000));
        assertEquals(1234, AutomaticClutchLogic.clampReconnect(1234, 3000));
    }
}
