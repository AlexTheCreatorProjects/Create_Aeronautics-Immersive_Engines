package net.alexthecreator.immersive_engines.simulation.gearbox;

import net.alexthecreator.immersive_engines.simulation.engine.EngineUnits;
import net.alexthecreator.immersive_engines.simulation.drivetrain.DrivetrainSolver;
import net.alexthecreator.immersive_engines.simulation.drivetrain.HighSpeedNetwork;
import net.alexthecreator.immersive_engines.simulation.drivetrain.RotatingMember;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GearboxMathTest {
    private static double error(double ratio, double desired) {
        return Math.abs(Math.log(ratio / desired));
    }

    @Test
    void compoundRatiosAreDistinctAscendingAndSpanOneNinthToNine() {
        List<GearboxMath.CompoundRatio> list = GearboxMath.COMPOUND_RATIOS;
        for (int i = 1; i < list.size(); i++) {
            assertTrue(list.get(i).ratio() > list.get(i - 1).ratio() * (1 + 1e-9), "strictly ascending at " + i);
        }
        assertEquals(1.0 / 9.0, list.get(0).ratio(), 1e-12);
        assertEquals(9.0, list.get(list.size() - 1).ratio(), 1e-12);
        GearboxMath.CompoundRatio direct = list.get(GearboxMath.directIndex());
        assertEquals(1.0, direct.ratio(), 1e-12);
        assertEquals(0, direct.meshingStages(), "1:1 is kept as the locked (lossless) combination");
        // every product of two stage pairs is representable
        for (GearboxMath.GearPair a : GearboxMath.STAGE_PAIRS) {
            for (GearboxMath.GearPair b : GearboxMath.STAGE_PAIRS) {
                double r = a.ratio() * b.ratio();
                assertTrue(list.stream().anyMatch(c -> Math.abs(c.ratio() - r) < 1e-9), "missing " + r);
            }
        }
    }

    @Test
    void bestIndexIsTheClosestRatioInLogSpace() {
        for (int target : new int[]{37, 400, 999, 1000, 2500, 5250, 9000}) {
            double input = 3000;
            int best = GearboxMath.bestCompoundIndex(input, target);
            double bestError = error(GearboxMath.COMPOUND_RATIOS.get(best).ratio(), target / input);
            for (GearboxMath.CompoundRatio r : GearboxMath.COMPOUND_RATIOS) {
                assertTrue(bestError <= error(r.ratio(), target / input) + 1e-12, "target " + target);
            }
        }
    }

    @Test
    void equalTargetUsesDirectDrive() {
        assertEquals(GearboxMath.directIndex(), GearboxMath.bestCompoundIndex(2000, 2000));
    }

    @Test
    void edgeCases() {
        assertEquals(-1, GearboxMath.bestCompoundIndex(10, 1000), "input too slow: no decision");
        assertEquals(-1, GearboxMath.bestCompoundIndex(Double.NaN, 1000));
        assertEquals(0, GearboxMath.bestCompoundIndex(3000, 0), "target 0: lowest ratio");
        assertEquals(GearboxMath.COMPOUND_RATIOS.size() - 1, GearboxMath.bestCompoundIndex(100, 10_000),
                "unreachable high target saturates at the top ratio");
        assertEquals(0, GearboxMath.bestCompoundIndex(9000, 1), "unreachable low target saturates at the bottom");
        assertEquals(GearboxMath.MAX_TARGET_RPM, GearboxMath.clampTarget(50_000));
        assertEquals(0, GearboxMath.clampTarget(-5));
    }

    @Test
    void hysteresisHoldsANearlyAsGoodRatio() {
        int direct = GearboxMath.directIndex();
        // desired 1.02: the direct ratio is within the hysteresis band of any better ratio
        assertEquals(direct, GearboxMath.selectCompoundIndex(1000, 1020, direct));
        // desired 2: clearly better ratio available
        assertNotEquals(direct, GearboxMath.selectCompoundIndex(1000, 2000, direct));
        assertEquals(direct, GearboxMath.selectCompoundIndex(20, 2000, direct), "no shift below minimum input");
    }

    @Test
    void shiftPointsKeepTheEngineOutOfTheLuggingRange() {
        assertEquals(1.0, GearboxMath.desiredRatio(1.0, 5000, 5000, 0, 1.0, 6200), 1e-12, "no upshift below the upshift speed");
        assertEquals(6200.0 / 6000, GearboxMath.desiredRatio(1.0, 6000, 6000, 0, 1.0, 6200), 1e-12, "upshift above it");
        assertEquals(0.5, GearboxMath.desiredRatio(1.0, 5000, 5000, 0, 1.0, 2500), 1e-12, "downshift to the target at any speed");
        assertEquals(6600.0 / GearboxMath.downshiftRpm(1.0), GearboxMath.desiredRatio(3.0, 2200, 6600, 0, 1.0, 6200), 1e-12,
                "a lugging engine gets the ratio that puts it back at the downshift speed");
        assertEquals(3300.0 / 3000, GearboxMath.desiredRatio(1.0, 3000, 3000, 0, 0.0, 3300), 1e-12,
                "idle demand: low shift points, so a slow cruising engine may still shift up");
        assertEquals(2.0, GearboxMath.desiredRatio(1.0, 1000, 1000, 0, Double.NaN, 2000), 1e-12,
                "no engine on the input (e.g. behind another gearbox): no shift points");
        assertEquals(0, GearboxMath.selectCompoundIndex(800, 0, 0, 1.0, 6200, GearboxMath.directIndex()), "standstill: lowest gear");
        assertEquals(GearboxMath.CVT_MIN_RATIO, GearboxMath.nextCvtRatio(GearboxMath.CVT_MIN_RATIO, 800, 0, 0, 1.0, 6200), 1e-12,
                "idling CVT stays at its lowest ratio despite a high target");
        assertEquals(1.0, GearboxMath.desiredRatio(1.0, 6000, 6000, 200, 1.0, 10_000), 1e-12, // cbrt(0.8·250·1²/200) = 1
                "no upshift that would load the clutch past 80 % of its rating (200 N·m × ratio)");
        assertEquals(5000.0 / 6000, GearboxMath.desiredRatio(1.6, 6000, 5000, 160, 1.0, 10_000), 1e-12, "slipping clutch: the output's ratio");
    }

    @Test
    void selectorWaitsTheDwellTimeBetweenShifts() {
        CompoundGearSelector selector = new CompoundGearSelector();
        assertTrue(selector.tick(6000, 6000 * selector.ratio(), 0, 1.0, 10_000), "first shift is immediate");
        double afterFirst = selector.ratio();
        for (int i = 0; i < GearboxMath.SHIFT_DWELL_TICKS; i++) {
            assertFalse(selector.tick(6000, 6000 * selector.ratio(), 0, 1.0, 1500), "dwell tick " + i);
        }
        assertEquals(afterFirst, selector.ratio());
        assertTrue(selector.tick(6000, 6000 * selector.ratio(), 0, 1.0, 1500));
        assertTrue(selector.ratio() < afterFirst);
    }

    @Test
    void selectorStateRoundTripsAndRejectsGarbage() {
        CompoundGearSelector a = new CompoundGearSelector();
        a.tick(6000, 6000, 0, 1.0, 10_000);
        CompoundGearSelector b = new CompoundGearSelector();
        b.loadState(a.saveState());
        assertEquals(a.ratio(), b.ratio());
        b.loadState(9999);
        assertEquals(GearboxMath.directIndex(), b.index());
    }

    @Test
    void cvtConvergesWithBoundedStepsAndSaturates() {
        CvtRatioControl cvt = new CvtRatioControl();
        double previous = cvt.ratio();
        int changes = 0;
        for (int t = 0; t < 400; t++) {
            if (cvt.tick(6000, cvt.ratio() * 6000, 0, 1.0, 9000)) {
                changes++;
                assertTrue(Math.abs(Math.log(cvt.ratio() / previous)) <= GearboxMath.CVT_MAX_STEP + 1e-12);
                previous = cvt.ratio();
            }
        }
        assertEquals(1.5, cvt.ratio(), 1.5 * 0.01, "tracks the target within the deadband");
        assertTrue(changes < 400 / GearboxMath.CVT_UPDATE_TICKS, "changes rate-limited");
        for (int t = 0; t < 400; t++) {
            cvt.tick(8000, cvt.ratio() * 8000, 0, 1.0, 1000);
        }
        assertEquals(GearboxMath.CVT_MIN_RATIO, cvt.ratio(), GearboxMath.CVT_MIN_RATIO * GearboxMath.CVT_DEADBAND, "saturates at the low end");
        double held = cvt.ratio();
        for (int t = 0; t < 50; t++) {
            assertFalse(cvt.tick(10, 0, 0, 1.0, 100), "input below minimum: hold");
        }
        assertEquals(held, cvt.ratio());
        cvt.loadState(Double.NaN);
        assertEquals(1.0, cvt.ratio());
    }

    @Test
    void lossModel() {
        assertEquals(0, GearboxMath.lossTorqueNm(0, 5000), "direct drive loses nothing");
        assertEquals(0, GearboxMath.lossTorqueNm(2, 0));
        assertEquals(0.5 + 0.15 * 2, GearboxMath.lossTorqueNm(1, 2000), 1e-12);
        assertEquals(2 * GearboxMath.lossTorqueNm(1, 2000), GearboxMath.lossTorqueNm(2, 2000), 1e-12);
    }

    /** Constant-torque motor or viscous brake. */
    private static class Member implements RotatingMember {
        final double inertia;
        final double driveNm;
        final double viscousNmPerRpm;
        double rpm;

        Member(double inertia, double driveNm, double viscousNmPerRpm) {
            this.inertia = inertia;
            this.driveNm = driveNm;
            this.viscousNmPerRpm = viscousNmPerRpm;
        }

        @Override public double inertiaKgM2() { return inertia; }
        @Override public double rpm() { return rpm; }
        @Override public boolean isAtRest() { return rpm == 0; }
        @Override public void beginStep() { }
        @Override public double driveTorqueNm(double r) { return driveNm; }
        @Override public double resistTorqueNm(double r) { return viscousNmPerRpm * r; }
        @Override public void afterSubstep(double r, double dt, double shaft) { }
        @Override public void endStep(double r) { rpm = r; }
        @Override public void onFrozen(HighSpeedNetwork.Status reason) { }
    }

    /** Two separate groups (input: motor + gearbox hub, output: clutch drum + load) joined by the clutch, as in game. */
    private static final class Rig {
        final ClutchCoupling clutch = new ClutchCoupling();
        final Member motor;
        final Member load;
        final double ratio;
        final Member hub;
        final Member drum;
        final List<DrivetrainSolver.Entry> input;
        final List<DrivetrainSolver.Entry> output;

        double limitRpm = Double.POSITIVE_INFINITY;

        Rig(double motorNm, double loadViscous, double loadInertia, double ratio) {
            this(motorNm, 0, loadViscous, loadInertia, ratio);
        }

        /** {@code motorViscous}: motor torque falls with speed (gives the motor a free-running speed, like an engine). */
        Rig(double motorNm, double motorViscous, double loadViscous, double loadInertia, double ratio) {
            this.ratio = ratio;
            motor = new Member(0.3, motorNm, motorViscous);
            load = new Member(loadInertia, 0, loadViscous);
            hub = new Member(0.05, 0, 0) {
                @Override public double resistTorqueNm(double r) {
                    return r > 0 ? GearboxMath.lossTorqueNm(1, r) + clutch.torqueInNm() : 0;
                }
            };
            drum = new Member(0.02, 0, 0) {
                @Override public double driveTorqueNm(double r) { return clutch.torqueOutNm(); }
            };
            input = List.of(new DrivetrainSolver.Entry(motor, 1), new DrivetrainSolver.Entry(hub, 1));
            output = List.of(new DrivetrainSolver.Entry(drum, 1), new DrivetrainSolver.Entry(load, 1));
        }

        /** Input side (motor and gearbox hub) already turning together. */
        void startInput(double rpm) {
            motor.rpm = rpm;
            hub.rpm = rpm;
        }

        void run(int ticks) {
            for (int i = 0; i < ticks; i++) {
                clutch.update(ratio, motor.rpm, load.rpm, 0.35, 0.02 + load.inertia, 0.05, limitRpm);
                DrivetrainSolver.step(input, false);
                DrivetrainSolver.step(output, false);
            }
        }
    }

    @Test
    void clutchCapacityCurve() {
        assertEquals(0, GearboxMath.clutchCapacityNm(800), "idle: open");
        assertEquals(0, GearboxMath.clutchCapacityNm(GearboxMath.CLUTCH_ENGAGE_RPM));
        assertEquals(GearboxMath.CLUTCH_RATED_NM / 2, GearboxMath.clutchCapacityNm(1750), 1e-9);
        assertEquals(GearboxMath.CLUTCH_RATED_NM, GearboxMath.clutchCapacityNm(6000), 1e-9);
    }

    @Test
    void couplingNeverDrivesAnOverrunningOutput() {
        assertEquals(0, GearboxMath.couplingTorqueOutNm(1.0, 3000, 3100, 0.35, 0.8, 100, 0, 0.05, Double.POSITIVE_INFINITY), "freewheel");
        assertEquals(0, GearboxMath.couplingTorqueOutNm(0.5, 3000, 1600, 0.35, 0.8, 100, 0, 0.05, Double.POSITIVE_INFINITY), "freewheel after downshift");
        assertEquals(0, GearboxMath.couplingTorqueOutNm(1.0, 900, 0, 0.35, 0.8, 100, 0, 0.05, Double.POSITIVE_INFINITY), "below engagement");
        double capOut = GearboxMath.clutchCapacityNm(3000) / 2.0;
        assertEquals(capOut, GearboxMath.couplingTorqueOutNm(2.0, 3000, 0, 0.35, 0.8, 100, 0, 0.05, Double.POSITIVE_INFINITY), 1e-9,
                "large slip: limited to capacity / ratio");
    }

    @Test
    void overspeedGuardAndNeutral() {
        assertEquals(0, GearboxMath.couplingTorqueOutNm(4.0, 3000, 1900, 0.35, 0.8, 100, 0, 0.05, GearboxMath.guardRpm(1500)),
                "mechanical: output above 1.2 × target: not driven");
        assertTrue(GearboxMath.couplingTorqueOutNm(4.0, 3000, 1700, 0.35, 0.8, 100, 0, 0.05, GearboxMath.guardRpm(1500)) > 0);
        assertEquals(0, GearboxMath.guardRpm(0), "target 0 = neutral");
        assertEquals(0, GearboxMath.couplingTorqueOutNm(1.0, 3000, 0, 0.35, 0.8, 100, 0, 0.05, GearboxMath.guardRpm(0)));
    }

    /** User report 7.2: CVT target 1000 with a fast engine (ratio stuck at 0.25 → 1250) swung 1100 ↔ 1300. */
    @Test
    void governorHoldsAnUnreachableTargetSmoothly() {
        Rig rig = new Rig(100, 0.02, 0.01, 0.4, GearboxMath.CVT_MIN_RATIO); // motor runs free at 5000 RPM
        rig.limitRpm = GearboxMath.guardRpm(GearboxKind.ADVANCED, 1000);
        rig.startInput(4000);
        double max = 0;
        for (int t = 0; t < 600; t++) {
            rig.run(1);
            max = Math.max(max, rig.load.rpm);
        }
        assertTrue(rig.motor.rpm * GearboxMath.CVT_MIN_RATIO > 1100, "gears alone would overdrive: " + rig.motor.rpm);
        assertTrue(max <= 1000 * 1.02, "overshoot: " + max);
        double lo = Double.MAX_VALUE, hi = 0;
        for (int t = 0; t < 400; t++) {
            rig.run(1);
            lo = Math.min(lo, rig.load.rpm);
            hi = Math.max(hi, rig.load.rpm);
        }
        assertEquals(1000, lo, 10, "held at the target (min)");
        assertEquals(1000, hi, 10, "held at the target (max)");
        assertTrue(rig.clutch.slipLossW(rig.motor.rpm, rig.load.rpm) > 0, "the governor slips");
    }

    @Test
    void lockedSteadyStateKeepsTheRatioAndBalancesPower() {
        Rig rig = new Rig(100, 0.01, 0.8, 2.0);
        rig.startInput(2000); // already above engagement
        rig.run(4000);
        double nIn = rig.motor.rpm;
        double nOut = rig.load.rpm;
        assertEquals(ClutchCoupling.State.LOCKED, rig.clutch.state(nIn, nOut));
        assertEquals(2.0 * nIn, nOut, 0.002 * nOut, "n_out = r · n_in when locked");
        double toRad = Math.PI / 30.0;
        double pIn = 100 * nIn * toRad;
        double pOut = 0.01 * nOut * nOut * toRad;
        double pLoss = GearboxMath.lossTorqueNm(1, nIn) * nIn * toRad + rig.clutch.slipLossW(nIn, nOut);
        assertEquals(pIn, pOut + pLoss, pIn * 0.005, "P_in = P_out + losses");
        assertTrue(rig.clutch.slipLossW(nIn, nOut) < 0.01 * pIn, "a locked clutch barely slips");
    }

    @Test
    void heavyLoadIsTakenUpBySlipInsteadOfStoppingTheInput() {
        // 2000 RPM motor meets a stopped 0.8 kg·m² load: a rigid join would drop it to ~550 RPM at once.
        Rig rig = new Rig(60, 0.001, 0.8, 1.0);
        rig.startInput(2000);
        rig.run(1);
        assertTrue(rig.motor.rpm > 1700, "input dropped too much in one tick: " + rig.motor.rpm);
        rig.run(400);
        assertTrue(rig.load.rpm > 1000, "load not brought up to speed: " + rig.load.rpm);
    }

    @Test
    void outputFreewheelsWhenTheInputStops() {
        Rig rig = new Rig(80, 0.002, 0.8, 1.0);
        rig.startInput(2000);
        rig.run(1000);
        double before = rig.load.rpm;
        assertTrue(before > 2000);
        Rig coast = new Rig(0, 0.002, 0.8, 1.0);
        coast.startInput(rig.motor.rpm);
        coast.load.rpm = rig.load.rpm;
        Member friction = new Member(0, 0, 0.5); // engine off: only its friction
        List<DrivetrainSolver.Entry> input = List.of(new DrivetrainSolver.Entry(coast.motor, 1),
                new DrivetrainSolver.Entry(coast.hub, 1), new DrivetrainSolver.Entry(friction, 1));
        for (int i = 0; i < 100; i++) {
            coast.clutch.update(1.0, coast.motor.rpm, coast.load.rpm, 0.35, 0.82, 0.05, Double.POSITIVE_INFINITY);
            DrivetrainSolver.step(input, false);
            DrivetrainSolver.step(coast.output, false);
        }
        assertTrue(coast.motor.rpm < 1, "input kept turning by the output: " + coast.motor.rpm);
        assertTrue(coast.load.rpm > 0.5 * before, "output should coast on its own: " + coast.load.rpm);
        assertEquals(0, coast.clutch.torqueOutNm());
    }
}
