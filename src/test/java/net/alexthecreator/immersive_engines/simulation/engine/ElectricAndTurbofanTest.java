package net.alexthecreator.immersive_engines.simulation.engine;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Electric Engine and Turbofan runtimes (Prerelease12.5). Fuel units stand in for energy (100 FE each in the game). */
class ElectricAndTurbofanTest {
    private static void run(EngineController e, EngineControllerTest.FakeEnv env, int ticks) {
        for (int i = 0; i < ticks; i++) {
            e.tick(env);
        }
    }

    @Test
    void electricStartsAtOnceAndPullsFromStandstill() {
        EngineControllerTest.FakeEnv env = new EngineControllerTest.FakeEnv(1_000_000, 0);
        ElectricMotorController e = new ElectricMotorController(EngineDefinitions.ELECTRIC_MOTOR);
        assertEquals(EngineNotice.NONE, e.requestStart(env));
        assertEquals(EngineState.RUNNING, e.state(), "on at once");
        run(e, env, 20);
        assertTrue(e.rpm() < 50, "lever at 0: no torque, rpm " + e.rpm());
        e.setThrottle(1);
        e.setLoadTorqueNm(150);
        run(e, env, 5);
        assertTrue(e.rpm() > 50, "pulls a 150 N·m load from standstill: " + e.rpm());
        e.setLoadTorqueNm(0);
        run(e, env, 400);
        System.out.println("electric: free run " + e.rpm() + " RPM, used " + env.fuelUsed + " units");
        assertTrue(e.rpm() > 5000 && e.rpm() <= EngineDefinitions.ELECTRIC_MOTOR.redlineRpm() + 50, "free speed " + e.rpm());
        assertTrue(env.fuelUsed > 0, "uses energy");
        assertEquals(0, env.energyUsed, "no starter");
    }

    @Test
    void electricPausesWithoutEnergyAndRunsAgainWhenItComesBack() {
        EngineControllerTest.FakeEnv env = new EngineControllerTest.FakeEnv(0, 0);
        ElectricMotorController e = new ElectricMotorController(EngineDefinitions.ELECTRIC_MOTOR);
        e.requestStart(env);
        e.setThrottle(1);
        run(e, env, 40);
        assertEquals(EngineState.RUNNING, e.state());
        assertEquals(EngineNotice.NO_ENERGY, e.notice());
        assertTrue(e.rpm() < 1, "no energy, no torque: " + e.rpm());
        env.fuelMb = 100_000;
        run(e, env, 40);
        assertEquals(EngineNotice.NONE, e.notice());
        assertTrue(e.rpm() > 1000, "runs again: " + e.rpm());
    }

    @Test
    void turbofanSpoolsUpAndMakesThrust() {
        ThrustModel fan = new ThrustModel(10_000, 24_000, 120, 140);
        EngineControllerTest.FakeEnv env = new EngineControllerTest.FakeEnv(1_000_000, 1_000_000);
        SparkIgnitionEngineController e = new SparkIgnitionEngineController(EngineDefinitions.TURBOFAN);
        assertEquals(EngineNotice.NONE, e.requestStart(env));
        for (int i = 0; i < 400; i++) {
            e.setLoadTorqueNm(fan.loadTorqueNm(e.rpm()));
            e.tick(env);
        }
        assertEquals(EngineState.RUNNING, e.state(), "notice " + e.notice());
        double idle = e.rpm();
        e.setThrottle(1);
        for (int i = 0; i < 600; i++) {
            e.setLoadTorqueNm(fan.loadTorqueNm(e.rpm()));
            e.tick(env);
        }
        System.out.println("turbofan: idle " + idle + " RPM (" + fan.thrustPn(idle) + "), full " + e.rpm() + " RPM (" + fan.thrustPn(e.rpm()) + ")");
        assertTrue(e.rpm() > 9000 && e.rpm() < 11_000, "full power speed " + e.rpm());
        assertTrue(fan.thrustPn(e.rpm()) > 20_000, "thrust at full power");
        assertTrue(fan.thrustPn(idle) < 0.2 * fan.thrustPn(e.rpm()), "little thrust at idle");
    }
}
