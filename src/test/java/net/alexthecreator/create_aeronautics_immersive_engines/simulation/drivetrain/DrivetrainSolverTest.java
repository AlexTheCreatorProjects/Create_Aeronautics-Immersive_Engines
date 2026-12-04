package net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain;

import net.alexthecreator.create_aeronautics_immersive_engines.simulation.engine.EngineController;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.engine.EngineDefinitions;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.engine.EngineEnvironment;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.engine.EngineNotice;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.engine.EngineState;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.engine.EngineUnits;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.engine.SparkIgnitionEngineController;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DrivetrainSolverTest {
    /** Generous fuel tank + FE buffer. */
    static final class Env implements EngineEnvironment {
        int fuel;
        int energy;

        Env(int fuel, int energy) {
            this.fuel = fuel;
            this.energy = energy;
        }

        @Override
        public int drainFuel(int amountMb, boolean simulate) {
            int n = Math.min(amountMb, fuel);
            if (!simulate) {
                fuel -= n;
            }
            return n;
        }

        @Override
        public int extractStarterEnergy(int amountFe, boolean simulate) {
            int n = Math.min(amountFe, energy);
            if (!simulate) {
                energy -= n;
            }
            return n;
        }

        @Override
        public double ambientTemperatureC() {
            return 20;
        }
    }

    /** Engine as a member, exactly like the block entity's adapter. */
    static final class EngineMember implements RotatingMember {
        final EngineController engine = new SparkIgnitionEngineController(EngineDefinitions.GASOLINE_I4);
        final Env env;

        EngineMember(Env env) {
            this.env = env;
        }

        @Override public double inertiaKgM2() { return engine.definition().inertiaKgM2(); }
        @Override public double rpm() { return engine.rpm(); }
        @Override public boolean isAtRest() { return engine.isAtRest(20); }
        @Override public void beginStep() { engine.beginStep(env); }
        @Override public double driveTorqueNm(double rpm) { return engine.stepDriveTorque(rpm); }
        @Override public double resistTorqueNm(double rpm) { return engine.stepResistTorque(rpm); }
        @Override public void afterSubstep(double rpmAfter, double dt, double shaft) { engine.stepAfterSubstep(rpmAfter, dt, shaft); }
        @Override public void endStep(double rpm) { engine.endStep(rpm); }
    }

    /** Constant-torque brake with a small flywheel (like the creative dynamometer). */
    static class Brake implements RotatingMember {
        double brakeNm;
        double rpm;
        final double inertia;

        Brake(double brakeNm, double inertia) {
            this.brakeNm = brakeNm;
            this.inertia = inertia;
        }

        @Override public double inertiaKgM2() { return inertia; }
        @Override public double rpm() { return rpm; }
        @Override public boolean isAtRest() { return rpm == 0; }
        @Override public void beginStep() { }
        @Override public double driveTorqueNm(double r) { return 0; }
        @Override public double resistTorqueNm(double r) { return r > 0 ? brakeNm : 0; }
        @Override public void afterSubstep(double r, double dt, double shaft) { }
        @Override public void endStep(double r) { rpm = r; }
    }

    private static void run(List<DrivetrainSolver.Entry> entries, int ticks) {
        for (int i = 0; i < ticks; i++) {
            DrivetrainSolver.step(entries, false);
        }
    }

    private static EngineMember runningEngine() {
        EngineMember m = new EngineMember(new Env(1_000_000, 100_000));
        assertEquals(EngineNotice.NONE, m.engine.requestStart(m.env));
        return m;
    }

    @Test
    void joiningConservesAngularMomentum() {
        Brake a = new Brake(0, 1.0);
        Brake b = new Brake(0, 1.0);
        a.rpm = 1000;
        assertEquals(500, EngineUnits.radPerSecToRpm(DrivetrainSolver.commonOmega(List.of(
                new DrivetrainSolver.Entry(a, 1), new DrivetrainSolver.Entry(b, 1)))), 1e-9);
        // Through a 2:1 reduction: b turns at half speed; equal momentum about the reference.
        a.rpm = 1000;
        b.rpm = 0;
        double ref = EngineUnits.radPerSecToRpm(DrivetrainSolver.commonOmega(List.of(
                new DrivetrainSolver.Entry(a, 1), new DrivetrainSolver.Entry(b, 0.5))));
        assertEquals(1000 * 1.0 / (1.0 + 0.25), ref, 1e-9);
    }

    @Test
    void engineSoloInSolverMatchesStandaloneTick() {
        EngineMember viaSolver = runningEngine();
        EngineController standalone = new SparkIgnitionEngineController(EngineDefinitions.GASOLINE_I4);
        Env env = new Env(1_000_000, 100_000);
        standalone.requestStart(env);
        List<DrivetrainSolver.Entry> group = List.of(new DrivetrainSolver.Entry(viaSolver, 1));
        for (int i = 0; i < 300; i++) {
            if (i == 150) {
                viaSolver.engine.setThrottle(1);
                standalone.setThrottle(1);
            }
            DrivetrainSolver.step(group, false);
            standalone.tick(env);
            assertEquals(standalone.rpm(), viaSolver.engine.rpm(), 1e-6, "tick " + i);
        }
    }

    @Test
    void speedFactorScalesTorqueAndConservesPower() {
        // Solver support for ratios (no current block uses one): a member at k = 0.5 turns at half speed.

        EngineMember engine = runningEngine();
        Brake brake = new Brake(0, 0.05);
        List<DrivetrainSolver.Entry> group = List.of(
                new DrivetrainSolver.Entry(engine, 1.0), new DrivetrainSolver.Entry(brake, 0.5));
        run(group, 100);
        engine.engine.setThrottle(1);
        run(group, 200); // rev up unloaded
        brake.brakeNm = 160; // at the secondary shaft
        run(group, 400); // settle
        assertEquals(EngineState.RUNNING, engine.engine.state());
        assertEquals(engine.engine.rpm() * 0.5, brake.rpm, 1e-6, "secondary turns at half speed");
        assertEquals(80, engine.engine.shaftTorqueNm(), 0.5, "160 N·m at the secondary = 80 N·m at the engine");
        double brakePower = EngineUnits.powerWatts(brake.brakeNm, brake.rpm);
        assertEquals(brakePower, engine.engine.shaftPowerW(), brakePower * 0.01, "lossless: engine shaft power = brake power");
    }

    @Test
    void twoEnginesAddTheirTorqueInsteadOfAveraging() {
        // One engine cannot hold 200 N·m (max net ≈ 124 N·m) and stalls ...
        EngineMember single = runningEngine();
        Brake brake1 = new Brake(0, 0.05);
        List<DrivetrainSolver.Entry> one = List.of(new DrivetrainSolver.Entry(single, 1), new DrivetrainSolver.Entry(brake1, 1));
        run(one, 100);
        single.engine.setThrottle(1);
        run(one, 200);
        brake1.brakeNm = 200;
        run(one, 400);
        assertEquals(EngineState.STALLED, single.engine.state());

        // ... two coupled engines share it: each delivers half.
        EngineMember a = runningEngine();
        EngineMember b = runningEngine();
        Brake brake = new Brake(0, 0.05);
        List<DrivetrainSolver.Entry> two = List.of(new DrivetrainSolver.Entry(a, 1), new DrivetrainSolver.Entry(b, 1),
                new DrivetrainSolver.Entry(brake, 1));
        run(two, 150);
        a.engine.setThrottle(1);
        b.engine.setThrottle(1);
        run(two, 300);
        brake.brakeNm = 200;
        run(two, 400);
        assertEquals(EngineState.RUNNING, a.engine.state());
        assertEquals(EngineState.RUNNING, b.engine.state());
        assertEquals(a.engine.rpm(), b.engine.rpm(), 1e-9, "rigidly coupled");
        assertEquals(100, a.engine.shaftTorqueNm(), 1.0);
        assertEquals(100, b.engine.shaftTorqueNm(), 1.0);
    }

    @Test
    void runningEngineBumpStartsACoupledEngineWithoutStarterEnergy() {
        EngineMember driver = runningEngine();
        EngineMember dead = new EngineMember(new Env(1000, 0)); // fuel but no FE
        assertEquals(EngineNotice.NO_ENERGY, dead.engine.requestStart(dead.env), "standing still it needs the starter");
        // Start the driver on its own (clutch open), then engage the clutch: both lock at the common speed.
        List<DrivetrainSolver.Entry> alone = List.of(new DrivetrainSolver.Entry(driver, 1));
        run(alone, 200);
        driver.engine.setThrottle(0.5);
        run(alone, 100);
        double before = driver.engine.rpm();
        List<DrivetrainSolver.Entry> coupled = List.of(new DrivetrainSolver.Entry(driver, 1), new DrivetrainSolver.Entry(dead, 1));
        DrivetrainSolver.step(coupled, false);
        assertTrue(driver.engine.rpm() < before * 0.6, "engaging halves the speed (equal inertia): " + driver.engine.rpm());
        run(coupled, 60);
        assertTrue(dead.engine.rpm() > dead.engine.definition().minFiringRpm(), "the stopped engine is dragged along: " + dead.engine.rpm());
        assertEquals(EngineState.STOPPED, dead.engine.state());
        assertEquals(EngineNotice.NONE, dead.engine.requestStart(dead.env));
        run(coupled, 100);
        assertEquals(EngineState.RUNNING, dead.engine.state());
        assertEquals(0, dead.env.energy);
    }

    @Test
    void starterCannotCrankAgainstASecondStoppedEngine() {
        // Documented consequence of rigid coupling: open the clutch to start, then engage.
        EngineMember driver = runningEngine();
        EngineMember dead = new EngineMember(new Env(1000, 0));
        run(List.of(new DrivetrainSolver.Entry(driver, 1), new DrivetrainSolver.Entry(dead, 1)), 120);
        assertEquals(EngineState.STALLED, driver.engine.state());
        assertEquals(EngineNotice.START_FAILED, driver.engine.notice());
    }

    @Test
    void stoppedEngineDrivenByAnotherSaysStoppedNotStopping() {
        EngineMember a = runningEngine();
        EngineMember b = runningEngine();
        List<DrivetrainSolver.Entry> group = List.of(new DrivetrainSolver.Entry(a, 1), new DrivetrainSolver.Entry(b, 1));
        run(group, 200);
        a.engine.setThrottle(0.6);
        run(group, 100);
        b.engine.requestStop();
        run(group, 20);
        assertEquals(EngineState.STOPPED, b.engine.state(), "fuel cut, turned by the other engine");
        assertEquals(EngineNotice.DRIVEN_WHILE_OFF, b.engine.notice());
        assertTrue(b.engine.rpm() > 500, "still turning with the drivetrain");
        assertTrue(b.engine.shaftTorqueNm() < -1, "and is a load on it");
        assertEquals(EngineState.RUNNING, a.engine.state());
    }

    @Test
    void jammedGroupHoldsEverythingAtRestAndStallsTheEngine() {
        EngineMember engine = runningEngine();
        List<DrivetrainSolver.Entry> group = List.of(new DrivetrainSolver.Entry(engine, 1));
        run(group, 200);
        assertEquals(EngineState.RUNNING, engine.engine.state());
        DrivetrainSolver.step(group, true);
        assertEquals(0, engine.engine.rpm(), 1e-9);
        assertEquals(EngineState.STALLED, engine.engine.state());
    }

    @Test
    void groupWithoutInertiaStopsInstantly() {
        // E.g. a converter (massless) that nothing drives any more: it must not coast.
        Brake massless = new Brake(0, 0.0);
        massless.rpm = 3000;
        DrivetrainSolver.step(List.of(new DrivetrainSolver.Entry(massless, 1)), false);
        assertEquals(0, massless.rpm, 1e-12);
    }

    @Test
    void brakeAtRestHoldsAgainstWeakerDrive() {
        Brake brake = new Brake(50, 0.05);
        RotatingMember weakMotor = new Brake(0, 0.1) {
            @Override public double driveTorqueNm(double r) { return 40; }
            @Override public boolean isAtRest() { return false; }
        };
        List<DrivetrainSolver.Entry> group = List.of(new DrivetrainSolver.Entry(brake, 1), new DrivetrainSolver.Entry(weakMotor, 1));
        run(group, 20);
        assertEquals(0, brake.rpm, 1e-12);
        brake.brakeNm = 30;
        run(group, 20);
        assertTrue(brake.rpm > 0);
    }
}
