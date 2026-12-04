package net.alexthecreator.create_aeronautics_immersive_engines.compat.create;

import net.alexthecreator.create_aeronautics_immersive_engines.simulation.engine.EngineUnits;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConverterMathTest {
    @Test
    void createSpeedUsesOneFixedFormulaAndNeverExceedsCreatesLimit() {
        assertEquals(252, ConverterMath.createRpm(6300, 256));
        assertEquals(256, ConverterMath.createRpm(6400, 256));
        assertEquals(256, ConverterMath.createRpm(9000, 256), "capped at Create's maxRotationSpeed");
        assertEquals(64, ConverterMath.createRpm(6300, 64), "a lower server limit is respected too");
        assertEquals(31, ConverterMath.createRpm(780, 256), "idle");
        assertEquals(0, ConverterMath.createRpm(24.9, 256));
        assertEquals(0, ConverterMath.createRpm(0, 256));
        assertEquals(0, ConverterMath.createRpm(-5, 256));
    }

    @Test
    void powerIsConservedApartFromEfficiency() {
        double ieRpm = 5000;
        double stressSu = 2000;
        double torque = ConverterMath.loadTorqueNm(stressSu, ieRpm);
        double powerIn = EngineUnits.powerWatts(torque, ieRpm);
        assertEquals(stressSu * ConverterMath.WATTS_PER_SU / ConverterMath.EFFICIENCY, powerIn, 1e-6);
    }

    @Test
    void fullCapacityCorrespondsToRatedTorque() {
        double capacity = ConverterMath.capacitySu(4000);
        assertEquals(ConverterMath.RATED_TORQUE_NM, ConverterMath.loadTorqueNm(capacity, 4000), 1e-6);
        assertEquals(ConverterMath.RATED_TORQUE_NM, ConverterMath.loadTorqueNm(capacity * 10, 4000), 1e-9, "capped");
    }

    @Test
    void perRpmCapacityTimesSpeedGivesTotalCapacity() {
        int createRpm = ConverterMath.createRpm(6300, 256);
        assertEquals(ConverterMath.capacitySu(6300), ConverterMath.capacityPerCreateRpm(6300, createRpm) * createRpm, 1e-6);
        assertEquals(0, ConverterMath.capacityPerCreateRpm(6300, 0));
    }

    @Test
    void stressIsSharedByCapacity() {
        assertEquals(500, ConverterMath.stressShareSu(1000, 2000, 1000), 1e-9);
        assertEquals(1000, ConverterMath.stressShareSu(5000, 2000, 1000), 1e-9, "never more than its own capacity");
        assertEquals(0, ConverterMath.stressShareSu(1000, 0, 0));
    }

    @Test
    void stoppedGivesNoLoad() {
        assertEquals(0, ConverterMath.loadTorqueNm(1000, 0));
        assertEquals(0, ConverterMath.loadTorqueNm(0, 3000));
    }

    @Test
    void speedUpdatesAreCalmButStartAndStopAtOnce() {
        assertTrue(ConverterMath.shouldPushSpeed(0, 30, 0), "start immediately");
        assertTrue(ConverterMath.shouldPushSpeed(200, 0, 0), "stop immediately");
        assertFalse(ConverterMath.shouldPushSpeed(200, 200, 999), "no change");
        assertFalse(ConverterMath.shouldPushSpeed(200, 230, ConverterMath.MIN_UPDATE_INTERVAL_TICKS - 1), "rate limited");
        assertTrue(ConverterMath.shouldPushSpeed(200, 203, ConverterMath.MIN_UPDATE_INTERVAL_TICKS), "real change");
        assertFalse(ConverterMath.shouldPushSpeed(200, 201, ConverterMath.MIN_UPDATE_INTERVAL_TICKS), "small drift waits");
        assertTrue(ConverterMath.shouldPushSpeed(200, 201, ConverterMath.SMALL_CHANGE_INTERVAL_TICKS), "small drift eventually");
    }
}
