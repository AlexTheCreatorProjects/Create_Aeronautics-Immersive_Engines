package net.alexthecreator.create_aeronautics_immersive_engines.compat.create;

import net.alexthecreator.create_aeronautics_immersive_engines.engine.EngineUnits;

/**
 * Conversion between the high-speed (IE-RPM) network and Create's kinetic network at the High-Speed Converter.
 * Pure Java (no Create classes), unit-tested. One fixed formula, no player-selectable ratio.
 *
 * <h2>Speed</h2>
 * Create RPM = min(floor(IE-RPM / {@value #REDUCTION}), Create's configured {@code maxRotationSpeed}) — 6400 IE-RPM
 * maps to 256 Create RPM (Create's default limit), an I4 at full speed gives ≈ 252. Never above Create's limit (it is
 * read, not changed). Integer steps, because every Create speed change re-propagates the Create network.
 *
 * <h2>Stress ↔ power</h2>
 * Create sums stress as su = (stress per RPM) × |RPM|. This addon maps it to power: <b>1 su = {@value #WATTS_PER_SU} W</b>.
 * <ul>
 *   <li>Capacity offered to Create: su_cap = η · τ_rated · ω_IE / W_per_su (rated torque {@value #RATED_TORQUE_NM} N·m).</li>
 *   <li>Load returned to the high-speed side: τ = su_used · W_per_su / (η · ω_IE) ≤ τ_rated; η = {@value #EFFICIENCY}.</li>
 * </ul>
 *
 * <h2>Trip</h2>
 * The converter trips (passes no power, Create side stopped) when the Create side is overstressed, or when the
 * high-speed side is dragged below {@value #MIN_LOADED_IE_RPM} IE-RPM under load (the engine cannot carry it). It
 * re-engages automatically after {@value #TRIP_RETRY_TICKS} ticks. This makes an overstressed Create network a clean
 * disconnect instead of a load that slowly kills the engine.
 */
public final class ConverterMath {
    public static final int REDUCTION = 25;
    public static final double WATTS_PER_SU = 8.0;
    public static final double EFFICIENCY = 0.95;
    public static final double RATED_TORQUE_NM = 200.0;
    public static final double MIN_LOADED_IE_RPM = 600.0;
    public static final int TRIP_RETRY_TICKS = 100;

    private ConverterMath() {
    }

    /** Create speed (unsigned) for an IE speed, integer RPM in [0, maxCreateRpm]. */
    public static int createRpm(double ieRpm, int maxCreateRpm) {
        if (!(ieRpm > 0)) {
            return 0;
        }
        return (int) Math.min(maxCreateRpm, Math.floor(ieRpm / REDUCTION));
    }

    /** Total stress capacity offered to Create at this IE speed, su. */
    public static double capacitySu(double ieRpm) {
        return ieRpm > 0 ? EFFICIENCY * RATED_TORQUE_NM * EngineUnits.rpmToRadPerSec(ieRpm) / WATTS_PER_SU : 0;
    }

    /** Create's per-RPM capacity value for a source turning at {@code createRpm} (Create multiplies it by |RPM|). */
    public static double capacityPerCreateRpm(double ieRpm, int createRpm) {
        return createRpm > 0 ? capacitySu(ieRpm) / createRpm : 0;
    }

    /** Load torque on the IE side for the stress (su) Create draws from this converter, N·m. */
    public static double loadTorqueNm(double stressSu, double ieRpm) {
        if (!(ieRpm > 0) || !(stressSu > 0)) {
            return 0;
        }
        double torque = stressSu * WATTS_PER_SU / (EFFICIENCY * EngineUnits.rpmToRadPerSec(ieRpm));
        return Math.min(RATED_TORQUE_NM, torque);
    }

    /** This converter's share of its Create network's stress, split by capacity and limited to its own capacity. */
    public static double stressShareSu(double networkStressSu, double networkCapacitySu, double ownCapacitySu) {
        if (!(networkCapacitySu > 0) || !(ownCapacitySu > 0) || !(networkStressSu > 0)) {
            return 0;
        }
        return Math.min(ownCapacitySu, networkStressSu * ownCapacitySu / networkCapacitySu);
    }

    /** Why a converter is not passing power. */
    public enum Trip {
        NONE, CREATE_OVERSTRESSED, HIGH_SPEED_SIDE_OVERLOADED
    }

    /**
     * Trip decision for a connected (not tripped) converter.
     *
     * @param createOverstressed Create reports its network overstressed
     * @param ieRpm              high-speed side speed
     * @param loadTorqueNm       load currently passed to the high-speed side
     */
    public static Trip checkTrip(boolean createOverstressed, double ieRpm, double loadTorqueNm) {
        if (createOverstressed) {
            return Trip.CREATE_OVERSTRESSED;
        }
        if (loadTorqueNm > 0 && ieRpm < MIN_LOADED_IE_RPM) {
            return Trip.HIGH_SPEED_SIDE_OVERLOADED;
        }
        return Trip.NONE;
    }
}
