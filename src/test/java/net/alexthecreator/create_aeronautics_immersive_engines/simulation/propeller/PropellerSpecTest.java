package net.alexthecreator.create_aeronautics_immersive_engines.simulation.propeller;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PropellerSpecTest {
    private static final double[] SPEEDS = {0, 1, 500, 2500, 5000, 6000, 7500, 9000};

    @Test
    void largeSpecIsThePropellerMathModel() {
        for (double rpm : SPEEDS) {
            assertEquals(PropellerMath.thrustPn(rpm), PropellerSpec.LARGE.thrustPn(rpm), 1e-9);
            assertEquals(PropellerMath.shaftResistTorqueNm(rpm), PropellerSpec.LARGE.shaftResistTorqueNm(rpm), 1e-9);
            assertEquals(PropellerMath.airflowMs(rpm), PropellerSpec.LARGE.airflowMs(rpm), 1e-9);
        }
        assertEquals(1.0, PropellerSpec.LARGE.rotorSpeedRatio());
    }

    @Test
    void giganticRotorsLoadTheInputExactlyLikeTheLargePropeller() {
        for (GiganticRotor rotor : GiganticRotor.values()) {
            for (double rpm : SPEEDS) {
                assertEquals(PropellerSpec.LARGE.shaftResistTorqueNm(rpm), rotor.spec().shaftResistTorqueNm(rpm), 1e-9, rotor + " @ " + rpm);
            }
        }
    }

    @Test
    void sameInputPowerGivesMoreThrustAndLessAirflowForBiggerRotors() {
        // s = 2 and 4: thrust x s^(2/3) = 1.59 / 2.52, airflow / s^(2/3), reduction s^(5/3) = 3.17 / 10.08.
        PropellerSpec r8 = GiganticRotor.RADIUS_8.spec();
        PropellerSpec r16 = GiganticRotor.RADIUS_16.spec();
        double rpm = 5000;
        assertEquals(Math.pow(4, 2.0 / 3.0), r16.thrustPn(rpm) / PropellerSpec.LARGE.thrustPn(rpm), 1e-9);
        assertEquals(Math.pow(2, 2.0 / 3.0), r8.thrustPn(rpm) / PropellerSpec.LARGE.thrustPn(rpm), 1e-9);
        assertEquals(Math.pow(4, -2.0 / 3.0), r16.airflowMs(rpm) / PropellerSpec.LARGE.airflowMs(rpm), 1e-9);
        assertEquals(3.175, r8.rotorSpeedRatio(), 1e-3);
        assertEquals(10.079, r16.rotorSpeedRatio(), 1e-3);
        assertEquals(5000 / Math.pow(4, 5.0 / 3.0), r16.rotorRpm(rpm), 1e-9);
        assertTrue(r8.inertiaKgM2() > PropellerSpec.LARGE.inertiaKgM2() && r16.inertiaKgM2() > r8.inertiaKgM2());
        assertEquals(PropellerSpec.LARGE.safeRpm(), r16.safeRpm(), "hub gearbox rated like the large propeller");
    }

    @Test
    void bareHubHasNoThrustAndCoastsToRestQuickly() {
        PropellerSpec hub = PropellerSpec.HUB_ONLY;
        assertEquals(0, hub.thrustPn(5000));
        assertEquals(0, hub.airflowMs(5000));
        assertEquals(16.0, hub.shaftResistTorqueNm(5000), 1e-9);
        // Free hub (behind a freewheel) from 5000 RPM: integrate I dω/dt = −resist.
        double omega = 5000 * 2 * Math.PI / 60, t = 0, dt = 0.001;
        while (omega > 0 && t < 60) {
            omega -= hub.shaftResistTorqueNm(omega * 60 / (2 * Math.PI)) / hub.inertiaKgM2() * dt;
            t += dt;
        }
        assertTrue(t > 4 && t < 8, "coast-down " + t + " s");
    }

    @Test
    void rotorSwapsSpecAndKeepsSpeed() {
        PropellerRotor rotor = new PropellerRotor(PropellerSpec.HUB_ONLY);
        rotor.load(3000, 0);
        assertEquals(0, rotor.thrustPn());
        rotor.setSpec(GiganticRotor.RADIUS_16.spec());
        assertEquals(3000, rotor.rpm());
        assertEquals(GiganticRotor.RADIUS_16.spec().thrustPn(3000), rotor.thrustPn(), 1e-9);
        rotor.setFatigue(PropellerMath.FATIGUE_LIMIT);
        assertTrue(rotor.isBroken());
        assertEquals(0, rotor.thrustPn());
    }

    @Test
    void rotorIdsRoundTrip() {
        for (GiganticRotor rotor : GiganticRotor.values()) {
            assertEquals(rotor, GiganticRotor.byId(rotor.id()));
        }
        assertEquals(null, GiganticRotor.byId("nope"));
    }
}
