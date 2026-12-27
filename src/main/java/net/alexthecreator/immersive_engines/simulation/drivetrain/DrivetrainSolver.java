package net.alexthecreator.immersive_engines.simulation.drivetrain;


import net.alexthecreator.immersive_engines.api.drivetrain.RotatingMember;
import net.alexthecreator.immersive_engines.api.engine.EngineUnits;
import java.util.List;

/**
 * Integrates one rigid drivetrain group for one tick (see the package documentation for the equations).
 * Pure Java, explicit Euler with {@link #SUBSTEPS} sub-steps like the standalone engine.
 */
public final class DrivetrainSolver {
    public static final int SUBSTEPS = 4;

    private DrivetrainSolver() {
    }

    /** A member and its speed factor: member speed = k × group reference speed. */
    public record Entry(RotatingMember member, double k) {
        public Entry {
            if (!(k > 0) || Double.isInfinite(k)) {
                throw new IllegalArgumentException("speed factor must be positive and finite: " + k);
            }
        }
    }

    /**
     * Momentum-conserving common reference speed of members that are about to be locked together, rad/s.
     * ω_ref = Σ k·J·ω / Σ k²·J
     */
    public static double commonOmega(List<Entry> entries) {
        double momentum = 0;
        double inertia = 0;
        for (Entry e : entries) {
            double j = e.member().inertiaKgM2();
            momentum += e.k() * j * EngineUnits.rpmToRadPerSec(e.member().rpm());
            inertia += e.k() * e.k() * j;
        }
        return inertia > 0 ? momentum / inertia : 0;
    }

    /**
     * Advances the group one tick.
     *
     * @param locked true for a jammed gear train (inconsistent ratios): nothing can turn, the reference speed is
     *               held at 0 and every member's torque goes into the jam.
     * @return the final reference speed, IE-RPM
     */
    public static double step(List<Entry> entries, boolean locked) {
        if (entries.isEmpty()) {
            return 0;
        }
        double inertia = 0;
        for (Entry e : entries) {
            inertia += e.k() * e.k() * e.member().inertiaKgM2();
        }
        // A group without inertia (e.g. only a converter, nothing driving it) cannot keep turning: it stops at once,
        // like a Create network that lost its source. Members still get a full step (with 0 speed).
        boolean massless = inertia <= 0;
        double omega = locked || massless ? 0 : commonOmega(entries);
        double dt = EngineUnits.SECONDS_PER_TICK / SUBSTEPS;
        int n = entries.size();
        double[] drive = new double[n];
        double[] resist = new double[n];

        for (Entry e : entries) {
            e.member().beginStep();
        }
        for (int s = 0; s < SUBSTEPS; s++) {
            double rpmRef = EngineUnits.radPerSecToRpm(omega);
            double totalDrive = 0;
            double totalResist = 0;
            double cappedDrive = 0;
            double ceilingRad = Double.POSITIVE_INFINITY;
            for (int i = 0; i < n; i++) {
                Entry e = entries.get(i);
                double rpm = e.k() * rpmRef;
                drive[i] = e.member().driveTorqueNm(rpm);
                resist[i] = e.member().resistTorqueNm(rpm);
                totalDrive += e.k() * drive[i];
                totalResist += e.k() * resist[i];
                double cap = e.member().maxDrivenRpm();
                if (drive[i] > 0 && e.k() > 0 && cap < Double.POSITIVE_INFINITY) {
                    cappedDrive += e.k() * drive[i];
                    ceilingRad = Math.min(ceilingRad, EngineUnits.rpmToRadPerSec(Math.max(0, cap) / e.k()));
                }
            }
            double next;
            if (locked || massless || (omega <= 0 && totalDrive <= totalResist)) {
                next = 0; // jammed, or at rest and unable to break away
            } else {
                next = Math.max(0, omega + (totalDrive - totalResist) / inertia * dt);
                if (cappedDrive > 0 && next > ceilingRad) {
                    // capped drivers (clutches) only up to their ceiling; whatever else drives may go further
                    double without = Math.max(0, omega + (totalDrive - cappedDrive - totalResist) / inertia * dt);
                    next = Math.min(next, Math.max(without, Math.max(omega, ceilingRad)));
                }
            }
            double alpha = (next - omega) / dt;
            omega = next;
            double rpmAfter = EngineUnits.radPerSecToRpm(omega);
            for (int i = 0; i < n; i++) {
                Entry e = entries.get(i);
                double shaft = drive[i] - resist[i] - e.member().inertiaKgM2() * e.k() * alpha;
                e.member().afterSubstep(e.k() * rpmAfter, dt, shaft);
            }
        }
        double rpmRef = EngineUnits.radPerSecToRpm(omega);
        for (Entry e : entries) {
            e.member().endStep(e.k() * rpmRef);
        }
        return rpmRef;
    }
}
