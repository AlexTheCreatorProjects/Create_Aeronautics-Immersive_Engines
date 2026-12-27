package net.alexthecreator.immersive_engines.simulation.engine;

import net.alexthecreator.immersive_engines.api.engine.EngineNotice;
import net.alexthecreator.immersive_engines.api.engine.EngineState;
import net.alexthecreator.immersive_engines.api.engine.ThrustModel;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Electric Engine and Turbofan runtimes. Fuel units stand in for energy (100 FE each in the game). */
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
        ThrustModel fan = new ThrustModel(4_000, 24_000, 380, 140);
        EngineControllerTest.FakeEnv env = new EngineControllerTest.FakeEnv(1_000_000, 1_000_000);
        SparkIgnitionEngineController e = new SparkIgnitionEngineController(EngineDefinitions.TURBOFAN);
        assertEquals(EngineNotice.NONE, e.requestStart(env));
        int startTicks = 0;
        for (int i = 0; i < 600; i++) {
            if (e.state() == EngineState.CRANKING) {
                startTicks++;
            }
            e.setLoadTorqueNm(fan.loadTorqueNm(e.rpm()));
            e.tick(env);
        }
        assertEquals(EngineState.RUNNING, e.state(), "notice " + e.notice());
        double idle = e.rpm();
        e.setThrottle(1);
        int spool = -1;
        for (int i = 0; i < 800; i++) {
            e.setLoadTorqueNm(fan.loadTorqueNm(e.rpm()));
            e.tick(env);
            if (spool < 0 && e.rpm() > 3600) {
                spool = i;
            }
        }
        double full = e.rpm();
        e.requestStop();
        int coast = 0;
        while (e.rpm() > 500 && coast < 5000) {
            e.setLoadTorqueNm(fan.loadTorqueNm(e.rpm()));
            e.tick(env);
            coast++;
        }
        System.out.println("turbofan: start " + startTicks + " t, spool to 3600 in " + spool + " t, run-down to 500 RPM " + coast + " t");
        assertTrue(startTicks >= 60, "starts too fast: " + startTicks);
        assertTrue(spool >= 80, "spools up too fast: " + spool);
        assertTrue(coast >= 200, "runs down too fast: " + coast);
        System.out.println("turbofan: idle " + idle + " RPM (" + fan.thrustPn(idle) + "), full " + full + " RPM (" + fan.thrustPn(full) + ")");
        assertTrue(full > 3600 && full < 4400, "full power speed " + full);
        assertTrue(fan.thrustPn(full) > 18_000, "thrust at full power");
        assertTrue(fan.thrustPn(idle) < 0.2 * fan.thrustPn(full), "little thrust at idle");
    }
}
