package net.alexthecreator.immersive_engines.simulation.gearbox;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prerelease12: the gearbox clutch modes. */
class ClutchModeTest {
    @Test
    void standardIsTheOldClutch() {
        ClutchMode s = ClutchMode.STANDARD;
        for (double rpm : new double[] {0, 900, 1000, 1500, 2500, 6000}) {
            assertEquals(GearboxMath.clutchCapacityNm(rpm), s.capacityNm(rpm), 1e-9);
        }
        assertEquals(1.0, s.heatScale(), 1e-12);
        assertEquals(GearboxMath.upshiftRpm(0.5), GearboxMath.upshiftRpm(0.5, s), 1e-12);
        assertEquals(GearboxMath.downshiftRpm(1), GearboxMath.downshiftRpm(1, s), 1e-12);
    }

    @Test
    void heavyDutyGripsASlowEngine() {
        ClutchMode h = ClutchMode.HEAVY_DUTY;
        assertEquals(0, h.capacityNm(140));
        assertEquals(15_000, h.capacityNm(350), 1e-9);
        assertEquals(0, ClutchMode.STANDARD.capacityNm(540), "the standard clutch never grips at marine speeds");
        assertTrue(GearboxMath.upshiftRpm(1, h) < 540, "upshifts below the marine diesel's governed speed");
        assertTrue(GearboxMath.downshiftRpm(0, h) > 120, "downshifts above its idle");
        // marine diesel at 500 RPM, full demand, output 500, light load: the gearbox steps up towards 4500
        double desired = GearboxMath.desiredRatio(1, 500, 500, 100, 1, 4500, h);
        assertTrue(desired > 1, "wants a higher ratio: " + desired);
        assertTrue(GearboxMath.desiredRatio(1, 500, 500, 100, 1, 4500, ClutchMode.STANDARD) < 1,
                "standard: 500 RPM counts as a lugging engine, it shifts down instead");
    }

    @Test
    void heavyDutyClutchTakesProportionallyMoreHeat() {
        ClutchCoupling c = new ClutchCoupling();
        c.setMode(ClutchMode.HEAVY_DUTY);
        assertEquals(GearboxMath.CLUTCH_HEAT_LIMIT_J * 60, c.heatLimitJ(), 1e-6);
        assertEquals(ClutchMode.HEAVY_DUTY, ClutchMode.byOrdinal(1));
        assertEquals(ClutchMode.STANDARD, ClutchMode.HEAVY_DUTY.next());
    }
}
