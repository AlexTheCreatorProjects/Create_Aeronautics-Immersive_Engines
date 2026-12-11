package net.alexthecreator.immersive_engines.simulation.engine;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prerelease6 external cooling loop: numbers and the effect on an engine. */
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
        assertEquals(8_000, ExternalCooling.engineDemandW(110, 20), 1e-9, "100 W/K over (110 − 30) K");
        assertEquals(0, ExternalCooling.engineDemandW(25, 20), 1e-9, "no demand below the coolant temperature");
        assertEquals(2.5, ExternalCooling.radiatorMbPerTick(), 1e-9, "10 kW / 200 J per mB / 20 ticks");
        assertEquals(40, ExternalCooling.coolantMbFor(8_000), 1e-9, "8 kJ needs 40 mB");
    }

    @Test
    void coolantCoolsAHotEngineFasterAndTurnsIntoHotCoolant() {
        Env none = new Env(0, 1000);
        Env loop = new Env(1000, 1000);
        SparkIgnitionEngineController plain = hotStoppedEngine();
        SparkIgnitionEngineController cooled = hotStoppedEngine();
        run(plain, none, 20 * 30);
        run(cooled, loop, 20 * 30);
        // ≈ 6 kW × 30 s ≈ 190 kJ more heat out ≈ 7–8 K on the I4's 24 kJ/K.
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
        assertEquals(carriedJ, extraJ, 0.05 * carriedJ, "heat carried off = coolant moved × 200 J/mB");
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
