package net.alexthecreator.immersive_engines.simulation.engine;

import net.alexthecreator.immersive_engines.api.engine.EngineDefinition;
import net.alexthecreator.immersive_engines.api.engine.EngineNotice;
import net.alexthecreator.immersive_engines.api.engine.EngineState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Gigantic Marine Diesel: no starter, slow, huge torque, resistance, fuel and heat. */
class MarineDieselTest {
    private static final EngineDefinition M = EngineDefinitions.GIGANTIC_MARINE_DIESEL;
    private static final double DELAY_SCALE = 3.0;

    private static CompressionIgnitionEngineController marine() {
        return new CompressionIgnitionEngineController(M, DELAY_SCALE);
    }

    /** One tick while another engine holds the crank at {@code rpm} at least (a stand-in for the drivetrain). */
    private static void drivenTick(EngineController e, EngineControllerTest.FakeEnv env, double rpm) {
        EngineController.Snapshot s = e.snapshot();
        if (s.rpm() < rpm) {
            e.restore(new EngineController.Snapshot(s.state(), s.notice(), rpm, s.temperatureC(), s.throttle(), s.crankTicks(),
                    s.fuelDebtMl(), s.fuelStarved(), s.condition(), s.oilLife()));
        }
        e.tick(env);
    }

    private static void run(EngineController e, EngineControllerTest.FakeEnv env, int ticks) {
        for (int i = 0; i < ticks; i++) {
            e.tick(env);
        }
    }

    /** Driven start at 100 RPM; returns the cranking ticks until it ran. */
    private static int drivenStart(CompressionIgnitionEngineController e, EngineControllerTest.FakeEnv env) {
        drivenTick(e, env, 100);
        assertEquals(EngineNotice.NONE, e.requestStart(env));
        assertEquals(EngineState.CRANKING, e.state());
        int ticks = 0;
        while (e.state() == EngineState.CRANKING && ticks < 1000) {
            drivenTick(e, env, 100);
            ticks++;
        }
        assertEquals(EngineState.RUNNING, e.state(), "notice " + e.notice());
        return ticks;
    }

    @Test
    void needsTheDrivetrainAndTakesItsTimeToStart() {
        EngineControllerTest.FakeEnv env = new EngineControllerTest.FakeEnv(1_000_000, 0);
        CompressionIgnitionEngineController e = marine();
        assertEquals(EngineNotice.NO_STARTER, e.requestStart(env), "no starter: will not start at rest");
        int ticks = drivenStart(e, env);
        System.out.println("marine: driven start took " + ticks + " ticks at 20 °C");
        assertTrue(ticks >= e.ignitionDelayTicksFor(20) && ticks <= e.ignitionDelayTicksFor(20) + 60, "start took " + ticks);
        run(e, env, 600);
        System.out.println("marine: idle " + e.rpm() + " RPM");
        assertEquals(EngineState.RUNNING, e.state(), "runs on its own: " + e.notice());
        assertEquals(M.idleRpm(), e.rpm(), 25, "idle");
        assertEquals(0, env.energyUsed, "no starter energy");
    }

    @Test
    void aStartCanBeRequestedWhileTurnedSlowlyAndFiresPastTheFiringSpeed() {
        EngineControllerTest.FakeEnv env = new EngineControllerTest.FakeEnv(1_000_000, 0);
        CompressionIgnitionEngineController e = marine();
        drivenTick(e, env, 30);
        assertEquals(EngineNotice.NONE, e.requestStart(env), "turning (decompressed) is enough to request it");
        assertEquals(EngineState.CRANKING, e.state());
        for (int i = 0; i < 300; i++) {
            drivenTick(e, env, 30);
        }
        assertEquals(EngineState.CRANKING, e.state(), "never fires below its firing speed");
        int ticks = 0;
        while (e.state() == EngineState.CRANKING && ticks < 200) {
            drivenTick(e, env, 80);
            ticks++;
        }
        assertEquals(EngineState.RUNNING, e.state(), "fires once turned past 60 RPM: " + e.notice());
    }

    @Test
    void aDrivenStartFailsWhenTheDriveStops() {
        EngineControllerTest.FakeEnv env = new EngineControllerTest.FakeEnv(1_000_000, 0);
        CompressionIgnitionEngineController e = marine();
        drivenTick(e, env, 100);
        e.requestStart(env);
        for (int i = 0; i < 20; i++) {
            drivenTick(e, env, 100);
        }
        run(e, env, 400); // the other engine lets go long before the cylinders are hot
        assertEquals(EngineState.STALLED, e.state());
        assertEquals(EngineNotice.NO_STARTER, e.notice());
    }

    @Test
    void slowWithEnormousTorqueFuelAndHeat() {
        EngineControllerTest.FakeEnv env = new EngineControllerTest.FakeEnv(10_000_000, 0);
        CompressionIgnitionEngineController e = marine();
        drivenStart(e, env);
        e.setThrottle(1);
        run(e, env, 1200);
        double top = e.rpm();
        System.out.println("marine: full lever unloaded " + top + " RPM");
        assertTrue(top > 450 && top <= 545, "governed top speed " + top);
        e.setLoadTorqueNm(10_000);
        run(e, env, 1200);
        double kw = 10_000 * e.rpm() * Math.PI / 30 / 1000;
        System.out.println("marine: 10 000 N·m at " + e.rpm() + " RPM = " + kw + " kW, fuel " + e.fuelRateMlPerSec()
                + " mB/s, " + e.temperatureC() + " °C");
        assertEquals(EngineState.RUNNING, e.state(), "carries 10 000 N·m: " + e.notice());
        assertTrue(kw > 300, "power " + kw);
        assertTrue(e.fuelRateMlPerSec() > 25 && e.fuelRateMlPerSec() < 50, "fuel " + e.fuelRateMlPerSec());
        // without external cooling, sustained full load overheats it within ten minutes
        int ticks = 0;
        while (e.state() == EngineState.RUNNING && ticks < 12_000) {
            e.tick(env);
            ticks++;
        }
        System.out.println("marine: overheated after " + ticks / 20 + " s at full load, own cooling only");
        assertEquals(EngineNotice.OVERHEATED, e.notice(), "state " + e.state() + " at " + e.temperatureC() + " °C");
    }

    @Test
    void coolantTransferScalesWithTheEngine() {
        assertEquals(1.0, ExternalCooling.sizeScale(EngineDefinitions.GASOLINE_I4));
        assertEquals(1.0, ExternalCooling.sizeScale(EngineDefinitions.DIESEL_I4));
        assertEquals(3.75, ExternalCooling.sizeScale(M), 1e-9);
    }
}
