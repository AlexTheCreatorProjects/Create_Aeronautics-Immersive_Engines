package net.alexthecreator.immersive_engines.simulation.electric;

import net.alexthecreator.immersive_engines.simulation.engine.EngineUnits;
import org.junit.jupiter.api.Test;

import static net.alexthecreator.immersive_engines.simulation.electric.AlternatorModel.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AlternatorModelTest {
    /** Steady current into a resistive load (what Power Grid's solver would find). */
    private static double current(double emf, double loadOhm) {
        return emf / (INTERNAL_OHM + loadOhm);
    }

    @Test
    void emfRisesWithSpeedAndIsRegulatedAtNominal() {
        assertEquals(0, emf(0), 1e-12);
        assertEquals(NOMINAL_VOLTAGE / 2, emf(REGULATION_RPM / 2), 1e-9);
        assertEquals(NOMINAL_VOLTAGE, emf(REGULATION_RPM), 1e-9);
        assertEquals(NOMINAL_VOLTAGE, emf(6500), 1e-9, "regulated at high speed");
        assertEquals(emf(1000), emf(-1000), 1e-12, "direction does not matter");
    }

    @Test
    void noLoadCanTakeMoreThanTheRatedOutput() {
        double best = 0;
        for (double load = 0.001; load < 10; load *= 1.05) {
            double i = current(NOMINAL_VOLTAGE, load);
            best = Math.max(best, i * i * load);
        }
        assertTrue(best <= MAX_OUTPUT_W + 1e-6, "max load power " + best);
        assertTrue(best > 0.99 * MAX_OUTPUT_W, "reaches its rating at a matched load");
    }

    @Test
    void lowSpeedGivesLessPower() {
        double load = 0.5;
        double slow = powers(emf(700), current(emf(700), load)).loadW();
        double rated = powers(emf(3000), current(emf(3000), load)).loadW();
        assertTrue(slow < 0.3 * rated, "700 RPM " + slow + " W vs " + rated + " W");
    }

    @Test
    void rectifierBlocksReverseCurrentAndConductsWhenAboveTheBattery() {
        assertFalse(conducting(false, emf(1000), 12.6, 0), "below a 12.6 V battery: blocked");
        assertTrue(conducting(false, emf(2000), 12.6, 0), "above it: conducts");
        assertFalse(conducting(true, emf(1000), 12.6, -3), "current flowing back opens it");
        assertTrue(conducting(true, emf(2000), 13.5, 20));
        assertEquals(0, powers(14, -5).generatedW(), "no power from reverse current");
        assertEquals(0, torqueNm(14, -5, 3000), "no torque from reverse current");
    }

    @Test
    void mechanicalInputEqualsElectricalOutputOverEfficiencyAndTorqueMatchesIt() {
        for (double rpm : new double[]{300, 900, 1500, 3000, 6000}) {
            for (double load : new double[]{0.05, 0.2, 1, 5}) {
                double e = emf(rpm);
                double i = current(e, load);
                Powers p = powers(e, i);
                assertEquals(i * i * load, p.loadW(), 1e-6, "load power");
                assertEquals(p.generatedW() / EFFICIENCY, p.mechanicalW(), 1e-9);
                assertEquals(p.mechanicalW(), p.loadW() + p.heatW(), 1e-6, "energy conserved");
                double shaftW = torqueNm(e, i, rpm) * EngineUnits.rpmToRadPerSec(rpm);
                assertEquals(p.mechanicalW(), shaftW, 1e-6, "torque × ω = mechanical power at " + rpm + " RPM");
            }
        }
    }

    @Test
    void torqueStaysFiniteAtVeryLowSpeed() {
        double t = torqueNm(1e-6, 50, 0);
        assertTrue(Double.isFinite(t) && t <= K_V_PER_RAD_S * 50 / EFFICIENCY + 1e-9);
    }
}
