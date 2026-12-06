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
        // s = 4 and 8: thrust x s^(2/3) = 2.52 / 4.0, airflow / s^(2/3), reduction s^(5/3) = 10.08 / 32.
        PropellerSpec r16 = GiganticRotor.RADIUS_16.spec();
        PropellerSpec r32 = GiganticRotor.RADIUS_32.spec();
        double rpm = 5000;
        assertEquals(Math.pow(4, 2.0 / 3.0), r16.thrustPn(rpm) / PropellerSpec.LARGE.thrustPn(rpm), 1e-9);
        assertEquals(4.0, r32.thrustPn(rpm) / PropellerSpec.LARGE.thrustPn(rpm), 1e-9);
        assertEquals(0.25, r32.airflowMs(rpm) / PropellerSpec.LARGE.airflowMs(rpm), 1e-9);
        assertEquals(32.0, r32.rotorSpeedRatio(), 1e-9);
        assertEquals(10.079, r16.rotorSpeedRatio(), 1e-3);
        assertEquals(5000 / 32.0, r32.rotorRpm(rpm), 1e-9);
        assertTrue(r16.inertiaKgM2() > PropellerSpec.LARGE.inertiaKgM2() && r32.inertiaKgM2() > r16.inertiaKgM2());
        assertEquals(PropellerSpec.LARGE.safeRpm(), r32.safeRpm(), "hub gearbox rated like the large propeller");
    }

    @Test
    void bareHubHasNoThrustOnlyFriction() {
        assertEquals(0, PropellerSpec.HUB_ONLY.thrustPn(5000));
        assertEquals(0, PropellerSpec.HUB_ONLY.airflowMs(5000));
        assertEquals(PropellerSpec.HUB_ONLY.bearingFrictionNm(), PropellerSpec.HUB_ONLY.shaftResistTorqueNm(5000), 1e-9);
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
