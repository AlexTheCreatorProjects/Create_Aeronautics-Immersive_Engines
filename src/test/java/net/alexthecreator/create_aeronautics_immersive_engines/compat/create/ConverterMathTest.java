package net.alexthecreator.create_aeronautics_immersive_engines.compat.create;

import net.alexthecreator.create_aeronautics_immersive_engines.engine.EngineUnits;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConverterMathTest {
    @Test
    void createSpeedIsReducedIntegerAndNeverAboveCreatesLimit() {
        assertEquals(196, ConverterMath.createRpm(6300, 32, 256));
        assertEquals(256, ConverterMath.createRpm(6300, 8, 256), "capped at Create's maxRotationSpeed");
        assertEquals(64, ConverterMath.createRpm(6300, 8, 64), "a lower server limit is respected too");
        assertEquals(0, ConverterMath.createRpm(31.9, 32, 256));
        assertEquals(0, ConverterMath.createRpm(0, 32, 256));
        assertEquals(0, ConverterMath.createRpm(-5, 32, 256));
    }

    @Test
    void powerIsConservedApartFromEfficiency() {
        double ieRpm = 5000;
        double stressSu = 2000;
        double torque = ConverterMath.loadTorqueNm(stressSu, ieRpm);
        double powerIn = EngineUnits.powerWatts(torque, ieRpm);
        double powerOut = stressSu * ConverterMath.WATTS_PER_SU;
        assertEquals(powerOut / ConverterMath.EFFICIENCY, powerIn, 1e-6);
    }

    @Test
    void fullCapacityCorrespondsToRatedTorque() {
        double ieRpm = 4000;
        double capacity = ConverterMath.capacitySu(ieRpm);
        assertEquals(ConverterMath.RATED_TORQUE_NM, ConverterMath.loadTorqueNm(capacity, ieRpm), 1e-6);
        assertEquals(ConverterMath.RATED_TORQUE_NM, ConverterMath.loadTorqueNm(capacity * 10, ieRpm), 1e-9, "capped");
    }

    @Test
    void perRpmCapacityTimesSpeedGivesTotalCapacity() {
        int createRpm = ConverterMath.createRpm(6300, 32, 256);
        double perRpm = ConverterMath.capacityPerCreateRpm(6300, createRpm);
        assertEquals(ConverterMath.capacitySu(6300), perRpm * createRpm, 1e-6);
        assertEquals(0, ConverterMath.capacityPerCreateRpm(6300, 0));
    }

    @Test
    void stressIsSharedByCapacity() {
        assertEquals(500, ConverterMath.stressShareSu(1000, 2000, 1000), 1e-9);
        assertEquals(1000, ConverterMath.stressShareSu(5000, 2000, 1000), 1e-9, "never more than its own capacity");
        assertEquals(0, ConverterMath.stressShareSu(1000, 0, 0));
    }

    @Test
    void stoppedOrUnloadedGivesNoLoad() {
        assertEquals(0, ConverterMath.loadTorqueNm(1000, 0));
        assertEquals(0, ConverterMath.loadTorqueNm(0, 3000));
    }

    @Test
    void ratiosCycle() {
        assertEquals(48, ConverterMath.nextRatio(32));
        assertEquals(8, ConverterMath.nextRatio(64));
        assertEquals(ConverterMath.DEFAULT_RATIO, ConverterMath.nextRatio(7));
        assertTrue(ConverterMath.isValidRatio(ConverterMath.DEFAULT_RATIO));
    }
}
