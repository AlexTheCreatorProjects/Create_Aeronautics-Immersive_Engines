package net.alexthecreator.immersive_engines.simulation.engine;

import net.alexthecreator.immersive_engines.api.engine.EngineDefinition;
import net.alexthecreator.immersive_engines.api.engine.EngineNotice;
import net.alexthecreator.immersive_engines.api.engine.EngineState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Diesel engine and the engine-type options (no throttle plate, no starter, wrong fuel). */
class DieselEngineTest {
    private static final EngineDefinition D = EngineDefinitions.DIESEL_I4;
    private static final EngineDefinition G = EngineDefinitions.GASOLINE_I4;

    private static void run(EngineController e, EngineControllerTest.FakeEnv env, int ticks) {
        for (int i = 0; i < ticks; i++) {
            e.tick(env);
        }
    }

    private static CompressionIgnitionEngineController runningDiesel(EngineControllerTest.FakeEnv env) {
        CompressionIgnitionEngineController e = new CompressionIgnitionEngineController(D);
        assertEquals(EngineNotice.NONE, e.requestStart(env));
        run(e, env, 200);
        assertEquals(EngineState.RUNNING, e.state(), "notice " + e.notice());
        return e;
    }

    /** Fuel per second / shaft kW at full lever under a load, after settling. */
    private static double fuelPerKw(EngineController e, EngineControllerTest.FakeEnv env, double loadNm) {
        e.setThrottle(1);
        run(e, env, 200); // rev up first: a full load at idle stalls the gasoline engine
        e.setLoadTorqueNm(loadNm);
        run(e, env, 600);
        assertEquals(EngineState.RUNNING, e.state(), "notice " + e.notice());
        return e.fuelRateMlPerSec() / (loadNm * e.rpm() * Math.PI / 30 / 1000);
    }

    @Test
    void crankingHeatsItUntilItFiresThenItIdles() {
        EngineControllerTest.FakeEnv env = new EngineControllerTest.FakeEnv(10_000, 100_000);
        CompressionIgnitionEngineController e = new CompressionIgnitionEngineController(D);
        e.requestStart(env);
        int ticks = 0;
        while (e.state() == EngineState.CRANKING && ticks < 400) {
            e.tick(env);
            ticks++;
        }
        assertEquals(EngineState.RUNNING, e.state());
        assertTrue(ticks >= CompressionIgnitionEngineController.COLD_IGNITION_TICKS && ticks <= CompressionIgnitionEngineController.COLD_IGNITION_TICKS + 40, "cold start took " + ticks + " ticks");
        run(e, env, 200);
        assertTrue(e.rpm() > 650 && e.rpm() < 750, "idle " + e.rpm());
    }

    @Test
    void aWarmDieselFiresAlmostAtOnce() {
        assertEquals(CompressionIgnitionEngineController.COLD_IGNITION_TICKS, CompressionIgnitionEngineController.ignitionDelayTicks(20));
        assertEquals(100, CompressionIgnitionEngineController.ignitionDelayTicks(0), "freezing takes longer");
        assertEquals(CompressionIgnitionEngineController.FROST_IGNITION_TICKS, CompressionIgnitionEngineController.ignitionDelayTicks(-35));
        assertEquals(CompressionIgnitionEngineController.WARM_IGNITION_TICKS, CompressionIgnitionEngineController.ignitionDelayTicks(85));
        int mid = CompressionIgnitionEngineController.ignitionDelayTicks(45);
        assertTrue(mid > 10 && mid < 60, "half warm " + mid);
    }

    @Test
    void governorHoldsTheLeverSpeedUnderLoad() {
        EngineControllerTest.FakeEnv env = new EngineControllerTest.FakeEnv(100_000, 100_000);
        CompressionIgnitionEngineController e = runningDiesel(env);
        e.setThrottle(0.5);
        run(e, env, 600);
        double unloaded = e.rpm();
        assertEquals(e.governedRpm(), unloaded, 0.03 * e.governedRpm(), "settles just below the governed speed");
        e.setLoadTorqueNm(60);
        run(e, env, 600);
        assertEquals(unloaded, e.rpm(), 0.05 * unloaded, "holds its speed under a part load");
        e.setThrottle(1);
        e.setLoadTorqueNm(0);
        run(e, env, 600);
        assertTrue(e.rpm() > 4000 && e.rpm() < D.redlineRpm() - D.limiterBandRpm() + 50, "full lever, unloaded: " + e.rpm());
    }

    @Test
    void moreTorqueLessFuelThanTheGasolineEngine() {
        EngineControllerTest.FakeEnv env = new EngineControllerTest.FakeEnv(1_000_000, 100_000);
        CompressionIgnitionEngineController diesel = runningDiesel(env);
        double dieselFuel = fuelPerKw(diesel, env, 150); // the gasoline I4 cannot carry 150 N·m at all
        assertTrue(diesel.rpm() > 3000, "150 N·m at full lever: " + diesel.rpm());
        SparkIgnitionEngineController gasoline = new SparkIgnitionEngineController(G);
        gasoline.requestStart(env);
        run(gasoline, env, 200);
        double gasolineFuel = fuelPerKw(gasoline, env, 100);
        assertTrue(dieselFuel < 0.8 * gasolineFuel, "fuel per kW: diesel " + dieselFuel + ", gasoline " + gasolineFuel);
    }

    @Test
    void noThrottlePlate() {
        assertFalse(D.hasThrottlePlate());
        assertEquals(D.pumpingTorque(2000, 0), D.pumpingTorque(2000, 1), 1e-12, "pumping loss independent of the lever");
        assertEquals(0.4, D.cylinderFill(0.4, 3000), 1e-12, "torque follows the fuel quantity");
        assertTrue(G.hasThrottlePlate());
        assertTrue(G.pumpingTorque(2000, 0) > G.pumpingTorque(2000, 1));
    }

    /** A copy of the gasoline definition without a starter (like a planned gigantic engine). */
    private static EngineDefinition withoutStarter(EngineDefinition d) {
        return new EngineDefinition(d.idleRpm(), d.redlineRpm(), d.limiterBandRpm(), d.minFiringRpm(), d.runningRpm(), d.stallRpm(),
                d.peakTorqueNm(), d.peakTorqueRpm(), d.torqueCurveHalfWidthRpm(), d.minTorqueFraction(),
                d.throttleFlowRpm(), d.idleBaseThrottle(), d.idleGovernorGain(),
                d.frictionStaticNm(), d.frictionViscousNmPerRadS(), d.pumpingLossNm(), d.pumpingLossNmPerKRpm(), d.inertiaKgM2(),
                d.bsfcGramsPerKWh(), d.fuelDensityGramsPerMl(),
                0, 0, 0, d.minCrankTicks(), d.maxCrankTicks(),
                d.heatToCoolantFraction(), d.coolingWattsPerKelvin(), d.heatCapacityJoulesPerKelvin(), d.overheatC(), d.restartBelowC());
    }

    @Test
    void engineWithoutStarterOnlyStartsWhenTurnedPastFiringSpeed() {
        EngineDefinition def = withoutStarter(G);
        assertFalse(def.hasStarter());
        assertEquals(0, def.starterTorque(0), "no starter torque, no NaN");
        EngineControllerTest.FakeEnv env = new EngineControllerTest.FakeEnv(10_000, 100_000);
        SparkIgnitionEngineController e = new SparkIgnitionEngineController(def);
        assertEquals(EngineNotice.NO_STARTER, e.requestStart(env));
        assertEquals(EngineState.STOPPED, e.state());
        assertEquals(0, env.energyUsed);
        // turned by the drivetrain (another engine) to 1000 RPM
        e.restore(new EngineController.Snapshot(EngineState.STOPPED, EngineNotice.NONE, 1000, 20, 0, 0, 0, false));
        assertEquals(EngineNotice.NONE, e.requestStart(env));
        assertEquals(EngineState.CRANKING, e.state(), "cranked by the drivetrain until it fires");
        run(e, env, 200);
        assertEquals(EngineState.RUNNING, e.state(), "keeps running on its own");
        assertEquals(0, env.energyUsed, "never drew starter energy");
    }

    @Test
    void starterValidation() {
        EngineDefinition def = withoutStarter(G);
        assertThrows(IllegalArgumentException.class, () -> new EngineDefinition(def.idleRpm(), def.redlineRpm(), def.limiterBandRpm(),
                def.minFiringRpm(), def.runningRpm(), def.stallRpm(), def.peakTorqueNm(), def.peakTorqueRpm(), def.torqueCurveHalfWidthRpm(),
                def.minTorqueFraction(), def.throttleFlowRpm(), def.idleBaseThrottle(), def.idleGovernorGain(), def.frictionStaticNm(),
                def.frictionViscousNmPerRadS(), def.pumpingLossNm(), def.pumpingLossNmPerKRpm(), def.inertiaKgM2(), def.bsfcGramsPerKWh(),
                def.fuelDensityGramsPerMl(), 50, 100, 10, 10, 100, def.heatToCoolantFraction(), def.coolingWattsPerKelvin(),
                def.heatCapacityJoulesPerKelvin(), def.overheatC(), def.restartBelowC()),
                "a starter that cannot reach the firing speed is rejected");
    }

    @Test
    void wrongFuelIsReportedAsSuch() {
        EngineControllerTest.FakeEnv env = new EngineControllerTest.FakeEnv(0, 100_000) {
            @Override
            public boolean fuelMismatch() {
                return true; // e.g. gasoline in the diesel's tanks: drainFuel gives nothing
            }
        };
        CompressionIgnitionEngineController e = new CompressionIgnitionEngineController(D);
        e.requestStart(env);
        run(e, env, D.maxCrankTicks() + 10);
        assertEquals(EngineState.STALLED, e.state());
        assertEquals(EngineNotice.WRONG_FUEL, e.notice());
    }
}
