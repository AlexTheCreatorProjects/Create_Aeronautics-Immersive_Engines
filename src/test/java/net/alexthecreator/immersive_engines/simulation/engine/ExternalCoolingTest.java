package net.alexthecreator.immersive_engines.simulation.engine;

import net.alexthecreator.immersive_engines.api.engine.EngineDefinition;
import net.alexthecreator.immersive_engines.api.engine.EngineNotice;
import net.alexthecreator.immersive_engines.api.engine.EngineState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** External cooling loop (airflow-scaled): numbers and the effect on an engine. */
class ExternalCoolingTest {
    private static final EngineDefinition I4 = EngineDefinitions.GASOLINE_I4;

    /** Engine environment with a coolant tank and a hot-coolant tank. */
    static final class Env implements EngineEnvironment {
        int coolantMb;
        int hotMb;
        final int capacity;

        Env(int coolantMb, int capacity) {
            this.coolantMb = coolantMb;
            this.capacity = capacity;
        }

        @Override
        public int drainFuel(int amountMb, boolean simulate) {
            return 0;
        }

        @Override
        public int extractStarterEnergy(int amountFe, boolean simulate) {
            return 0;
        }

        @Override
        public int circulateCoolant(int amountMb) {
            int moved = Math.min(amountMb, Math.min(coolantMb, capacity - hotMb));
            coolantMb -= moved;
            hotMb += moved;
            return moved;
        }

        @Override
        public double ambientTemperatureC() {
            return 20;
        }
    }

    private static SparkIgnitionEngineController hotStoppedEngine() {
        SparkIgnitionEngineController engine = new SparkIgnitionEngineController(I4);
        engine.restore(new EngineController.Snapshot(EngineState.STOPPED, EngineNotice.NONE, 0, 100, 0, 0, 0, false));
        return engine;
    }

    private static void run(EngineController engine, EngineEnvironment env, int ticks) {
        for (int i = 0; i < ticks; i++) {
            engine.tick(env);
        }
    }

    @Test
    void numbersMatchTheDesign() {
        assertEquals(32_000, ExternalCooling.engineDemandW(110, 20), 1e-9, "400 W/K over (110 − 30) K");
        assertEquals(0, ExternalCooling.engineDemandW(25, 20), 1e-9, "no demand below the coolant temperature");
        assertEquals(21_000, ExternalCooling.radiatorW(20, 1), 1e-9, "300 W/K × (90 − 20) K in still air");
        assertEquals(2.625, ExternalCooling.radiatorMbPerTick(20, 1), 1e-9, "21 kW / 400 J per mB / 20 ticks");
        assertTrue(ExternalCooling.radiatorW(35, 1) < ExternalCooling.radiatorW(5, 1), "hotter air cools less");
        assertEquals(0, ExternalCooling.radiatorW(95, 1), 1e-9, "no cooling into air hotter than the coolant");
        assertEquals(20, ExternalCooling.coolantMbFor(8_000), 1e-9, "8 kJ needs 20 mB");
    }

    @Test
    void airflowScalesCoolingAndIsCapped() {
        assertEquals(1.0, ExternalCooling.airflowFactor(0), 1e-12, "at rest");
        assertEquals(1.0, ExternalCooling.airflowFactor(Double.NaN), 1e-12);
        assertEquals(2.0, ExternalCooling.airflowFactor(30), 1e-12, "× 2 at 30 m/s");
        assertEquals(3.0, ExternalCooling.airflowFactor(500), 1e-12, "capped at × 3");
        assertEquals(2 * ExternalCooling.radiatorW(20, 1), ExternalCooling.radiatorW(20, ExternalCooling.airflowFactor(30)), 1e-9);
    }

    /** Fuel, starter energy, the engine's two coolant tanks and one radiator turning hot coolant back every tick. */
    static final class LoopEnv implements EngineEnvironment {
        final boolean loop;
        final double airSpeed;
        int coolantMb = 1000;
        int hotMb;
        double radiatorCarry;

        LoopEnv(boolean loop, double airSpeed) {
            this.loop = loop;
            this.airSpeed = airSpeed;
        }

        @Override
        public int drainFuel(int amountMb, boolean simulate) {
            return amountMb;
        }

        @Override
        public int extractStarterEnergy(int amountFe, boolean simulate) {
            return amountFe;
        }

        @Override
        public int circulateCoolant(int amountMb) {
            if (!loop) {
                return 0;
            }
            int moved = Math.min(amountMb, Math.min(coolantMb, 1000 - hotMb));
            coolantMb -= moved;
            hotMb += moved;
            // the radiator (pipes assumed fast enough) cools hot coolant back
            radiatorCarry += ExternalCooling.radiatorMbPerTick(20, 1);
            int back = Math.min(hotMb, (int) radiatorCarry);
            radiatorCarry -= (int) radiatorCarry;
            hotMb -= back;
            coolantMb += back;
            return moved;
        }

        @Override
        public double airSpeedMs() {
            return airSpeed;
        }

        @Override
        public double ambientTemperatureC() {
            return 20;
        }
    }

    /** Runs a turbocharged I4 with 4 Insulation near full power for up to 15 minutes; returns it. */
    private static SparkIgnitionEngineController fullPowerTurboInsulated(LoopEnv env) {
        SparkIgnitionEngineController engine = new SparkIgnitionEngineController(I4);
        engine.setUpgrades(new EngineUpgrades(4, false, true, false));
        assertEquals(EngineNotice.NONE, engine.requestStart(env));
        run(engine, env, 200);
        engine.setThrottle(1);
        run(engine, env, 160);
        for (int t = 0; t < 20 * 60 * 15 && engine.state() == EngineState.RUNNING; t++) {
            engine.setLoadTorqueNm(110);
            engine.tick(env);
        }
        return engine;
    }

    @Test
    void oneRadiatorHoldsATurbochargedInsulatedI4AtFullPower() {
        SparkIgnitionEngineController without = fullPowerTurboInsulated(new LoopEnv(false, 0));
        assertEquals(EngineNotice.OVERHEATED, without.notice(), "without the loop it must overheat (else this test proves nothing)");

        SparkIgnitionEngineController with = fullPowerTurboInsulated(new LoopEnv(true, 0));
        assertEquals(EngineState.RUNNING, with.state(), "notice " + with.notice() + " at " + with.temperatureC() + " °C");
        assertTrue(with.temperatureC() < 100, "held at " + with.temperatureC() + " °C");
    }

    @Test
    void airflowCoolsTheEngineItself() {
        SparkIgnitionEngineController still = hotStoppedEngine();
        SparkIgnitionEngineController flying = hotStoppedEngine();
        run(still, new LoopEnv(false, 0), 20 * 30);
        run(flying, new LoopEnv(false, 30), 20 * 30);
        assertTrue(flying.temperatureC() < still.temperatureC() - 3,
                "30 m/s: " + flying.temperatureC() + " °C vs still air " + still.temperatureC() + " °C");
    }
    @Test
    void coolantCoolsAHotEngineFasterAndTurnsIntoHotCoolant() {
        Env none = new Env(0, 1000);
        Env loop = new Env(1000, 1000);
        SparkIgnitionEngineController plain = hotStoppedEngine();
        SparkIgnitionEngineController cooled = hotStoppedEngine();
        run(plain, none, 20 * 30);
        run(cooled, loop, 20 * 30);
        // The loop takes 400 W/K × (T − 30 °C) on top: far more than 5 K in 30 s.
        assertTrue(cooled.temperatureC() < plain.temperatureC() - 5,
                "loop: " + cooled.temperatureC() + " °C vs " + plain.temperatureC() + " °C");
        assertEquals(1000, loop.coolantMb + loop.hotMb, "coolant is conserved (1 : 1)");
        assertTrue(loop.hotMb > 100, "hot coolant produced: " + loop.hotMb);
    }

    @Test
    void heatRemovedMatchesTheCoolantMoved() {
        Env loop = new Env(1000, 1000);
        SparkIgnitionEngineController engine = hotStoppedEngine();
        Env none = new Env(0, 1000);
        SparkIgnitionEngineController reference = hotStoppedEngine();
        run(engine, loop, 100);
        run(reference, none, 100);
        double extraJ = (reference.temperatureC() - engine.temperatureC()) * I4.heatCapacityJoulesPerKelvin();
        double carriedJ = loop.hotMb * ExternalCooling.JOULES_PER_MB;
        // The own cooling differs a little once the temperatures diverge, so allow a few percent.
        assertEquals(carriedJ, extraJ, 0.05 * carriedJ, "heat carried off = coolant moved × J per mB");
    }

    @Test
    void noRoomForHotCoolantMeansNoExternalCooling() {
        Env full = new Env(1000, 0); // hot side has no room
        SparkIgnitionEngineController engine = hotStoppedEngine();
        run(engine, full, 100);
        assertEquals(1000, full.coolantMb, "nothing circulated");
        assertEquals(0, engine.externalCoolingW(), 1e-9);
    }
}
