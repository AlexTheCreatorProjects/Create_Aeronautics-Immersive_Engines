package net.alexthecreator.immersive_engines.simulation.electric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StarterCircuitTest {
    private static final int BUFFER_INPUT = 1000;
    private static final int BUFFER_CAPACITY = 20_000;

    private static double chargerWatts(double volts) {
        return volts * volts / StarterCircuit.CHARGER_OHM;
    }

    private static double coilWatts(double volts) {
        return volts * volts / StarterCircuit.COIL_OHM;
    }

    @Test
    void ratedVoltageChargesSlowlyEnoughForBalance() {
        assertEquals(100.0, chargerWatts(12), 1e-9);
        StarterCircuit.Split split = StarterCircuit.split(chargerWatts(12), BUFFER_INPUT, 0);
        assertEquals(7, split.fe(), "7.5 FE per tick (fraction carried)");
        assertEquals(7.5, StarterCircuit.fePerTickAt(12), 1e-9);
        double secondsForFullBuffer = BUFFER_CAPACITY / StarterCircuit.fePerTickAt(12) / 20;
        assertTrue(secondsForFullBuffer > 100 && secondsForFullBuffer < 180, "full buffer in " + secondsForFullBuffer + " s");
        assertTrue(split.heatWatts() + coilWatts(12) < StarterCircuit.CONTINUOUS_HEAT_W, "rated use must not overheat");
    }

    @Test
    void relayNeedsPullInVoltageAndHoldsDownToDropOut() {
        assertFalse(StarterCircuit.relayClosed(false, 8.9, true), "below pull-in");
        assertTrue(StarterCircuit.relayClosed(false, 9.0, true));
        assertTrue(StarterCircuit.relayClosed(true, 8.0, true), "held while above drop-out");
        assertFalse(StarterCircuit.relayClosed(true, 7.4, true), "drops out");
        assertTrue(StarterCircuit.relayClosed(false, -12, true), "polarity does not matter");
        assertFalse(StarterCircuit.relayClosed(true, 12, false), "opens when the engine cannot take energy");
    }

    @Test
    void overVoltageChargesNoFasterAndTurnsTheRestIntoHeat() {
        StarterCircuit.Split at24 = StarterCircuit.split(chargerWatts(24), BUFFER_INPUT, 0);
        assertEquals(StarterCircuit.fePerTickAt(12), StarterCircuit.fePerTickAt(24), 1e-9, "charger is capped at its rating");
        assertEquals(400 - 90, at24.heatWatts(), 0.7, "≈ 310 W of heat");
        assertTrue(at24.heatWatts() > 4 * StarterCircuit.CONTINUOUS_HEAT_W, "24 V charging must overheat");

        StarterCircuit.Split at10kV = StarterCircuit.split(chargerWatts(10_000), BUFFER_INPUT, 0);
        assertTrue(at10kV.heatWatts() > 1e7, "10 kV: tens of megawatts of heat");
    }

    @Test
    void idleCoilOverheatsOnlyOnFarTooHighVoltage() {
        assertTrue(coilWatts(24) < StarterCircuit.CONTINUOUS_HEAT_W, "24 V idle is survivable");
        assertTrue(coilWatts(100) > 2 * StarterCircuit.CONTINUOUS_HEAT_W, "100 V idle overheats");
    }

    @Test
    void energyIsConservedOverManyTicksIncludingFractions() {
        double drawnJ = 0;
        double deliveredFe = 0;
        double heatJ = 0;
        double carry = 0;
        for (int tick = 0; tick < 1000; tick++) {
            double w = chargerWatts(9.3);
            StarterCircuit.Split split = StarterCircuit.split(w, BUFFER_INPUT, carry);
            carry = split.carryFe();
            drawnJ += w * StarterCircuit.SECONDS_PER_TICK;
            deliveredFe += split.fe();
            heatJ += split.heatWatts() * StarterCircuit.SECONDS_PER_TICK;
        }
        double deliveredJ = (deliveredFe + carry) * StarterCircuit.JOULES_PER_FE;
        assertEquals(drawnJ, deliveredJ + heatJ, 1e-6, "drawn = delivered + heat");
        assertEquals(drawnJ * StarterCircuit.EFFICIENCY, deliveredJ, 1e-6);
    }

    @Test
    void fullBufferRefusesEverythingAsHeatAndDropsTheCarry() {
        StarterCircuit.Split split = StarterCircuit.split(100, 0, 0.7);
        assertEquals(0, split.fe());
        assertEquals(0, split.carryFe());
        assertEquals(100, split.heatWatts(), 1e-9);
    }
}
