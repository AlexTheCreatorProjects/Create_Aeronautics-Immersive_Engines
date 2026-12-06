package net.alexthecreator.create_aeronautics_immersive_engines.simulation.gearbox;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClutchCouplingTest {
    private static final double DT = 0.05;

    @Test
    void sustainedHardSlipSeizesTheClutchAndItReleasesOnceCool() {
        ClutchCoupling clutch = new ClutchCoupling();
        int ticks = 0;
        while (!clutch.isSeized() && ticks < 20 * 120) {
            clutch.updateHeat(12_000, DT); // ≈ the reported case: clutch slipping at capacity behind a 1500 RPM engine
            ticks++;
        }
        assertTrue(clutch.isSeized(), "never seized");
        assertTrue(ticks > 20 * 10 && ticks < 20 * 40, "seized after " + ticks / 20 + " s");
        int cooling = 0;
        while (clutch.isSeized() && cooling < 20 * 300) {
            clutch.updateHeat(0, DT);
            cooling++;
        }
        assertFalse(clutch.isSeized(), "never released");
        assertTrue(cooling > 20 * 10, "released after only " + cooling / 20 + " s");
    }

    @Test
    void moderateSustainedSlipStillSeizes() {
        // User report (Prerelease1): with 8.4 kW of slip the heat stopped at 90 % and never seized.
        ClutchCoupling clutch = new ClutchCoupling();
        for (int i = 0; i < 20 * 60 && !clutch.isSeized(); i++) {
            clutch.updateHeat(8_400, DT);
        }
        assertTrue(clutch.isSeized(), "heat stopped at " + Math.round(clutch.heatFraction() * 100) + " %");
    }

    @Test
    void briefEngagementSlipDoesNotSeize() {
        ClutchCoupling clutch = new ClutchCoupling();
        for (int i = 0; i < 20 * 5; i++) {
            clutch.updateHeat(30_000, DT); // 5 s of heavy slip while a load spins up
        }
        assertFalse(clutch.isSeized());
        for (int i = 0; i < 20 * 600; i++) {
            clutch.updateHeat(0, DT);
        }
        assertEquals(0, clutch.heatJ(), 1e-9, "cools down completely");
    }

    @Test
    void seizedClutchGripsAtIdleSpeed() {
        assertEquals(0, GearboxMath.couplingTorqueOutNm(1, 800, 0, 0.5, 0.5, 0, -50, DT, 5000), 1e-9, "normal clutch open at idle");
        double seized = GearboxMath.couplingTorqueOutNm(1, 800, 0, 0.5, 0.5, 0, -50, DT, 1e9, GearboxMath.CLUTCH_SEIZED_NM);
        assertTrue(seized > 50, "seized clutch drives: " + seized);
    }
}
