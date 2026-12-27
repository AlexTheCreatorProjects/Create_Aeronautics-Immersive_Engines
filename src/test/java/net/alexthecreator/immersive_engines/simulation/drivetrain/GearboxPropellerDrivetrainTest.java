package net.alexthecreator.immersive_engines.simulation.drivetrain;

import net.alexthecreator.immersive_engines.api.drivetrain.RotatingMember;
import net.alexthecreator.immersive_engines.simulation.gearbox.ClutchCoupling;
import net.alexthecreator.immersive_engines.simulation.gearbox.CompoundGearSelector;
import net.alexthecreator.immersive_engines.simulation.gearbox.CvtRatioControl;
import net.alexthecreator.immersive_engines.simulation.gearbox.GearboxKind;
import net.alexthecreator.immersive_engines.simulation.gearbox.GearboxMath;
import net.alexthecreator.immersive_engines.simulation.gearbox.RatioControl;
import net.alexthecreator.immersive_engines.simulation.propeller.PropellerRotor;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.ArrayList;

/**
 * Two I4 engines at full throttle → gearbox (built-in clutch) → large propeller, stepped like
 * {@code GearboxControllerBlockEntity}: clutch update, then the input network, then the output network.
 */
class GearboxPropellerDrivetrainTest {
    private static final double DT = 0.05;

    /** The gearbox input/output members, as in the block entity. */
    static final class Gearbox {
        final GearboxKind kind;
        final RatioControl ratio;
        final ClutchCoupling clutch = new ClutchCoupling();
        int target;
        double inputRpm;
        double outputRpm;

        Gearbox(GearboxKind kind, int target) {
            this.kind = kind;
            this.ratio = kind == GearboxKind.MECHANICAL ? new CompoundGearSelector() : new CvtRatioControl();
            this.target = target;
        }

        final RotatingMember input = new Simple() {
            public double inertiaKgM2() { return 0.05; }
            public double rpm() { return inputRpm; }
            public double resistTorqueNm(double rpm) {
                return rpm > 0 ? GearboxMath.lossTorqueNm(ratio.meshingStages(), rpm) + clutch.torqueInNm() : 0;
            }
            public void endStep(double rpm) { inputRpm = rpm < 0.5 ? 0 : rpm; }
        };

        final RotatingMember output = new Simple() {
            public double inertiaKgM2() { return 0.02; }
            public double rpm() { return outputRpm; }
            public double driveTorqueNm(double rpm) { return clutch.torqueOutNm(); }
            public double resistTorqueNm(double rpm) { return rpm > 0 ? 0.5 + 0.1 * rpm / 1000.0 : 0; }
            public void endStep(double rpm) { outputRpm = rpm < 0.5 ? 0 : rpm; }
        };

        /** Power demand of the input engines (their throttle), as the gearbox block entity reads it. */
        double throttle;

        void tick(double jIn, double jOut) {
            ratio.tick(inputRpm, outputRpm, clutch.torqueOutNm(), throttle, target);
            clutch.update(ratio.ratio(), inputRpm, outputRpm, jIn, jOut, DT, GearboxMath.guardRpm(kind, target));
        }
    }

    abstract static class Simple implements RotatingMember {
        public boolean isAtRest() { return false; }
        public void beginStep() { }
        public double driveTorqueNm(double rpm) { return 0; }
        public void afterSubstep(double rpmAfter, double dtSeconds, double shaftTorqueNm) { }
    }

    /** Runs the setup and returns {max heat fraction, seized?, final prop rpm, final engine rpm}. */
    static double[] run(GearboxKind kind, int target, int engines, int seconds, boolean print) {
        Gearbox gearbox = new Gearbox(kind, target);
        PropellerRotor prop = new PropellerRotor();
        List<DrivetrainSolverTest.EngineMember> motors = new ArrayList<>();
        List<DrivetrainSolver.Entry> in = new ArrayList<>();
        for (int i = 0; i < engines; i++) {
            DrivetrainSolverTest.EngineMember e = new DrivetrainSolverTest.EngineMember(new DrivetrainSolverTest.Env(10_000_000, 1_000_000));
            motors.add(e);
            in.add(new DrivetrainSolver.Entry(e, 1));
        }
        in.add(new DrivetrainSolver.Entry(gearbox.input, 1));
        List<DrivetrainSolver.Entry> out = List.of(new DrivetrainSolver.Entry(gearbox.output, 1), new DrivetrainSolver.Entry(prop, 1));
        double jIn = in.stream().mapToDouble(e -> e.member().inertiaKgM2()).sum();
        double jOut = gearbox.output.inertiaKgM2() + prop.inertiaKgM2();
        for (DrivetrainSolverTest.EngineMember e : motors) {
            e.engine.requestStart(e.env);
        }
        double maxHeat = 0;
        boolean seized = false;
        for (int tick = 0; tick < seconds * 20; tick++) {
            if (tick == 200) {
                motors.forEach(e -> e.engine.setThrottle(1));
                gearbox.throttle = 1;
            }
            gearbox.tick(jIn, jOut);
            DrivetrainSolver.step(in, false);
            DrivetrainSolver.step(out, false);
            maxHeat = Math.max(maxHeat, gearbox.clutch.heatFraction());
            seized |= gearbox.clutch.isSeized();
            if (print && tick >= 280 && tick % 10 == 0) {
                System.out.printf("%s t=%5.1fs in=%5.0f out=%5.0f r=%.3f clutch=%7.1f N·m %s heat=%3.0f%% slip=%.1f kW%n", kind, tick * DT,
                        gearbox.inputRpm, gearbox.outputRpm, gearbox.ratio.ratio(), gearbox.clutch.torqueOutNm(),
                        gearbox.clutch.state(gearbox.inputRpm, gearbox.outputRpm), gearbox.clutch.heatFraction() * 100,
                        gearbox.clutch.slipLossW(gearbox.inputRpm, gearbox.outputRpm) / 1000);
            }
        }
        return new double[]{maxHeat, seized ? 1 : 0, prop.rpm(), gearbox.inputRpm};
    }

    /** Bug: with 2 engines at full throttle the clutch seized for every target from 6000 up. */
    @Test
    void fullThrottleNeverSeizesTheClutchAndTheShiftPointsReachTheTarget() {
        for (GearboxKind kind : GearboxKind.values()) {
            for (int engines = 1; engines <= 2; engines++) {
                for (int target : new int[]{2000, 5000, 6200, 10_000}) {
                    double[] r = run(kind, target, engines, 60, false);
                    System.out.printf("%s, %d engine(s), target %d: max heat %.0f%%, prop %.0f RPM, engines %.0f RPM%n",
                            kind, engines, target, r[0] * 100, r[2], r[3]);
                    assertTrue(r[1] == 0, kind + " " + engines + " engines, target " + target + ": clutch seized");
                    assertTrue(r[0] < 0.6, kind + " " + engines + " engines, target " + target + ": heat " + r[0]);
                    if (engines == 2 && target <= 6200) { // mechanical: nearest fixed ratio, within 10 %
                        assertTrue(Math.abs(r[2] - target) < (kind == GearboxKind.MECHANICAL ? 0.1 : 0.02) * target, kind + ": target " + target + " not reached: " + r[2]);
                    }
                }
            }
        }
    }
}
