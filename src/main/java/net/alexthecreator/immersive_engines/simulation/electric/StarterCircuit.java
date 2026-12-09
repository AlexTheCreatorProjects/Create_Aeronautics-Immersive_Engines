package net.alexthecreator.immersive_engines.simulation.electric;

/**
 * Pure model of the engine's 12 V electric starter circuit as seen by an electrical network (Create: Power Grid wired
 * directly to an Engine Port in energy mode). Network-independent and unit-tested; the Power Grid glue lives in
 * {@code compat/powergrid}.
 *
 * <p>Electrically the circuit is a fixed resistance {@link #RESISTANCE_OHM} behind a relay (solenoid):
 * <ul>
 *   <li>Rated {@link #RATED_VOLTAGE} V / {@link #RATED_POWER_W} W — Power Grid's acid battery (11.5–12.7 V) is the
 *       intended supply. At Power Grid's default 10 FE per watt-tick, 100 W is exactly the starter buffer's
 *       1000 FE/tick input limit.</li>
 *   <li>The relay pulls in at {@link #PULL_IN_VOLTAGE} V and drops out below {@link #DROP_OUT_VOLTAGE} V (hysteresis,
 *       so a sagging battery does not chatter). Below that nothing flows: too little voltage does not charge at all.</li>
 *   <li>The relay also opens while the engine cannot take energy (buffer full, port not usable), so nothing is drawn.</li>
 *   <li>Drawn power P = V²/R. The buffer receives P·{@link #EFFICIENCY} up to what it accepts; <b>everything else is
 *       heat</b> (energy is conserved: P = delivered + heat). Over-voltage therefore heats the circuit quadratically —
 *       Power Grid's thermal model decides when it overheats (see {@link #CONTINUOUS_HEAT_W}).</li>
 * </ul>
 */
public final class StarterCircuit {
    public static final double RATED_VOLTAGE = 12.0;
    public static final double RATED_POWER_W = 100.0;
    public static final double RESISTANCE_OHM = RATED_VOLTAGE * RATED_VOLTAGE / RATED_POWER_W; // 1.44 Ω
    public static final double PULL_IN_VOLTAGE = 9.0;
    public static final double DROP_OUT_VOLTAGE = 7.5;
    /** Share of drawn power that reaches the starter buffer; the rest (and anything the buffer refuses) is heat. */
    public static final double EFFICIENCY = 0.9;
    /**
     * Heat the circuit can shed continuously before reaching its overheat temperature (Power Grid "max power").
     * Rated use makes ≈ 10 W; 12.7 V ≈ 12 W; 16 V ≈ 78 W (overheats slowly); 24 V ≈ 300 W (overheats in ~half a
     * minute); kilovolts overheat at once.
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

    /**
     * Splits one tick of drawn electrical power.
     *
     * @param drawnWatts      electrical power taken from the network this tick (V·I of the closed relay)
     * @param fePerWatt       FE per watt per tick (Power Grid config {@code forgeEnergyPerWatt}, default 10)
     * @param acceptableFe    FE the starter buffer can take this tick
     * @param carriedFe       fractional FE left over from earlier ticks (keeps conversion exact over time)
     * @return FE to insert (whole), the new fractional carry, and the heat in watts
     */
    public static Split split(double drawnWatts, double fePerWatt, int acceptableFe, double carriedFe) {
        double watts = Math.max(0, drawnWatts);
        if (!(watts > 0) || !(fePerWatt > 0)) {
            return new Split(0, carriedFe, watts);
        }
        double usefulFe = watts * EFFICIENCY * fePerWatt + carriedFe;
        int fe = (int) Math.min(Math.floor(usefulFe), Math.max(0, acceptableFe));
        double carry = fe < acceptableFe ? usefulFe - fe : 0; // refused energy is not carried, it becomes heat
        double deliveredWatts = Math.min(watts, (fe - carriedFe + carry) / fePerWatt);
        double heat = Math.max(0, watts - Math.max(0, deliveredWatts));
        return new Split(fe, carry, heat);
    }

    public record Split(int fe, double carryFe, double heatWatts) {
    }
}
