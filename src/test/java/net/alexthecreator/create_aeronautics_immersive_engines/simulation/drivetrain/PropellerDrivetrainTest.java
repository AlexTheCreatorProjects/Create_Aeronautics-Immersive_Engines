package net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain;

import net.alexthecreator.create_aeronautics_immersive_engines.simulation.engine.EngineNotice;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.engine.EngineState;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.propeller.PropellerMath;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.propeller.PropellerRotor;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The I4 driving the large propeller through the real solver: settling speed, thrust, overspeed with two engines. */
class PropellerDrivetrainTest {
    private static DrivetrainSolverTest.EngineMember engine() {
        return new DrivetrainSolverTest.EngineMember(new DrivetrainSolverTest.Env(1_000_000, 1_000_000));
    }

    private static void run(List<DrivetrainSolver.Entry> group, int ticks) {
        for (int i = 0; i < ticks; i++) {
            DrivetrainSolver.step(group, false);
        }
    }

    @Test
    void oneEngineAtFullThrottleSettlesBelowTheSafeSpeed() {
        DrivetrainSolverTest.EngineMember e = engine();
        PropellerRotor prop = new PropellerRotor();
        List<DrivetrainSolver.Entry> group = List.of(new DrivetrainSolver.Entry(e, 1), new DrivetrainSolver.Entry(prop, 1));
        assertEquals(EngineNotice.NONE, e.engine.requestStart(e.env));
        run(group, 200); // the electric starter can still start the engine with the propeller attached
        assertEquals(EngineState.RUNNING, e.engine.state(), "engine started against the propeller");
        e.engine.setThrottle(1);
        run(group, 800);
        double rpm = prop.rpm();
        System.out.printf("I4 WOT + large propeller: %.0f RPM, %.0f pN, %.1f N·m, %.1f kW%n", rpm, prop.thrustPn(),
                prop.loadTorqueNm(), prop.loadTorqueNm() * rpm * Math.PI / 30 / 1000);
        assertEquals(EngineState.RUNNING, e.engine.state());
        assertTrue(rpm > 4000 && rpm < PropellerMath.SAFE_RPM, "settling speed " + rpm);
        assertTrue(prop.thrustPn() > 1500, "thrust " + prop.thrustPn());
        assertTrue(prop.fatigue() < 1e-3, "only slow normal wear below the safe speed: " + prop.fatigue());

        e.engine.setThrottle(0);
        run(group, 400);
        assertTrue(prop.rpm() < 1500, "throttle back lowers the speed: " + prop.rpm());
    }

    @Test
    void twoEnginesOverspeedTheBladesUntilTheyBreak() {
        DrivetrainSolverTest.EngineMember a = engine();
        DrivetrainSolverTest.EngineMember b = engine();
        PropellerRotor prop = new PropellerRotor();
        List<DrivetrainSolver.Entry> group = List.of(new DrivetrainSolver.Entry(a, 1), new DrivetrainSolver.Entry(b, 1),
                new DrivetrainSolver.Entry(prop, 1));
        a.engine.requestStart(a.env);
        b.engine.requestStart(b.env);
        run(group, 200);
        a.engine.setThrottle(1);
        b.engine.setThrottle(1);
        int ticks = 0;
        while (!prop.isBroken() && ticks < 20 * 120) {
            DrivetrainSolver.step(group, false);
            ticks++;
        }
        System.out.printf("2x I4 WOT: %.0f RPM, broke after %d ticks%n", prop.rpm(), ticks);
        assertTrue(prop.isBroken(), "two engines must overspeed the propeller: " + prop.rpm());
        assertEquals(0, prop.thrustPn());
    }
}
