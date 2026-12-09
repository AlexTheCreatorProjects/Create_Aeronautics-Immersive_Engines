package net.alexthecreator.immersive_engines.simulation.electric;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StarterCircuitTest {
    private static final double FE_PER_WATT = 10; // Power Grid default
    private static final int BUFFER_INPUT = 1000;

    private static double watts(double volts) {
        return volts * volts / StarterCircuit.RESISTANCE_OHM;
    }

    @Test
    void ratedVoltageDrawsRatedPowerWithinTheBufferInputLimit() {
        assertEquals(100.0, watts(12), 1e-9);
        StarterCircuit.Split split = StarterCircuit.split(watts(12), FE_PER_WATT, BUFFER_INPUT, 0);
        assertEquals(900, split.fe());
        assertEquals(10.0, split.heatWatts(), 1e-9);
        assertTrue(split.heatWatts() < StarterCircuit.CONTINUOUS_HEAT_W, "rated use must not overheat");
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
    void overVoltageTurnsTheRefusedPowerIntoHeat() {
        StarterCircuit.Split at24 = StarterCircuit.split(watts(24), FE_PER_WATT, BUFFER_INPUT, 0);
        assertEquals(1000, at24.fe(), "buffer input limit");
        assertEquals(400 - 100, at24.heatWatts(), 1e-9);
        assertTrue(at24.heatWatts() > StarterCircuit.CONTINUOUS_HEAT_W, "24 V must overheat over time");

        StarterCircuit.Split at10kV = StarterCircuit.split(watts(10_000), FE_PER_WATT, BUFFER_INPUT, 0);
        assertEquals(1000, at10kV.fe());
        assertTrue(at10kV.heatWatts() > 1e7, "10 kV: tens of megawatts of heat");
    }

    @Test
    void energyIsConservedOverManyTicksIncludingFractions() {
        double drawnJoulesTimesFe = 0;
        double deliveredFe = 0;
        double heatFe = 0;
        double carry = 0;
        for (int tick = 0; tick < 1000; tick++) {
            double w = watts(9.3); // fractional FE per tick
            StarterCircuit.Split split = StarterCircuit.split(w, FE_PER_WATT, BUFFER_INPUT, carry);
            carry = split.carryFe();
            drawnJoulesTimesFe += w * FE_PER_WATT;
            deliveredFe += split.fe();
            heatFe += split.heatWatts() * FE_PER_WATT;
        }
        assertEquals(drawnJoulesTimesFe, deliveredFe + carry + heatFe, 1e-6, "drawn = delivered + carry + heat");
        assertEquals(drawnJoulesTimesFe * StarterCircuit.EFFICIENCY, deliveredFe + carry, 1e-6);
    }

    @Test
    void fullBufferRefusesEverythingAsHeatAndDropsTheCarry() {
        StarterCircuit.Split split = StarterCircuit.split(100, FE_PER_WATT, 0, 0.7);
        assertEquals(0, split.fe());
        assertEquals(0, split.carryFe());
        assertEquals(100, split.heatWatts(), 1e-9);
    }
}
