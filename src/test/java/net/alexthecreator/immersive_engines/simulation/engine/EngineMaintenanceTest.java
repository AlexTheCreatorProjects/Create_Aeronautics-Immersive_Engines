package net.alexthecreator.immersive_engines.simulation.engine;

import net.alexthecreator.immersive_engines.api.engine.EngineDefinition;
import net.alexthecreator.immersive_engines.api.engine.EngineNotice;
import net.alexthecreator.immersive_engines.api.engine.EngineState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Wear, oil, service rules, seizure and their persistence. */
class EngineMaintenanceTest {
    private static final EngineDefinition I4 = EngineDefinitions.GASOLINE_I4;
    private static final double HOUR = 3600;

    @Test
    void fullLoadHourAtPeakTorqueSpeedCostsTheDocumentedWear() {
        EngineMaintenance m = new EngineMaintenance();
        for (int i = 0; i < HOUR * 20; i++) {
            m.update(0.05, I4.peakTorqueRpm(), 1.0, 90, I4);
        }
        assertEquals(1 - EngineMaintenance.WEAR_PER_HOUR, m.condition(), 1e-6, "≈ 40 h of full-load life");
        assertEquals(1 - EngineMaintenance.OIL_PER_HOUR, m.oilLife(), 1e-6, "an oil fill lasts ≈ 4 h");
    }

    @Test
    void nothingWearsAtRest() {
        EngineMaintenance m = new EngineMaintenance();
        m.update(1000, 0, 1, 200, I4);
        assertEquals(1, m.condition());
        assertEquals(1, m.oilLife());
    }

    @Test
    void idleWearsFarLessThanFullLoad() {
        EngineMaintenance idle = new EngineMaintenance();
        EngineMaintenance full = new EngineMaintenance();
        idle.update(HOUR, I4.idleRpm(), 0.05, 80, I4);
        full.update(HOUR, I4.peakTorqueRpm(), 1.0, 80, I4);
        assertTrue(1 - idle.condition() < 0.1 * (1 - full.condition()), "idle " + idle.condition() + " full " + full.condition());
    }

    @Test
    void emptyOilMultipliesWearAndAddsFriction() {
        EngineMaintenance m = new EngineMaintenance();
        m.restore(1.0, 0.0);
        assertEquals(EngineMaintenance.OIL_EMPTY_WEAR_FACTOR, m.oilWearFactor(), 1e-9);
        assertEquals(EngineMaintenance.OIL_EMPTY_FRICTION_FACTOR, m.frictionFactor(), 1e-9);
        m.restore(1.0, EngineMaintenance.OIL_LOW);
        assertEquals(1.0, m.oilWearFactor(), 1e-9, "no penalty down to the low mark");
    }

    @Test
    void heatAndOverspeedAccelerateWear() {
        EngineMaintenance cool = new EngineMaintenance();
        EngineMaintenance hot = new EngineMaintenance();
        cool.update(60, I4.peakTorqueRpm(), 1, 90, I4);
        hot.update(60, I4.peakTorqueRpm(), 1, EngineMaintenance.HOT_C + 10, I4);
        assertEquals(3.0, (1 - hot.condition()) / (1 - cool.condition()), 1e-6, "+10 K over HOT_C = 3× wear");

        EngineMaintenance overspeed = new EngineMaintenance();
        overspeed.update(1.0, I4.redlineRpm() * 1.1, 0, 90, I4);
        assertEquals(EngineMaintenance.OVERSPEED_WEAR_PER_SECOND, 1 - overspeed.condition(), 2e-5, "10 % over the redline: 1 %/s");
    }

    @Test
    void conditionEffects() {
        EngineMaintenance m = new EngineMaintenance();
        assertEquals(1.0, m.torqueFactor());
        assertEquals(1.0, m.frictionFactor());
        m.restore(0.5, 1);
        assertEquals(1.0, m.torqueFactor(), 1e-9, "full torque down to 50 %");
        m.restore(0.25, 1);
        assertEquals(0.875, m.torqueFactor(), 1e-9);
        assertEquals(1.5, m.frictionFactor(), 1e-9);
        m.restore(0, 1);
        assertTrue(m.isSeized());
        assertFalse(m.canStart());
        assertEquals(EngineMaintenance.SEIZED_FRICTION_FACTOR, m.frictionFactor());
    }

    @Test
    void restoreClampsAndDefaultsBadValues() {
        EngineMaintenance m = new EngineMaintenance();
        m.restore(Double.NaN, 7);
        assertEquals(1.0, m.condition());
        assertEquals(1.0, m.oilLife());
        m.restore(-1, -1);
        assertEquals(0, m.condition());
        assertEquals(0, m.oilLife());
    }

    // ------------------------------------------------------------------ integrated with the engine

    private static void run(EngineController e, EngineControllerTest.FakeEnv env, int ticks) {
        for (int i = 0; i < ticks; i++) {
            e.tick(env);
        }
    }

    private static SparkIgnitionEngineController running(EngineControllerTest.FakeEnv env) {
        SparkIgnitionEngineController e = new SparkIgnitionEngineController(I4);
        assertEquals(EngineNotice.NONE, e.requestStart(env));
        run(e, env, 200);
        assertEquals(EngineState.RUNNING, e.state());
        return e;
    }

    @Test
    void wornOutEngineSeizesAndNeedsARepairBeforeItStarts() {
        EngineControllerTest.FakeEnv env = new EngineControllerTest.FakeEnv(100_000, 100_000);
        SparkIgnitionEngineController e = running(env);
        e.setThrottle(1);
        run(e, env, 160);
        EngineController.Snapshot s = e.snapshot();
        // nearly worn out: driven over the redline it seizes within a second or two
        e.restore(new EngineController.Snapshot(s.state(), s.notice(), I4.redlineRpm() * 1.2, 60, 1, 0, 0, false, 0.02, 1));
        for (int i = 0; i < 100 && e.state() == EngineState.RUNNING; i++) {
            e.tick(env);
        }
        assertEquals(EngineState.FAULTED, e.state());
        assertEquals(EngineNotice.SEIZED, e.notice());
        run(e, env, 100);
        assertEquals(0, e.rpm(), "the seized crank stops quickly");

        assertEquals(EngineNotice.SEIZED, e.requestStart(env), "cannot start a seized engine");
        assertEquals(EngineController.ServiceResult.TOO_HOT, e.repair(EngineMaintenance.REPAIR_KIT_AMOUNT), "still hot");
        for (int i = 0; i < 20 * 60 * 30 && e.temperatureC() > EngineMaintenance.SERVICE_MAX_C; i++) {
            e.tick(env);
        }
        assertEquals(EngineController.ServiceResult.DONE, e.repair(EngineMaintenance.REPAIR_KIT_AMOUNT));
        assertEquals(EngineNotice.NONE, e.notice(), "repair clears the seized notice");
        assertEquals(EngineNotice.NONE, e.requestStart(env));
    }

    @Test
    void serviceIsOnlyPossibleWithTheEngineOffAndCool() {
        EngineControllerTest.FakeEnv env = new EngineControllerTest.FakeEnv(100_000, 100_000);
        SparkIgnitionEngineController e = running(env);
        e.maintenance().restore(0.5, 0.5);
        assertEquals(EngineController.ServiceResult.ENGINE_RUNNING, e.changeOil());
        assertEquals(EngineController.ServiceResult.ENGINE_RUNNING, e.repair(0.25));
        e.requestStop();
        run(e, env, 400);
        assertFalse(e.state().isActive());
        assertEquals(EngineController.ServiceResult.DONE, e.changeOil());
        assertEquals(1.0, e.maintenance().oilLife());
        assertEquals(EngineController.ServiceResult.NOT_NEEDED, e.changeOil());

        EngineController.Snapshot s = e.snapshot();
        e.restore(new EngineController.Snapshot(s.state(), s.notice(), 0, EngineMaintenance.SERVICE_MAX_C + 20, 0, 0, 0, false, 0.5, 1));
        assertEquals(EngineController.ServiceResult.TOO_HOT, e.repair(0.25));
        e.restore(new EngineController.Snapshot(s.state(), s.notice(), 0, EngineMaintenance.SERVICE_MAX_C - 5, 0, 0, 0, false, 0.5, 1));
        assertEquals(EngineController.ServiceResult.DONE, e.repair(0.25));
        assertEquals(0.75, e.maintenance().condition(), 1e-9);
        e.repair(0.25);
        e.repair(0.25);
        assertEquals(1.0, e.maintenance().condition(), "capped at 100 %");
        assertEquals(EngineController.ServiceResult.NOT_NEEDED, e.repair(0.25));
    }

    @Test
    void overheatShutdownCostsConditionOnce() {
        EngineControllerTest.FakeEnv env = new EngineControllerTest.FakeEnv(1_000_000, 100_000);
        SparkIgnitionEngineController e = running(env);
        e.setThrottle(1);
        run(e, env, 160);
        EngineController.Snapshot s = e.snapshot();
        e.restore(new EngineController.Snapshot(s.state(), s.notice(), s.rpm(), I4.overheatC() - 0.01, 1, 0, 0, false, 0.9, 1));
        e.setLoadTorqueNm(110);
        for (int i = 0; i < 200 && e.state() == EngineState.RUNNING; i++) {
            e.tick(env);
        }
        assertEquals(EngineNotice.OVERHEATED, e.notice());
        double after = e.maintenance().condition();
        assertEquals(0.9 - EngineMaintenance.OVERHEAT_DAMAGE, after, 1e-3);
        run(e, env, 200);
        assertEquals(after, e.maintenance().condition(), 1e-3, "no further damage while faulted and spinning down");
    }

    @Test
    void wornEngineMakesLessPowerAndRunsHotter() {
        EngineControllerTest.FakeEnv env = new EngineControllerTest.FakeEnv(1_000_000, 100_000);
        SparkIgnitionEngineController fresh = running(env);
        SparkIgnitionEngineController worn = running(env);
        worn.maintenance().restore(0.1, 1);
        for (SparkIgnitionEngineController e : new SparkIgnitionEngineController[]{fresh, worn}) {
            e.setThrottle(1);
            run(e, env, 160);
            e.setLoadTorqueNm(60);
            run(e, env, 1200);
        }
        assertTrue(worn.rpm() < fresh.rpm() - 200, "worn " + worn.rpm() + " fresh " + fresh.rpm());
        assertTrue(worn.temperatureC() > fresh.temperatureC(), "worn " + worn.temperatureC() + " fresh " + fresh.temperatureC());
    }

    @Test
    void coolingIsWeakerAtRestThanWhileTurning() {
        SparkIgnitionEngineController e = new SparkIgnitionEngineController(I4);
        assertEquals(EngineController.STOPPED_COOLING_FRACTION, e.coolingFlowFactor(0), 1e-9);
        assertEquals(1.0, e.coolingFlowFactor(I4.idleRpm()), 1e-9);
        assertEquals(1.0, e.coolingFlowFactor(5000), 1e-9);
    }

    @Test
    void snapshotKeepsConditionAndOil() {
        SparkIgnitionEngineController e = new SparkIgnitionEngineController(I4);
        e.maintenance().restore(0.42, 0.13);
        SparkIgnitionEngineController copy = new SparkIgnitionEngineController(I4);
        copy.restore(e.snapshot());
        assertEquals(0.42, copy.maintenance().condition(), 1e-12);
        assertEquals(0.13, copy.maintenance().oilLife(), 1e-12);
        copy.restore(new EngineController.Snapshot(EngineState.STOPPED, EngineNotice.NONE, 0, 20, 0, 0, 0, false));
        assertEquals(1.0, copy.maintenance().condition(), "old saves without the fields load as a new engine");
    }
}
