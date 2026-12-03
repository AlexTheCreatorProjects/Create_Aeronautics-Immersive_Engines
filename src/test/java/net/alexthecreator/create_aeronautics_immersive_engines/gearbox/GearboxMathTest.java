package net.alexthecreator.create_aeronautics_immersive_engines.gearbox;

import net.alexthecreator.create_aeronautics_immersive_engines.engine.EngineUnits;
import net.alexthecreator.create_aeronautics_immersive_engines.network.DrivetrainSolver;
import net.alexthecreator.create_aeronautics_immersive_engines.network.HighSpeedNetwork;
import net.alexthecreator.create_aeronautics_immersive_engines.network.RotatingMember;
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
    void selectorWaitsTheDwellTimeBetweenShifts() {
        CompoundGearSelector selector = new CompoundGearSelector();
        assertTrue(selector.tick(1000, 2000), "first shift is immediate");
        double afterFirst = selector.ratio();
        for (int i = 0; i < GearboxMath.SHIFT_DWELL_TICKS; i++) {
            assertFalse(selector.tick(1000, 300), "dwell tick " + i);
        }
        assertEquals(afterFirst, selector.ratio());
        assertTrue(selector.tick(1000, 300));
        assertTrue(selector.ratio() < afterFirst);
    }

    @Test
    void selectorStateRoundTripsAndRejectsGarbage() {
        CompoundGearSelector a = new CompoundGearSelector();
        a.tick(1000, 2500);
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
            if (cvt.tick(1000, 2300)) {
                changes++;
                assertTrue(Math.abs(Math.log(cvt.ratio() / previous)) <= GearboxMath.CVT_MAX_STEP + 1e-12);
                previous = cvt.ratio();
            }
        }
        assertEquals(2.3, cvt.ratio(), 2.3 * 0.01, "tracks the target within the deadband");
        assertTrue(changes < 400 / GearboxMath.CVT_UPDATE_TICKS, "changes rate-limited");
        for (int t = 0; t < 400; t++) {
            cvt.tick(1000, 10_000);
        }
        assertEquals(GearboxMath.CVT_MAX_RATIO, cvt.ratio(), 1e-12);
        double held = cvt.ratio();
        for (int t = 0; t < 50; t++) {
            assertFalse(cvt.tick(10, 100), "input below minimum: hold");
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

    /** Gearbox hub as the block entity builds it: input speed, spin loss of its meshing stages. */
    private static RotatingMember hub(int meshes) {
        return new Member(0.05, 0, 0) {
            @Override public double resistTorqueNm(double r) { return GearboxMath.lossTorqueNm(meshes, r); }
        };
    }

    @Test
    void steadyStatePowerBalanceThroughTheRatio() {
        double ratio = 2.0;
        double c = 0.01; // brake N·m per output RPM
        Member motor = new Member(0.1, 100, 0);
        Member brake = new Member(0.05, 0, c);
        List<DrivetrainSolver.Entry> entries = List.of(new DrivetrainSolver.Entry(motor, 1),
                new DrivetrainSolver.Entry(hub(1), 1), new DrivetrainSolver.Entry(brake, ratio));
        for (int i = 0; i < 4000; i++) {
            DrivetrainSolver.step(entries, false);
        }
        double nIn = motor.rpm;
        double nOut = brake.rpm;
        assertEquals(ratio * nIn, nOut, 1e-9, "speed: n_out = r · n_in");
        double wIn = EngineUnits.rpmToRadPerSec(nIn);
        double wOut = EngineUnits.rpmToRadPerSec(nOut);
        double pIn = 100 * wIn;
        double pLoss = GearboxMath.lossTorqueNm(1, nIn) * wIn;
        double pOut = c * nOut * wOut;
        assertTrue(pLoss > 0);
        assertEquals(pIn, pOut + pLoss, pIn * 1e-6, "power: P_in = P_out + P_loss at steady state");
        double tauOut = c * nOut;
        assertEquals((100 - GearboxMath.lossTorqueNm(1, nIn)) / ratio, tauOut, 1e-3, "torque: τ_out = (τ_in − τ_loss) / r");
    }
}
