package net.alexthecreator.create_aeronautics_immersive_engines.simulation.propeller;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PropellerMathTest {
    @Test
    void thrustAndTorqueFollowTheSquareLawThroughTheDesignPoint() {
        assertEquals(PropellerMath.DESIGN_THRUST_PN, PropellerMath.thrustPn(PropellerMath.DESIGN_RPM), 1e-9);
        assertEquals(PropellerMath.DESIGN_TORQUE_NM, PropellerMath.loadTorqueNm(PropellerMath.DESIGN_RPM), 1e-9);
        assertEquals(PropellerMath.DESIGN_THRUST_PN / 4, PropellerMath.thrustPn(PropellerMath.DESIGN_RPM / 2), 1e-9);
        assertEquals(PropellerMath.DESIGN_TORQUE_NM / 4, PropellerMath.loadTorqueNm(PropellerMath.DESIGN_RPM / 2), 1e-9);
        assertEquals(PropellerMath.DESIGN_AIRFLOW_MS / 2, PropellerMath.airflowMs(PropellerMath.DESIGN_RPM / 2), 1e-9);
    }

    @Test
    void stoppedOrInvalidSpeedGivesNothing() {
        for (double rpm : new double[]{0, -100, Double.NaN}) {
            assertEquals(0, PropellerMath.thrustPn(rpm));
            assertEquals(0, PropellerMath.loadTorqueNm(rpm));
            assertEquals(0, PropellerMath.airflowMs(rpm));
        }
    }

    @Test
    void thrustIsBoundedButLoadKeepsGrowing() {
        double cap = PropellerMath.THRUST_RPM_CAP;
        assertEquals(PropellerMath.thrustPn(cap), PropellerMath.thrustPn(cap * 3), 1e-9);
        assertTrue(PropellerMath.loadTorqueNm(cap * 3) > PropellerMath.loadTorqueNm(cap));
    }

    @Test
    void fastFatigueAboveSafeSpeedSlowWearBelowAndNeverDecays() {
        double wearPerSecond = 1.0 / (PropellerMath.WEAR_LIFETIME_HOURS * 3600);
        assertEquals(0.3 + 10 * wearPerSecond, PropellerMath.accumulateFatigue(0.3, PropellerMath.SAFE_RPM, 10), 1e-12);
        assertEquals(0.3 + 5 * wearPerSecond, PropellerMath.accumulateFatigue(0.3, PropellerMath.SAFE_RPM / 2, 10), 1e-12);
        assertEquals(0.3, PropellerMath.accumulateFatigue(0.3, 0, 10), 1e-12, "no wear while stopped");
        assertEquals(0.3, PropellerSpec.HUB_ONLY.accumulateFatigue(0.3, 5000, 10), 1e-12, "a bare hub has no blades to wear");
        // 10 % over the limit for 10 s reaches the limit (plus a negligible bit of normal wear)
        double f = 0;
        for (int i = 0; i < 200; i++) {
            f = PropellerMath.accumulateFatigue(f, PropellerMath.SAFE_RPM * 1.1, 0.05);
        }
        assertEquals(1.0, f, 1e-3);
        assertTrue(PropellerMath.isBroken(f));
        assertFalse(PropellerMath.isBroken(0.999));
    }

    @Test
    void brokenRotorGivesNoThrust() {
        PropellerRotor rotor = new PropellerRotor();
        rotor.load(5000, 0.5);
        assertTrue(rotor.thrustPn() > 0 && rotor.isSpinning());
        rotor.load(5000, PropellerMath.FATIGUE_LIMIT);
        assertEquals(0, rotor.thrustPn());
        assertFalse(rotor.isSpinning());
        rotor.load(Double.NaN, -1);
        assertEquals(0, rotor.rpm());
        assertEquals(0, rotor.fatigue());
    }

    @Test
    void forceIsShownInPnKpnAndMpn() {
        assertEquals("850 pN", PropellerMath.formatForce(850));
        assertEquals("999 pN", PropellerMath.formatForce(999.4));
        assertEquals("1.00 kpN", PropellerMath.formatForce(999.6));
        assertEquals("2.02 kpN", PropellerMath.formatForce(2020));
        assertEquals("13.4 kpN", PropellerMath.formatForce(13_420));
        assertEquals("340 kpN", PropellerMath.formatForce(340_200));
        assertEquals("1.20 MpN", PropellerMath.formatForce(1_200_000));
        assertEquals("0 pN", PropellerMath.formatForce(0));
    }
}
