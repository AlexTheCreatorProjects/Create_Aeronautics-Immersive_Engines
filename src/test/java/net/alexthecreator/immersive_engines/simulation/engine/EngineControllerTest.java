package net.alexthecreator.immersive_engines.simulation.engine;

import net.alexthecreator.immersive_engines.api.engine.EngineDefinition;
import net.alexthecreator.immersive_engines.api.engine.EngineNotice;
import net.alexthecreator.immersive_engines.api.engine.EngineState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EngineControllerTest {
    private static final EngineDefinition I4 = EngineDefinitions.GASOLINE_I4;

    /** In-memory fuel tank + FE buffer. */
    static class FakeEnv implements EngineEnvironment {
        int fuelMb;
        int energyFe;
        int fuelUsed;
        int energyUsed;

        FakeEnv(int fuelMb, int energyFe) {
            this.fuelMb = fuelMb;
            this.energyFe = energyFe;
        }

        @Override
        public int drainFuel(int amountMb, boolean simulate) {
            int n = Math.min(amountMb, fuelMb);
            if (!simulate) {
                fuelMb -= n;
                fuelUsed += n;
            }
            return n;
        }

        @Override
        public int extractStarterEnergy(int amountFe, boolean simulate) {
            int n = Math.min(amountFe, energyFe);
            if (!simulate) {
                energyFe -= n;
                energyUsed += n;
            }
            return n;
        }

        @Override
        public double ambientTemperatureC() {
            return 20;
        }
    }

    private SparkIgnitionEngineController engine;

    @BeforeEach
    void setUp() {
        engine = new SparkIgnitionEngineController(I4);
    }

    private void run(FakeEnv env, int ticks) {
        for (int i = 0; i < ticks; i++) {
            engine.tick(env);
        }
    }

    private void startAndSettle(FakeEnv env) {
        assertEquals(EngineNotice.NONE, engine.requestStart(env));
        run(env, 200);
        assertEquals(EngineState.RUNNING, engine.state(), "engine should be running, notice " + engine.notice());
    }

    @Test
    void startsWithFuelAndEnergyAndSettlesNearIdle() {
        FakeEnv env = new FakeEnv(1000, 10_000);
        assertEquals(EngineNotice.NONE, engine.requestStart(env));
        assertEquals(EngineState.CRANKING, engine.state());
        run(env, 200);
        assertEquals(EngineState.RUNNING, engine.state());
        assertTrue(engine.rpm() > 650 && engine.rpm() < 900, "idle rpm " + engine.rpm());
        assertTrue(env.energyUsed > 0 && env.energyUsed <= I4.starterEnergyPerTick() * I4.maxCrankTicks(), "energy used " + env.energyUsed);
    }

    @Test
    void starterStopsDrawingEnergyOnceRunning() {
        FakeEnv env = new FakeEnv(1000, 10_000);
        startAndSettle(env);
        int used = env.energyUsed;
        run(env, 100);
        assertEquals(used, env.energyUsed);
    }

    @Test
    void startIsRefusedWithoutEnergy() {
        FakeEnv env = new FakeEnv(1000, 50); // less than one tick of starter energy
        assertEquals(EngineNotice.NO_ENERGY, engine.requestStart(env));
        assertEquals(EngineState.STOPPED, engine.state());
    }

    @Test
    void crankingWithoutFuelFailsAndBurnsNoFuel() {
        FakeEnv env = new FakeEnv(0, 100_000);
        engine.requestStart(env);
        run(env, I4.maxCrankTicks() + 5);
        assertEquals(EngineState.STALLED, engine.state());
        assertEquals(EngineNotice.NO_FUEL, engine.notice());
        assertTrue(env.energyUsed > 0);
    }

    @Test
    void tooLittleEnergyForTheMinimumCrankIsRefusedAtOnce() {
        FakeEnv env = new FakeEnv(1000, I4.starterEnergyPerTick() * 2); // only 2 ticks of cranking
        assertEquals(EngineNotice.NO_ENERGY, engine.requestStart(env));
        assertEquals(EngineState.STOPPED, engine.state());
        assertEquals(0, env.energyUsed, "nothing drawn");
    }

    /** When the buffer runs dry below firing speed it stalls at once instead of "cranking" until the timeout. */
    @Test
    void starterEnergyRunningOutBelowFiringSpeedStallsImmediately() {
        FakeEnv env = new FakeEnv(1000, I4.starterEnergyPerTick() * I4.minCrankTicks()); // just enough to be allowed to start
        assertEquals(EngineNotice.NONE, engine.requestStart(env));
        for (int tick = 0; tick < I4.maxCrankTicks(); tick++) {
            engine.tick(env);
            if (engine.state() != EngineState.CRANKING) {
                break;
            }
            if (env.energyFe < I4.starterEnergyPerTick()) {
                // The next tick has no starter energy: it must leave CRANKING then (running, or stalled for lack of energy).
                engine.tick(env);
                assertTrue(engine.state() != EngineState.CRANKING || engine.rpm() >= I4.minFiringRpm(),
                        "still cranking without starter energy at " + engine.rpm() + " RPM");
                break;
            }
        }
        if (engine.state() == EngineState.STALLED) {
            assertEquals(EngineNotice.NO_ENERGY, engine.notice());
        }
    }

    @Test
    void stopSpinsDownToStopped() {
        FakeEnv env = new FakeEnv(1000, 10_000);
        startAndSettle(env);
        engine.requestStop();
        assertEquals(EngineState.STOPPING, engine.state());
        run(env, 400);
        assertEquals(EngineState.STOPPED, engine.state());
        assertEquals(0, engine.rpm(), 1e-9);
        assertEquals(0, engine.availablePowerW(), 1e-9);
    }

    @Test
    void runningOutOfFuelStalls() {
        FakeEnv env = new FakeEnv(1000, 10_000);
        startAndSettle(env);
        env.fuelMb = 0;
        run(env, 400);
        assertEquals(EngineState.STALLED, engine.state());
        assertEquals(EngineNotice.OUT_OF_FUEL, engine.notice());
    }

    @Test
    void structureLossStopsOutputImmediately() {
        FakeEnv env = new FakeEnv(1000, 10_000);
        startAndSettle(env);
        engine.setThrottle(1);
        run(env, 20);
        assertTrue(engine.availablePowerW() > 0);
        engine.onStructureLost();
        assertEquals(EngineState.STOPPED, engine.state());
        assertEquals(0, engine.outputRpm(), 1e-9);
        assertEquals(0, engine.availableTorqueNm(), 1e-9);
        assertEquals(0, engine.availablePowerW(), 1e-9);
        assertEquals(EngineNotice.STRUCTURE_LOST, engine.notice());
    }

    @Test
    void fullThrottleWithoutLoadIsHeldBelowTheRevLimiter() {
        FakeEnv env = new FakeEnv(10_000, 10_000);
        startAndSettle(env);
        engine.setThrottle(1);
        double max = 0;
        for (int i = 0; i < 400; i++) {
            engine.tick(env);
            max = Math.max(max, engine.rpm());
        }
        assertTrue(engine.rpm() > 5500, "rpm " + engine.rpm());
        assertTrue(max < I4.redlineRpm() + 150, "overshoot " + max);
        assertEquals(EngineState.RUNNING, engine.state());
    }

    @Test
    void softLimiterGivesSteadyReadingsAtFullThrottle() {
        // Regression: a hard limiter cut combustion to 0 on alternate ticks, making torque/power/fuel flash to 0.
        FakeEnv env = new FakeEnv(100_000, 10_000);
        startAndSettle(env);
        engine.setThrottle(1);
        run(env, 200); // settle
        double minRpm = Double.MAX_VALUE, maxRpm = 0;
        for (int i = 0; i < 200; i++) {
            engine.tick(env);
            assertTrue(engine.combustionTorqueNm() > 0, "combustion dropped to 0 at tick " + i);
            assertTrue(engine.fuelRateMlPerSec() > 0, "fuel rate dropped to 0 at tick " + i);
            minRpm = Math.min(minRpm, engine.rpm());
            maxRpm = Math.max(maxRpm, engine.rpm());
        }
        assertTrue(maxRpm - minRpm < 20, "rpm oscillates: " + minRpm + ".." + maxRpm);
        assertTrue(maxRpm < I4.redlineRpm(), "above redline: " + maxRpm);
        // No load: combustion only overcomes friction (≈ 14 kW, ≈ 1.5–2 mB/s); shaft output is 0.
        assertTrue(engine.combustionPowerW() > 10_000 && engine.combustionPowerW() < 20_000, "power " + engine.combustionPowerW());
        assertTrue(engine.fuelRateMlPerSec() > 1 && engine.fuelRateMlPerSec() < 2.5, "fuel " + engine.fuelRateMlPerSec());
        assertEquals(0, engine.shaftPowerW(), 1e-9);
    }

    @Test
    void heavyCrankStartsAndRevsSlowlyButStillCoastsDownInReasonableTime() {
        // User feedback: the 3x6 engine should feel like a heavy gas engine, not an electric motor,
        // while the stopping time (≈ 12 s from full speed) should stay as it was.
        FakeEnv env = new FakeEnv(100_000, 100_000);
        engine.requestStart(env);
        int startTicks = 0;
        while (engine.state() == EngineState.CRANKING && startTicks < 200) {
            engine.tick(env);
            startTicks++;
        }
        assertEquals(EngineState.RUNNING, engine.state());
        assertTrue(startTicks >= 30 && startTicks <= 80, "start took " + startTicks + " ticks");

        run(env, 200); // settle at idle
        engine.setThrottle(1);
        int revTicks = 0;
        while (engine.rpm() < 5500 && revTicks < 600) {
            engine.tick(env);
            revTicks++;
        }
        assertTrue(revTicks >= 80 && revTicks <= 160, "idle -> 5500 RPM took " + revTicks + " ticks");

        run(env, 200); // reach the limiter
        engine.requestStop();
        int stopTicks = 0;
        while (engine.state() != EngineState.STOPPED && stopTicks < 1000) {
            engine.tick(env);
            stopTicks++;
        }
        assertEquals(EngineState.STOPPED, engine.state());
        assertTrue(stopTicks >= 180 && stopTicks <= 320, "coast-down took " + stopTicks + " ticks");
    }

    @Test
    void everyThrottleStepRaisesTheSpeed() {
        // Regression: max(throttle, idle governor ≈ 0.4) ignored throttle settings below ≈ 40 %.
        FakeEnv env = new FakeEnv(100_000, 10_000);
        startAndSettle(env);
        double previous = engine.rpm();
        for (int pct = 10; pct <= 40; pct += 10) {
            engine.setThrottle(pct / 100.0);
            run(env, 300);
            assertTrue(engine.rpm() > previous + 100, pct + " % throttle: " + engine.rpm() + " vs " + previous);
            previous = engine.rpm();
        }
    }

    @Test
    void powerIsTorqueTimesAngularVelocity() {
        FakeEnv env = new FakeEnv(10_000, 10_000);
        startAndSettle(env);
        engine.setThrottle(0.5);
        run(env, 40);
        double expected = engine.availableTorqueNm() * engine.rpm() * 2 * Math.PI / 60;
        assertEquals(expected, engine.availablePowerW(), 1e-6);
        assertTrue(engine.availablePowerW() > 0);
    }

    @Test
    void excessiveLoadStallsTheEngine() {
        FakeEnv env = new FakeEnv(10_000, 10_000);
        startAndSettle(env);
        engine.setLoadTorqueNm(I4.peakTorqueNm() * 2);
        run(env, 200);
        assertEquals(EngineState.STALLED, engine.state());
        assertEquals(EngineNotice.STALLED, engine.notice());
    }

    @Test
    void sustainedHeavyLoadOverheatsAndBlocksRestartUntilCooled() {
        FakeEnv env = new FakeEnv(1_000_000, 100_000);
        startAndSettle(env);
        engine.setThrottle(1);
        run(env, 160); // rev up before loading (a heavy load at idle simply stalls; the crank is heavy)
        int ticks = 0;
        while (engine.state() == EngineState.RUNNING && ticks < 20 * 60 * 20) {
            engine.setLoadTorqueNm(110); // held near full power just above peak-torque speed
            engine.tick(env);
            ticks++;
        }
        assertEquals(EngineState.FAULTED, engine.state(), "temperature " + engine.temperatureC());
        assertEquals(EngineNotice.OVERHEATED, engine.notice());
        assertTrue(ticks > 20 * 60, "overheated too quickly: " + ticks + " ticks");

        engine.setLoadTorqueNm(0);
        assertEquals(EngineNotice.TOO_HOT_TO_START, engine.requestStart(env));
        int guard = 0;
        while (engine.temperatureC() >= I4.restartBelowC() && guard++ < 20 * 60 * 20) {
            engine.tick(env);
        }
        assertEquals(EngineNotice.NONE, engine.requestStart(env));
        assertEquals(EngineState.CRANKING, engine.state());
    }

    @Test
    void idleFuelUseIsSmallAndFullPowerUseIsLarger() {
        FakeEnv env = new FakeEnv(100_000, 10_000);
        startAndSettle(env);
        double idleRate = engine.fuelRateMlPerSec();
        engine.setThrottle(1);
        run(env, 160); // rev up first (heavy crank: ~6 s to full speed)
        engine.setLoadTorqueNm(100);
        run(env, 60);
        assertEquals(EngineState.RUNNING, engine.state());
        double loadedRate = engine.fuelRateMlPerSec();
        // Idle overcomes friction + closed-throttle pumping loss: ≈ 0.25 mB/s (a full 8000 mB tank idles ≈ 8 h).
        assertTrue(idleRate > 0 && idleRate < 0.4, "idle " + idleRate);
        assertTrue(loadedRate > 3 && loadedRate < 12, "loaded " + loadedRate);
    }

    @Test
    void alreadyTurningEngineStartsWithoutElectricEnergy() {
        // Bump start: an engine turned by the drivetrain (here: restored while spinning) needs no starter energy.
        FakeEnv env = new FakeEnv(1000, 0);
        assertEquals(EngineNotice.NO_ENERGY, engine.requestStart(env), "a stopped engine needs the starter");
        engine.restore(new EngineController.Snapshot(EngineState.STOPPED, EngineNotice.NONE, 900, 20, 0, 0, 0, false));
        assertEquals(EngineNotice.NONE, engine.requestStart(env));
        assertEquals(EngineState.RUNNING, engine.state(), "above starter speed it fires straight away (no cranking, no starter sound)");
        for (int i = 0; i < 200 && engine.state() == EngineState.CRANKING; i++) {
            engine.tick(env);
        }
        assertEquals(EngineState.RUNNING, engine.state());
        assertEquals(0, env.energyUsed);
    }

    @Test
    void slowlyTurningEngineStillCranksWithTheStarter() {
        FakeEnv env = new FakeEnv(1000, 10_000);
        engine.restore(new EngineController.Snapshot(EngineState.STOPPED, EngineNotice.NONE, I4.starterNoLoadRpm() - 100, 20, 0, 0, 0, false));
        assertEquals(EngineNotice.NONE, engine.requestStart(env));
        assertEquals(EngineState.CRANKING, engine.state());
    }

    @Test
    void stoppedEngineAtAmbientIsAtRestAndDoesNoWork() {
        FakeEnv env = new FakeEnv(1000, 1000);
        engine.tick(env);
        assertTrue(engine.isAtRest(20));
        run(env, 100);
        assertEquals(0, env.fuelUsed);
        assertEquals(0, env.energyUsed);
    }

    @Test
    void snapshotRoundTripPreservesRuntimeState() {
        FakeEnv env = new FakeEnv(1000, 10_000);
        startAndSettle(env);
        engine.setThrottle(0.3);
        EngineController.Snapshot snapshot = engine.snapshot();
        SparkIgnitionEngineController copy = new SparkIgnitionEngineController(I4);
        copy.restore(snapshot);
        assertEquals(snapshot, copy.snapshot());
    }
}
