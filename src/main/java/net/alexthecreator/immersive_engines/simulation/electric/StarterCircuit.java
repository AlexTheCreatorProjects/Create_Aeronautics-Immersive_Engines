package net.alexthecreator.immersive_engines.simulation.electric;

/**
 * Pure model of the engine's 12 V starter charging circuit as seen by an electrical network (Create: Power Grid wired
 * directly to an Engine Port in energy mode). Network-independent and unit-tested; the Power Grid glue lives in
 * {@code compat/powergrid}.
 *
 * <p>Two branches between the terminals:
 * <ul>
 *   <li><b>Relay coil</b>, {@link #COIL_OHM}, always connected (2 W at 12 V). Its V²/R is heat; it is what overheats
 *       an idle port on far too high voltage (≈ 100 V and up), even with a full buffer.</li>
 *   <li><b>Charger</b>, {@link #CHARGER_OHM} behind the relay contacts (100 W at 12 V). The relay pulls in at
 *       {@link #PULL_IN_VOLTAGE} V, drops out below {@link #DROP_OUT_VOLTAGE} V (hysteresis) and opens while the engine
 *       cannot take energy (buffer full, port unusable). Of the drawn power, at most {@link #RATED_POWER_W} counts,
 *       {@link #EFFICIENCY} of that reaches the starter buffer, <b>everything else is heat</b> — over-voltage while
 *       charging heats quadratically (24 V ≈ 300 W of heat). Energy is conserved: drawn = delivered + heat.</li>
 * </ul>
 *
 * <p><b>Energy scale (Prerelease3.2 balancing):</b> {@link #JOULES_PER_FE} = 0.6 J, from the I4's electric starter
 * (100 FE per tick ≈ 1.2 kW of a real starter motor). So the buffer is a physical starter battery: 20 000 FE ≈ 12 kJ,
 * a typical start (≈ 2 000–3 000 FE) ≈ 1.5 kJ, and 12 V / 90 W of charging gives 7.5 FE/tick — one start in about
 * 15–20 s, a full buffer in about 2 minutes. (Power Grid's own FE conversion, 10 FE per watt-tick, would refill the
 * whole buffer in a second; it is not used here.)
 */
public final class StarterCircuit {
    public static final double RATED_VOLTAGE = 12.0;
    public static final double RATED_POWER_W = 100.0;
    public static final double CHARGER_OHM = RATED_VOLTAGE * RATED_VOLTAGE / RATED_POWER_W; // 1.44 Ω
    public static final double COIL_OHM = 72.0; // 2 W at 12 V
    public static final double PULL_IN_VOLTAGE = 9.0;
    public static final double DROP_OUT_VOLTAGE = 7.5;
    /** Share of the counted charging power that reaches the starter buffer. */
    public static final double EFFICIENCY = 0.9;
    public static final double JOULES_PER_FE = 0.6;
    public static final double SECONDS_PER_TICK = 0.05;
    /**
     * Heat the port sheds continuously before reaching its overheat temperature (Power Grid "max power"). Rated
     * charging makes 10 W (+ 2 W coil); 16 V charging ≈ 88 W (overheats in about 2 minutes); 24 V charging ≈ 310 W
     * (about 20 s); idle 100 V ≈ 140 W of coil heat; kilovolts at once.
     */
    public static final double CONTINUOUS_HEAT_W = 60.0;
    /** Joules per °C: how long short overloads are tolerated. */
    public static final double THERMAL_MASS_J_PER_C = 40.0;

    private StarterCircuit() {
    }

    /** Relay state for the next tick from the measured terminal voltage (magnitude; polarity does not matter). */
    public static boolean relayClosed(boolean currentlyClosed, double terminalVoltage, boolean canAcceptEnergy) {
        if (!canAcceptEnergy) {
            return false;
        }
        double v = Math.abs(terminalVoltage);
        return currentlyClosed ? v >= DROP_OUT_VOLTAGE : v >= PULL_IN_VOLTAGE;
    }

    /** FE per tick the charger delivers at a given terminal voltage with an empty buffer (for docs and tests). */
    public static double fePerTickAt(double volts) {
        double watts = volts * volts / CHARGER_OHM;
        return Math.min(watts, RATED_POWER_W) * EFFICIENCY * SECONDS_PER_TICK / JOULES_PER_FE;
    }

    /**
     * Splits one tick of charger power.
     *
     * @param drawnWatts   power the closed charger branch took from the network this tick
     * @param acceptableFe FE the starter buffer can take this tick
     * @param carriedFe    fractional FE left over from earlier ticks (keeps the conversion exact over time)
     * @return FE to insert (whole), the new fractional carry, and the heat in watts
     */
    public static Split split(double drawnWatts, int acceptableFe, double carriedFe) {
        double watts = Math.max(0, drawnWatts);
        if (!(watts > 0)) {
            return new Split(0, carriedFe, 0);
        }
        double usefulFe = Math.min(watts, RATED_POWER_W) * EFFICIENCY * SECONDS_PER_TICK / JOULES_PER_FE + carriedFe;
        int fe = (int) Math.min(Math.floor(usefulFe), Math.max(0, acceptableFe));
        double carry = fe < acceptableFe ? usefulFe - fe : 0; // refused energy is not carried, it becomes heat
        double deliveredWatts = (fe + carry - carriedFe) * JOULES_PER_FE / SECONDS_PER_TICK;
        double heat = Math.max(0, watts - Math.max(0, deliveredWatts));
        return new Split(fe, carry, heat);
    }

    public record Split(int fe, double carryFe, double heatWatts) {
    }
}
