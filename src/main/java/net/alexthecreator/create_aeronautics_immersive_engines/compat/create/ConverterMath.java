package net.alexthecreator.create_aeronautics_immersive_engines.compat.create;

import net.alexthecreator.create_aeronautics_immersive_engines.engine.EngineUnits;

/**
 * Conversion between the high-speed (IE-RPM) network and Create's kinetic network at the High-Speed Converter.
 * Pure Java (no Create classes), unit-tested.
 *
 * <h2>Speed</h2>
 * Create RPM = floor(IE-RPM / ratio), capped at Create's configured {@code maxRotationSpeed} (never above it; Create's
 * global limit is read, not changed). Integer steps, because every Create speed change re-propagates the kinetic
 * network. Ratios: {@link #RATIOS}, default {@link #DEFAULT_RATIO}:1 (an I4 at 6300 RPM → 196 Create RPM).
 *
 * <h2>Stress ↔ power</h2>
 * Create sums stress as su = (stress per RPM) × |RPM| for consumers and capacity likewise for sources. This addon maps
 * that to mechanical power with a fixed gameplay constant: <b>1 su = {@value #WATTS_PER_SU} W</b>.
 * <ul>
 *   <li>Capacity offered to Create: su_cap = η · τ_rated · ω_IE / W_per_su — what the converter could pass at the
 *       current IE speed with its rated torque {@value #RATED_TORQUE_NM} N·m. It does not promise the engine can deliver
 *       it: if Create draws more than the engine has, the load slows the engine, which lowers the capacity.</li>
 *   <li>Load returned to the IE network: τ_IE = su_used · W_per_su / (η · ω_IE), capped at the rated torque. Power is
 *       conserved apart from the converter efficiency η = {@value #EFFICIENCY}.</li>
 * </ul>
 * With the default ratio the per-RPM capacity is constant while uncapped: c = η · τ_rated · ratio · 2π/60 / W_per_su.
 */
public final class ConverterMath {
    public static final double WATTS_PER_SU = 8.0;
    public static final double EFFICIENCY = 0.95;
    public static final double RATED_TORQUE_NM = 200.0;
    public static final int[] RATIOS = {8, 16, 24, 32, 48, 64};
    public static final int DEFAULT_RATIO = 32;

    private ConverterMath() {
    }

    /** Create speed for an IE speed, integer RPM in [0, maxCreateRpm]. */
    public static int createRpm(double ieRpm, int ratio, int maxCreateRpm) {
        if (!(ieRpm > 0) || ratio <= 0) {
            return 0;
        }
        return (int) Math.min(maxCreateRpm, Math.floor(ieRpm / ratio));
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

    /**
     * This converter's share of the stress of its Create network: total stress split by capacity, limited to what this
     * converter offers. {@code ownCapacitySu} is this converter's capacity, {@code networkCapacitySu} the network total.
     */
    public static double stressShareSu(double networkStressSu, double networkCapacitySu, double ownCapacitySu) {
        if (!(networkCapacitySu > 0) || !(ownCapacitySu > 0) || !(networkStressSu > 0)) {
            return 0;
        }
        return Math.min(ownCapacitySu, networkStressSu * ownCapacitySu / networkCapacitySu);
    }

    /** Next ratio when cycling (wraps). */
    public static int nextRatio(int current) {
        for (int i = 0; i < RATIOS.length; i++) {
            if (RATIOS[i] == current) {
                return RATIOS[(i + 1) % RATIOS.length];
            }
        }
        return DEFAULT_RATIO;
    }

    public static boolean isValidRatio(int ratio) {
        for (int r : RATIOS) {
            if (r == ratio) {
                return true;
            }
        }
        return false;
    }
}
