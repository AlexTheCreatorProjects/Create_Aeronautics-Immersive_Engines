package net.alexthecreator.create_aeronautics_immersive_engines.engine;

/**
 * Shared engine runtime: lifecycle/state machine, crankshaft dynamics, starter, fuel use and temperature.
 * Pure Java (no Minecraft types) so it can be unit-tested; the controller block entity owns an instance, feeds it an
 * {@link EngineEnvironment} each server tick and persists/syncs its {@link Snapshot}.
 *
 * <p>Engine types differ through their {@link EngineDefinition} (limits/tuning) and by subclassing for genuinely
 * different behavior (e.g. ignition rules). Multiblock validation, storage, GUI and drivetrain are outside this class.
 *
 * <h2>Model (simplified — not a realistic engine simulation)</h2>
 * <ul>
 *   <li>Crank dynamics: J·dω/dt = τ_combustion + τ_starter + τ_external − τ_friction − τ_pumping − τ_load
 *       (τ_pumping = closed-throttle engine braking, see {@link EngineDefinition#pumpingTorque}), explicit Euler with
 *       {@link #SUBSTEPS} sub-steps per tick; ω never goes below 0.</li>
 *   <li>τ_combustion = throttle_eff · T_peak · curve(rpm) while combustion is allowed, the engine is fueled and
 *       ignition is possible. throttle_eff = max(player throttle, idle governor) × soft limiter factor
 *       (fades to 0 over the last limiterBandRpm below redline, so the engine settles instead of bouncing).</li>
 *   <li>Fuel: BSFC × combustion work / density, accumulated fractionally and drained as whole mB.</li>
 *   <li>Temperature: C·dT/dt = k_heat · P_combustion − k_cool · (T − T_ambient).</li>
 *   <li>The electric starter draws a fixed FE/tick and only produces torque in a tick where the full amount was
 *       available.</li>
 * </ul>
 */
public abstract class EngineController implements EngineOutput, MechanicalStarterInput {
    public static final int SUBSTEPS = 4;
    /** Below this speed the crank is considered at rest (avoids endless tiny decay). */
    private static final double REST_RPM = 1.0;
    /** Within this many K of ambient the engine counts as cooled down (no thermal work needed). */
    private static final double THERMAL_REST_K = 0.05;

    protected final EngineDefinition definition;

    private EngineState state = EngineState.STOPPED;
    private EngineNotice notice = EngineNotice.NONE;
    private double rpm;
    private double temperatureC = Double.NaN; // NaN = not yet initialised to ambient
    private double throttle;
    private int crankTicks;
    private double fuelDebtMl;
    private boolean fuelStarved;

    // Per-tick inputs/outputs (not persisted)
    private double loadTorqueNm;
    private double externalCrankingTorqueNm;
    private double lastCombustionTorqueNm;
    private double lastPumpingTorqueNm;
    private double lastFuelRateMlPerSec;

    protected EngineController(EngineDefinition definition) {
        this.definition = definition;
    }

    // ------------------------------------------------------------------ engine-type hooks

    /** Whether combustion can ignite at this speed/temperature (spark ignition: speed only; diesel would differ). */
    protected abstract boolean ignitionPossible(double rpm, double temperatureC);

    // ------------------------------------------------------------------ commands (server side)

    /** Request a start. Returns the reason if refused, otherwise {@link EngineNotice#NONE}. */
    public EngineNotice requestStart(EngineEnvironment env) {
        ensureTemperature(env);
        if (state == EngineState.CRANKING || state == EngineState.RUNNING) {
            return EngineNotice.NONE;
        }
        if (state == EngineState.FAULTED && temperatureC >= definition.restartBelowC()) {
            return setNotice(EngineNotice.TOO_HOT_TO_START);
        }
        boolean electric = env.extractStarterEnergy(definition.starterEnergyPerTick(), true) >= definition.starterEnergyPerTick();
        if (!electric && externalCrankingTorqueNm <= 0) {
            return setNotice(EngineNotice.NO_ENERGY);
        }
        state = EngineState.CRANKING;
        crankTicks = 0;
        fuelStarved = false;
        return setNotice(EngineNotice.NONE);
    }

    public void requestStop() {
        if (state == EngineState.CRANKING || state == EngineState.RUNNING) {
            state = EngineState.STOPPING;
            setNotice(EngineNotice.NONE);
        }
    }

    public void setThrottle(double throttle) {
        this.throttle = Math.min(1.0, Math.max(0.0, throttle));
    }

    /**
     * The multiblock became invalid: output must stop immediately. Motion and combustion state are cleared;
     * temperature is kept (the blocks are still hot) and the throttle setting is kept as configuration.
     */
    public void onStructureLost() {
        state = EngineState.STOPPED;
        rpm = 0;
        crankTicks = 0;
        fuelDebtMl = 0;
        fuelStarved = false;
        loadTorqueNm = 0;
        externalCrankingTorqueNm = 0;
        lastCombustionTorqueNm = 0;
        lastPumpingTorqueNm = 0;
        lastFuelRateMlPerSec = 0;
        setNotice(EngineNotice.STRUCTURE_LOST);
    }

    // ------------------------------------------------------------------ simulation

    /** True when ticking would change nothing (at rest, cooled down, no input pending). Lets the caller skip work. */
    public boolean isAtRest(double ambientC) {
        return !state.isActive() && rpm == 0 && externalCrankingTorqueNm == 0
                && (Double.isNaN(temperatureC) || Math.abs(temperatureC - ambientC) < THERMAL_REST_K);
    }

    /** Advance one server tick. Only call while the structure is formed and fully loaded. */
    public void tick(EngineEnvironment env) {
        ensureTemperature(env);
        double ambient = env.ambientTemperatureC();
        if (isAtRest(ambient)) {
            temperatureC = ambient;
            return;
        }

        // Resources for this tick are reserved up front (whole units).
        boolean starterPowered = false;
        if (state == EngineState.CRANKING && definition.starterEnergyPerTick() > 0) {
            int fe = definition.starterEnergyPerTick();
            if (env.extractStarterEnergy(fe, true) >= fe) {
                starterPowered = env.extractStarterEnergy(fe, false) >= fe;
            }
        }
        boolean fueled = !fuelStarved && (fuelDebtMl < 0 || env.drainFuel(1, true) >= 1);

        double dt = EngineUnits.SECONDS_PER_TICK / SUBSTEPS;
        double omega = EngineUnits.rpmToRadPerSec(rpm);
        double combustionWorkJ = 0;
        double combustionTorqueSum = 0;
        double pumpingTorqueSum = 0;
        for (int i = 0; i < SUBSTEPS; i++) {
            double currentRpm = EngineUnits.radPerSecToRpm(omega);
            double combustion = combustionTorque(currentRpm, fueled);
            double starter = 0;
            if (state == EngineState.CRANKING) {
                starter = (starterPowered ? definition.starterTorque(currentRpm) : 0) + externalCrankingTorqueNm;
            }
            double pumping = pumpingTorque(currentRpm);
            double resisting = definition.frictionTorque(currentRpm) + pumping + (omega > 0 ? loadTorqueNm : 0);
            double drive = combustion + starter;
            if (omega <= 0 && drive <= resisting) {
                omega = 0; // static: cannot break away
            } else {
                omega = Math.max(0, omega + (drive - resisting) / definition.inertiaKgM2() * dt);
            }
            combustionWorkJ += combustion * omega * dt;
            combustionTorqueSum += combustion;
            pumpingTorqueSum += pumping;
        }
        rpm = EngineUnits.radPerSecToRpm(omega);
        if (rpm < REST_RPM && !state.isCombustionAllowed()) {
            rpm = 0;
        }
        lastCombustionTorqueNm = combustionTorqueSum / SUBSTEPS;
        lastPumpingTorqueNm = pumpingTorqueSum / SUBSTEPS;

        consumeFuel(env, combustionWorkJ);
        updateTemperature(ambient, combustionWorkJ / EngineUnits.SECONDS_PER_TICK);
        updateState(starterPowered, fueled);

        externalCrankingTorqueNm = 0; // must be re-applied every tick
    }

    private double combustionTorque(double currentRpm, boolean fueled) {
        if (!state.isCombustionAllowed() || !fueled || currentRpm < definition.minFiringRpm()
                || currentRpm >= definition.redlineRpm() || !ignitionPossible(currentRpm, temperatureC)) {
            return 0;
        }
        double throttleEff = Math.max(throttle, definition.governorThrottle(currentRpm)) * definition.limiterFactor(currentRpm);
        return throttleEff * definition.peakTorqueNm() * definition.torqueCurve(currentRpm);
    }

    /**
     * Closed-throttle pumping loss. While running the throttle plate is open as far as the player throttle or the
     * idle governor asks; once the engine is shut off (stopping, stalled, faulted) it counts as closed, which gives
     * the heavy crank its engine braking. Not applied while cranking (the starter tuning already covers it).
     */
    private double pumpingTorque(double currentRpm) {
        if (state == EngineState.CRANKING) {
            return 0;
        }
        double opening = state == EngineState.RUNNING ? Math.max(throttle, definition.governorThrottle(currentRpm)) : 0;
        return definition.pumpingTorque(currentRpm, opening);
    }

    private void consumeFuel(EngineEnvironment env, double combustionWorkJ) {
        double ml = definition.fuelMlForWork(combustionWorkJ);
        lastFuelRateMlPerSec = ml / EngineUnits.SECONDS_PER_TICK;
        fuelDebtMl += ml;
        int whole = (int) Math.floor(fuelDebtMl);
        if (whole > 0) {
            int drained = env.drainFuel(whole, false);
            fuelDebtMl -= drained;
            if (drained < whole) {
                fuelStarved = true; // tank ran dry: combustion stops from the next tick
                fuelDebtMl = 0;
            }
        }
    }

    private void updateTemperature(double ambient, double combustionPowerW) {
        double heatIn = definition.heatToCoolantFraction() * combustionPowerW;
        double heatOut = definition.coolingWattsPerKelvin() * (temperatureC - ambient);
        temperatureC += (heatIn - heatOut) / definition.heatCapacityJoulesPerKelvin() * EngineUnits.SECONDS_PER_TICK;
    }

    private void updateState(boolean starterPowered, boolean fueled) {
        switch (state) {
            case CRANKING -> {
                crankTicks++;
                if (rpm >= definition.runningRpm() && crankTicks >= definition.minCrankTicks()) {
                    state = EngineState.RUNNING;
                    setNotice(EngineNotice.NONE);
                } else if (crankTicks >= definition.maxCrankTicks()) {
                    state = EngineState.STALLED;
                    setNotice(!fueled ? EngineNotice.NO_FUEL : !starterPowered ? EngineNotice.NO_ENERGY : EngineNotice.START_FAILED);
                }
            }
            case RUNNING -> {
                if (temperatureC >= definition.overheatC()) {
                    state = EngineState.FAULTED;
                    setNotice(EngineNotice.OVERHEATED);
                } else if (rpm < definition.stallRpm()) {
                    state = EngineState.STALLED;
                    setNotice(fuelStarved || !fueled ? EngineNotice.OUT_OF_FUEL : EngineNotice.STALLED);
                }
            }
            case STOPPING -> {
                if (rpm == 0) {
                    state = EngineState.STOPPED;
                }
            }
            default -> {
            }
        }
    }

    private void ensureTemperature(EngineEnvironment env) {
        if (Double.isNaN(temperatureC)) {
            temperatureC = env.ambientTemperatureC();
        }
    }

    private EngineNotice setNotice(EngineNotice notice) {
        this.notice = notice;
        return notice;
    }

    /** Set by the structure owner when a part is temporarily unavailable (unloaded chunk); does not change state. */
    public void markUnavailable() {
        setNotice(EngineNotice.STRUCTURE_UNAVAILABLE);
    }

    public void clearNotice(EngineNotice ifEquals) {
        if (notice == ifEquals) {
            notice = EngineNotice.NONE;
        }
    }

    // ------------------------------------------------------------------ EngineOutput / MechanicalStarterInput

    @Override
    public double outputRpm() {
        return rpm;
    }

    @Override
    public double availableTorqueNm() {
        return Math.max(0, lastCombustionTorqueNm - definition.frictionTorque(rpm) - lastPumpingTorqueNm);
    }

    @Override
    public double availablePowerW() {
        return EngineUnits.powerWatts(availableTorqueNm(), rpm);
    }

    @Override
    public void setLoadTorqueNm(double loadTorqueNm) {
        this.loadTorqueNm = Math.max(0, loadTorqueNm);
    }

    @Override
    public void applyCrankingTorqueNm(double torqueNm) {
        this.externalCrankingTorqueNm = Math.max(0, torqueNm);
    }

    // ------------------------------------------------------------------ observation

    public EngineDefinition definition() {
        return definition;
    }

    public EngineState state() {
        return state;
    }

    public EngineNotice notice() {
        return notice;
    }

    public double rpm() {
        return rpm;
    }

    public double temperatureC() {
        return Double.isNaN(temperatureC) ? 0 : temperatureC;
    }

    public double throttle() {
        return throttle;
    }

    public double loadTorqueNm() {
        return loadTorqueNm;
    }

    public double combustionTorqueNm() {
        return lastCombustionTorqueNm;
    }

    /** Gross combustion power (before friction and load), W. */
    public double combustionPowerW() {
        return EngineUnits.powerWatts(lastCombustionTorqueNm, rpm);
    }

    /** Power delivered to the drivetrain load (load torque × ω), W. 0 until a drivetrain applies a load. */
    public double shaftPowerW() {
        return EngineUnits.powerWatts(loadTorqueNm, rpm);
    }

    public double fuelRateMlPerSec() {
        return lastFuelRateMlPerSec;
    }

    // ------------------------------------------------------------------ persistence

    /** Persistent runtime state. Per-tick inputs (load, external cranking torque) are intentionally not saved. */
    public record Snapshot(EngineState state, EngineNotice notice, double rpm, double temperatureC, double throttle,
                           int crankTicks, double fuelDebtMl, boolean fuelStarved) {
    }

    public Snapshot snapshot() {
        return new Snapshot(state, notice, rpm, temperatureC, throttle, crankTicks, fuelDebtMl, fuelStarved);
    }

    public void restore(Snapshot s) {
        state = s.state();
        notice = s.notice();
        rpm = Math.max(0, s.rpm());
        temperatureC = s.temperatureC();
        throttle = Math.min(1, Math.max(0, s.throttle()));
        crankTicks = Math.max(0, s.crankTicks());
        fuelDebtMl = s.fuelDebtMl();
        fuelStarved = s.fuelStarved();
    }
}
