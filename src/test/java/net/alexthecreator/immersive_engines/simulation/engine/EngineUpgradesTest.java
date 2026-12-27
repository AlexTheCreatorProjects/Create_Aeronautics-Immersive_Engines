package net.alexthecreator.immersive_engines.simulation.engine;

import net.alexthecreator.immersive_engines.api.engine.EngineDefinition;
import net.alexthecreator.immersive_engines.api.engine.EngineNotice;
import net.alexthecreator.immersive_engines.api.engine.EngineState;
import net.alexthecreator.immersive_engines.api.engine.EngineUnits;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Engine upgrades: the numbers, and their effect on a running engine. */
class EngineUpgradesTest {
    private static final EngineDefinition I4 = EngineDefinitions.GASOLINE_I4;

    /** Like EngineControllerTest.FakeEnv, but also takes starter energy (built-in alternator). */
    static final class Env implements EngineEnvironment {
        int fuelMb;
        int energyFe;
        int received;

        Env(int fuelMb, int energyFe) {
            this.fuelMb = fuelMb;
            this.energyFe = energyFe;
        }

        @Override
        public int drainFuel(int amountMb, boolean simulate) {
            int n = Math.min(amountMb, fuelMb);
            if (!simulate) {
                fuelMb -= n;
            }
            return n;
        }

        @Override
        public int extractStarterEnergy(int amountFe, boolean simulate) {
            int n = Math.min(amountFe, energyFe);
            if (!simulate) {
                energyFe -= n;
            }
            return n;
        }

        @Override
        public int receiveStarterEnergy(int amountFe) {
            energyFe += amountFe;
            received += amountFe;
            return amountFe;
        }

        @Override
        public double ambientTemperatureC() {
            return 20;
        }
    }

    private static SparkIgnitionEngineController running(EngineUpgrades upgrades, Env env, double throttle) {
        SparkIgnitionEngineController engine = new SparkIgnitionEngineController(I4);
        engine.setUpgrades(upgrades);
        assertEquals(EngineNotice.NONE, engine.requestStart(env));
        for (int i = 0; i < 200; i++) {
            engine.tick(env);
        }
        assertEquals(EngineState.RUNNING, engine.state(), "not running: " + engine.notice());
        engine.setThrottle(throttle);
        return engine;
    }

    private static void run(EngineController engine, Env env, int ticks) {
        for (int i = 0; i < ticks; i++) {
            engine.tick(env);
        }
    }

    @Test
    void insulationQuietsByFifteenPercentEachAndIsCappedAtFour() {
        assertEquals(1.0, EngineUpgrades.NONE.soundFactor(), 1e-12);
        assertEquals(0.85, new EngineUpgrades(1, false, false, false).soundFactor(), 1e-12);
        assertEquals(Math.pow(0.85, 4), new EngineUpgrades(4, false, false, false).soundFactor(), 1e-12);
        assertEquals(4, new EngineUpgrades(9, false, false, false).insulation(), "capped at 4");
        assertTrue(new EngineUpgrades(4, false, false, false).coolingFactor() < 1, "insulation traps some heat");
    }

    @Test
    void airCoolingCoolsMoreAndCompensatesInsulation() {
        assertEquals(1.5, new EngineUpgrades(0, true, false, false).coolingFactor(), 1e-12);
        assertTrue(new EngineUpgrades(4, true, false, false).coolingFactor() > 1, "air cooling outweighs 4 insulation");
    }

    @Test
    void turbochargerBoostsLowRpmTorqueAndShiftsFuelUseWithLoad() {
        EngineUpgrades turbo = new EngineUpgrades(0, false, true, false);
        double idleBoost = turbo.torqueFactor(I4.idleRpm(), I4.redlineRpm());
        assertTrue(idleBoost > 1.2 && idleBoost < 1.25, "≈ +22 % at idle: " + idleBoost);
        assertTrue(turbo.torqueFactor(I4.redlineRpm() * 0.9, I4.redlineRpm()) < 1.03, "little left near the redline");
        assertTrue(turbo.fuelFactor(0.2) < 1, "frugal at part load");
        assertTrue(turbo.fuelFactor(0.9) > 1.2, "thirsty at full load");
        assertTrue(turbo.heatFactor() > 1 && turbo.wearFactor() > 1);
        assertEquals(1.0, EngineUpgrades.NONE.fuelFactor(0.9), 1e-12);
    }

    @Test
    void turbochargedEngineMakesMoreCombustionTorqueAtTheSameThrottle() {
        Env plainEnv = new Env(100_000, 20_000);
        Env turboEnv = new Env(100_000, 20_000);
        SparkIgnitionEngineController plain = running(EngineUpgrades.NONE, plainEnv, 0.3);
        SparkIgnitionEngineController turbo = running(new EngineUpgrades(0, false, true, false), turboEnv, 0.3);
        plain.setLoadTorqueNm(60);
        turbo.setLoadTorqueNm(60);
        run(plain, plainEnv, 200);
        run(turbo, turboEnv, 200);
        assertTrue(turbo.rpm() > plain.rpm(), "turbo holds more speed under the same load: " + turbo.rpm() + " vs " + plain.rpm());
    }

    @Test
    void builtInAlternatorRechargesTheStarterWhileRunningAndLoadsTheEngine() {
        Env env = new Env(100_000, 5_000);
        SparkIgnitionEngineController engine = running(new EngineUpgrades(0, false, false, true), env, 0.0);
        int before = env.received;
        run(engine, env, 20 * 20); // 20 s
        int perTick = (env.received - before) / 400;
        assertTrue(perTick >= 7 && perTick <= 9, "≈ 8 FE/tick: " + perTick);
        double shaftW = new EngineUpgrades(0, false, false, true).alternatorTorqueNm(engine.rpm(), I4.idleRpm())
                * EngineUnits.rpmToRadPerSec(engine.rpm());
        // Constant 120 W from idle up; the idling engine sags a little under the load, and below idle the torque is
        // capped, so the power falls slightly with speed.
        assertTrue(shaftW <= EngineUpgrades.ALTERNATOR_SHAFT_W + 1e-6 && shaftW > 100, "shaft power " + shaftW);
    }

    @Test
    void airCooledEngineRunsCoolerUnderLoad() {
        Env plainEnv = new Env(100_000, 20_000);
        Env cooledEnv = new Env(100_000, 20_000);
        SparkIgnitionEngineController plain = running(EngineUpgrades.NONE, plainEnv, 0.6);
        SparkIgnitionEngineController cooled = running(new EngineUpgrades(0, true, false, false), cooledEnv, 0.6);
        plain.setLoadTorqueNm(40);
        cooled.setLoadTorqueNm(40);
        run(plain, plainEnv, 20 * 120);
        run(cooled, cooledEnv, 20 * 120);
        assertTrue(cooled.temperatureC() < plain.temperatureC() - 5,
                "air cooling: " + cooled.temperatureC() + " °C vs " + plain.temperatureC() + " °C");
    }
}
