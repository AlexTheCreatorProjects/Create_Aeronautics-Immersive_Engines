package net.alexthecreator.create_aeronautics_immersive_engines.network;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AutomaticClutchLogicTest {
    private static final double T = 4000;

    @Test
    void staysEngagedUpToTheThresholdAndTripsAboveIt() {
        assertTrue(AutomaticClutchLogic.nextEngaged(true, 4000, 0, 5, T));
        assertFalse(AutomaticClutchLogic.nextEngaged(true, 4001, 0, 5, T));
    }

    @Test
    void reconnectNeedsHysteresisBandAndMinimumOffTime() {
        int minOff = AutomaticClutchLogic.MIN_DISENGAGED_TICKS;
        // Just below the threshold is not enough (hysteresis band 10 %).
        assertFalse(AutomaticClutchLogic.nextEngaged(false, 3900, 0, minOff, T));
        // Below the band, but too soon.
        assertFalse(AutomaticClutchLogic.nextEngaged(false, 3000, 0, minOff - 1, T));
        // Below the band on both sides and long enough.
        assertTrue(AutomaticClutchLogic.nextEngaged(false, 3599, 3000, minOff, T));
        // Either side still fast keeps it open.
        assertFalse(AutomaticClutchLogic.nextEngaged(false, 1000, 3700, minOff, T));
    }

    @Test
    void doesNotChatterAroundTheThreshold() {
        // Speed oscillating ±50 around the threshold: one trip, then it stays open.
        boolean engaged = true;
        int changes = 0;
        int inState = 100;
        for (int tick = 0; tick < 400; tick++) {
            double speed = T + (tick % 2 == 0 ? 50 : -50);
            boolean next = AutomaticClutchLogic.nextEngaged(engaged, speed, speed, inState, T);
            inState = next != engaged ? 0 : inState + 1;
            changes += next != engaged ? 1 : 0;
            engaged = next;
        }
        assertEquals(1, changes);
        assertFalse(engaged);
    }

    @Test
    void thresholdCyclesWithinLimits() {
        assertEquals(6500, AutomaticClutchLogic.cycleThreshold(6000, false));
        assertEquals(5500, AutomaticClutchLogic.cycleThreshold(6000, true));
        assertEquals(AutomaticClutchLogic.MIN_THRESHOLD_RPM, AutomaticClutchLogic.cycleThreshold(AutomaticClutchLogic.MAX_THRESHOLD_RPM, false));
        assertEquals(AutomaticClutchLogic.MAX_THRESHOLD_RPM, AutomaticClutchLogic.cycleThreshold(AutomaticClutchLogic.MIN_THRESHOLD_RPM, true));
    }
}
