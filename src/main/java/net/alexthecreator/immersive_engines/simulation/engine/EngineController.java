package net.alexthecreator.immersive_engines.simulation.engine;

import net.alexthecreator.immersive_engines.api.engine.EngineDefinition;
import net.alexthecreator.immersive_engines.api.engine.EngineNotice;
import net.alexthecreator.immersive_engines.api.engine.EngineState;
import net.alexthecreator.immersive_engines.api.engine.EngineUnits;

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
 *   <li>Temperature: C·dT/dt = k_heat · P_combustion + P_wear_friction − k_cool · f_flow(rpm) · (T − T_ambient), where
 *       f_flow = {@value #STOPPED_COOLING_FRACTION} at rest rising to 1 at idle speed (the crank-driven pump and fan move
 *       coolant and air only while turning) and P_wear_friction is the extra friction work of a worn engine.</li>
 *   <li>Wear and oil: {@link EngineMaintenance} (condition and oil life; torque/friction effects; seizure).</li>
 *   <li>The electric starter draws a fixed FE/tick and only produces torque in a tick where the full amount was
 *       available.</li>
 * </ul>
 */
public abstract class EngineController {
    public static final int SUBSTEPS = 4;
    /** Below this speed the crank is considered at rest (avoids endless tiny decay). */
    private static final double REST_RPM = 1.0;
    /** Within this many K of ambient the engine counts as cooled down (no thermal work needed). */
    private static final double THERMAL_REST_K = 0.05;
    /** An engine that is off counts as driven by the drivetrain when it receives more than this torque, N·m. */
    private static final double DRIVEN_TORQUE_NM = 1.0;
    /** Cooling flow factor with the crank at rest (natural convection only). */
    public static final double STOPPED_COOLING_FRACTION = 0.6;

    protected final EngineDefinition definition;
    private final EngineMaintenance maintenance = new EngineMaintenance();
    /** Intake air per fuel and exhaust per fuel (mB per mL), and this engine's gain from a full air supply. */
    public static final double AIR_PER_FUEL = 20;
    public static final double EXHAUST_PER_FUEL = 20;
    private double airBoost;
    private double airFraction;
    /** Installed upgrades; set by the block entity, not part of the snapshot. */
    private EngineUpgrades upgrades = EngineUpgrades.NONE;
    /** Fractional FE of the built-in alternator not yet delivered. */
    private double alternatorCarryFe;
    /** Fractional coolant (mB) the external cooling loop still owes; and the heat it took last tick (W). */
    private double coolantCarryMb;
    private double lastExternalCoolingW;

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
    private double lastCombustionTorqueNm;
    private double lastPumpingTorqueNm;
    private double lastShaftTorqueNm;

    // Current step (between beginStep and endStep; not persisted)
    private EngineEnvironment stepEnv;
    private boolean stepStarterPowered;
    private boolean stepFueled;
    private double stepCombustionWorkJ;
    private double stepCombustionSum;
    private double stepPumpingSum;
    private double stepShaftSum;
    private int stepSubsteps;
    private double subCombustionNm;
    private double subPumpingNm;
    private double subWearFrictionNm;
    private double subAlternatorNm;
    private double stepAlternatorJ;
    private double stepWearFrictionJ;
    private double lastFuelRateMlPerSec;

    protected EngineController(EngineDefinition definition) {
        this.definition = definition;
    }

    // ------------------------------------------------------------------ engine-type hooks

    /** Whether combustion can ignite at this speed/temperature (spark ignition: speed only; diesel would differ). */
    protected abstract boolean ignitionPossible(double rpm, double temperatureC);

    /** An electric motor: starts at once, torque from standstill, energy as fuel. */
    protected boolean isElectric() {
        return false;
    }

    // ------------------------------------------------------------------ commands (server side)

    /** Request a start. Returns the reason if refused, otherwise {@link EngineNotice#NONE}. */
    public EngineNotice requestStart(EngineEnvironment env) {
        ensureTemperature(env);
        if (state == EngineState.CRANKING || state == EngineState.RUNNING) {
            return EngineNotice.NONE;
        }
        if (!maintenance.canStart()) {
            return setNotice(EngineNotice.SEIZED);
        }
        if (state == EngineState.FAULTED && temperatureC >= definition.restartBelowC()) {
            return setNotice(EngineNotice.TOO_HOT_TO_START);
        }
        if (isElectric()) {
            // Electric motor: on at once; it makes torque from standstill while it has energy.
            state = EngineState.RUNNING;
            crankTicks = 0;
            fuelStarved = false;
            return setNotice(EngineNotice.NONE);
        }
        if (!definition.hasStarter()) {
            // No starter (e.g. the Gigantic Marine Diesel): it only starts while the drivetrain turns it. It is then "cranked"
            // by the drivetrain (CRANKING: no starter torque or energy, decompressed, i.e. no pumping loss) and fires once it
            // turns past its minimum firing speed and the ignition delay of a cold diesel has passed (any
            // speed is enough to request it; before, the full pumping loss kept one I4 from reaching the firing speed).
            if (rpm < REST_RPM) {
                return setNotice(EngineNotice.NO_STARTER);
            }
            state = EngineState.CRANKING;
            crankTicks = 0;
            fuelStarved = false;
            return setNotice(EngineNotice.NONE);
        }
        if (rpm >= definition.starterNoLoadRpm()) {
            // Bump start: the crank already turns faster than the starter could spin it (driven by the drivetrain or still
            // coasting), so ignition alone starts it: straight to RUNNING, no starter energy, no starter sound (cranking the
            // starter at that speed made a very high-pitched whine). Combustion takes it up from here.
            state = EngineState.RUNNING;
            crankTicks = 0;
            fuelStarved = false;
            return setNotice(EngineNotice.NONE);
        }
        // The electric starter needs enough energy for at least the minimum crank, so a nearly empty buffer refuses at
        // once ("not enough energy") instead of cranking for a moment and then failing.
        int startEnergy = definition.starterEnergyPerTick() * Math.max(1, definition.minCrankTicks());
        boolean electric = env.extractStarterEnergy(startEnergy, true) >= startEnergy;
        // An engine that is already turning (e.g. driven through the drivetrain by another engine) can be started
        // by just enabling ignition, without the electric starter.
        if (!electric && rpm < definition.minFiringRpm()) {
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

    /** Installed upgrades (see {@link EngineUpgrades}); the block entity sets this whenever its upgrade slots change. */
    public void setUpgrades(EngineUpgrades upgrades) {
        this.upgrades = upgrades == null ? EngineUpgrades.NONE : upgrades;
    }

    public EngineUpgrades upgrades() {
        return upgrades;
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
        lastCombustionTorqueNm = 0;
        lastPumpingTorqueNm = 0;
        lastShaftTorqueNm = 0;
        lastFuelRateMlPerSec = 0;
        setNotice(EngineNotice.STRUCTURE_LOST);
    }

    // ------------------------------------------------------------------ service (Maintenance Hatch)

    /** Outcome of a service action; anything but DONE leaves the engine unchanged. */
    public enum ServiceResult { DONE, ENGINE_RUNNING, TOO_HOT, NOT_NEEDED }

    /** Fresh oil. Only with the engine shut off (not cranking, running or stopping). */
    public ServiceResult changeOil() {
        if (state.isActive()) {
            return ServiceResult.ENGINE_RUNNING;
        }
        if (maintenance.oilLife() >= 0.999) {
            return ServiceResult.NOT_NEEDED;
        }
        maintenance.changeOil();
        return ServiceResult.DONE;
    }

    /**
     * Repairs worn parts by {@code amount} of condition. Only with the engine shut off and cooled to
     * {@link EngineMaintenance#SERVICE_MAX_C}. Clears the seized notice once the engine can be started again.
     */
    public ServiceResult repair(double amount) {
        return repair(mostWornPart(), amount); // a kit used on the hatch directly repairs the most worn part
    }

    /** The part in the worst condition. */
    public EnginePart mostWornPart() {
        EnginePart worst = EnginePart.ENGINE_BLOCK;
        for (EnginePart part : EnginePart.values()) {
            if (hasPart(part) && maintenance.part(part) < maintenance.part(worst)) {
                worst = part;
            }
        }
        return worst;
    }

    /** Whether this engine has the part: no fuel system on an electric motor, no starter without one. */
    public boolean hasPart(EnginePart part) {
        return switch (part) {
            case ENGINE_BLOCK, COOLING -> true;
            case FUEL_SYSTEM -> !isElectric();
            case STARTER -> definition.hasStarter();
        };
    }

    /** Whether exhaust deposits build up (combustion engines). */
    public boolean hasDeposits() {
        return !isElectric();
    }

    /** Repairs one part by {@code amount}, same rules as {@link #repair(double)}. */
    public ServiceResult repair(EnginePart part, double amount) {
        if (state.isActive()) {
            return ServiceResult.ENGINE_RUNNING;
        }
        if (temperatureC() > EngineMaintenance.SERVICE_MAX_C) {
            return ServiceResult.TOO_HOT;
        }
        if (!hasPart(part) || maintenance.part(part) >= 0.999) {
            return ServiceResult.NOT_NEEDED;
        }
        maintenance.repair(part, amount);
        if (notice == EngineNotice.SEIZED && maintenance.canStart()) {
            setNotice(EngineNotice.NONE);
        }
        return ServiceResult.DONE;
    }

    /** Torque gain with a full intake air supply (from the engine type). */
    public void setAirBoost(double airBoost) {
        this.airBoost = Math.max(0, airBoost);
    }

    /** Share of the air this engine wanted that came from an Air In port last tick, 0..1. */
    public double airFraction() {
        return airFraction;
    }

    public EngineMaintenance maintenance() {
        return maintenance;
    }

    // ------------------------------------------------------------------ simulation

    /** True when ticking would change nothing (at rest, cooled down, no input pending). Lets the caller skip work. */
    public boolean isAtRest(double ambientC) {
        return !state.isActive() && rpm == 0
                && (Double.isNaN(temperatureC) || Math.abs(temperatureC - ambientC) < THERMAL_REST_K);
    }

    /**
     * Advance one server tick on its own (no drivetrain coupling): the engine integrates its own crank with the
     * external brake load set by {@link #setLoadTorqueNm}. Used by unit tests; in the game every engine is stepped
     * through the drivetrain solver (network package), which calls the step methods below with the same physics.
     */
    public void tick(EngineEnvironment env) {
        ensureTemperature(env);
        if (isAtRest(env.ambientTemperatureC())) {
            temperatureC = env.ambientTemperatureC();
            return;
        }
        beginStep(env);
        double dt = EngineUnits.SECONDS_PER_TICK / SUBSTEPS;
        double omega = EngineUnits.rpmToRadPerSec(rpm);
        for (int i = 0; i < SUBSTEPS; i++) {
            double currentRpm = EngineUnits.radPerSecToRpm(omega);
            double drive = stepDriveTorque(currentRpm);
            double resisting = stepResistTorque(currentRpm) + (omega > 0 ? loadTorqueNm : 0);
            if (omega <= 0 && drive <= resisting) {
                omega = 0; // static: cannot break away
            } else {
                omega = Math.max(0, omega + (drive - resisting) / definition.inertiaKgM2() * dt);
            }
            double rpmAfter = EngineUnits.radPerSecToRpm(omega);
            stepAfterSubstep(rpmAfter, dt, rpmAfter > 0 ? loadTorqueNm : 0);
        }
        endStep(EngineUnits.radPerSecToRpm(omega));
    }

    // ------------------------------------------------------------------ step API (one tick, split for coupling)

    /**
     * Start of a tick: reserves this tick's starter energy and checks fuel (whole units, up front).
     * Must be followed by {@link #SUBSTEPS} × ({@link #stepDriveTorque}, {@link #stepResistTorque},
     * {@link #stepAfterSubstep}) and one {@link #endStep}.
     */
    public void beginStep(EngineEnvironment env) {
        ensureTemperature(env);
        stepEnv = env;
        stepStarterPowered = false;
        if (state == EngineState.CRANKING && definition.starterEnergyPerTick() > 0) {
            int fe = definition.starterEnergyPerTick();
            if (env.extractStarterEnergy(fe, true) >= fe) {
                stepStarterPowered = env.extractStarterEnergy(fe, false) >= fe;
            }
        }
        if (isElectric()) {
            fuelStarved = false; // an empty energy buffer only pauses an electric motor
        }
        stepFueled = !fuelStarved && (fuelDebtMl < 0 || env.drainFuel(1, true) >= 1);
        if (isElectric() && state == EngineState.RUNNING) {
            if (!stepFueled) {
                setNotice(EngineNotice.NO_ENERGY);
            } else if (notice == EngineNotice.NO_ENERGY) {
                setNotice(EngineNotice.NONE);
            }
        }
        stepCombustionWorkJ = 0;
        stepCombustionSum = 0;
        stepPumpingSum = 0;
        stepShaftSum = 0;
        stepWearFrictionJ = 0;
        stepAlternatorJ = 0;
        stepSubsteps = 0;
    }

    /** Driving torque at this speed: combustion + electric starter, N·m. */
    public double stepDriveTorque(double currentRpm) {
        subCombustionNm = combustionTorque(currentRpm, stepFueled);
        double starter = state == EngineState.CRANKING && stepStarterPowered
                ? definition.starterTorque(currentRpm) * maintenance.starterFactor() : 0;
        return subCombustionNm + starter;
    }

    /** Internal resisting torque at this speed: friction + pumping (not the drivetrain load), N·m. */
    public double stepResistTorque(double currentRpm) {
        subPumpingNm = pumpingTorque(currentRpm);
        double baseFriction = definition.frictionTorque(currentRpm);
        subWearFrictionNm = baseFriction * (maintenance.frictionFactor() - 1.0);
        subAlternatorNm = state == EngineState.RUNNING ? upgrades.alternatorTorqueNm(currentRpm, definition.idleRpm()) : 0;
        return baseFriction + subWearFrictionNm + subPumpingNm + subAlternatorNm;
    }

    /** End of a sub-step: accounts combustion work at the new speed and the torque delivered to the shaft. */
    public void stepAfterSubstep(double rpmAfter, double dtSeconds, double shaftTorqueNm) {
        stepCombustionWorkJ += subCombustionNm * EngineUnits.rpmToRadPerSec(rpmAfter) * dtSeconds;
        stepWearFrictionJ += subWearFrictionNm * EngineUnits.rpmToRadPerSec(rpmAfter) * dtSeconds;
        stepAlternatorJ += subAlternatorNm * EngineUnits.rpmToRadPerSec(rpmAfter) * dtSeconds;
        stepCombustionSum += subCombustionNm;
        stepPumpingSum += subPumpingNm;
        stepShaftSum += shaftTorqueNm;
        stepSubsteps++;
    }

    /** End of the tick: final speed; fuel, temperature and state transitions. */
    public void endStep(double finalRpm) {
        EngineEnvironment env = stepEnv;
        if (env == null) {
            throw new IllegalStateException("endStep without beginStep");
        }
        stepEnv = null;
        double previousRpm = rpm;
        rpm = Math.max(0, finalRpm);
        // Coasting to a stop ends at 0. Only while slowing down: a heavy engine driven from rest (the marine diesel's
        // flywheel) gains less than REST_RPM per tick at first and would otherwise never break away.
        if (rpm < REST_RPM && rpm <= previousRpm && !state.isCombustionAllowed()) {
            rpm = 0;
        }
        int n = Math.max(1, stepSubsteps);
        lastCombustionTorqueNm = stepCombustionSum / n;
        lastPumpingTorqueNm = stepPumpingSum / n;
        lastShaftTorqueNm = stepShaftSum / n;

        consumeFuel(env, stepCombustionWorkJ);
        updateTemperature(env.ambientTemperatureC(), ExternalCooling.airflowFactor(env.airSpeedMs()),
                (stepCombustionWorkJ / EngineUnits.SECONDS_PER_TICK), stepWearFrictionJ / EngineUnits.SECONDS_PER_TICK);
        maintenance.update(EngineUnits.SECONDS_PER_TICK, rpm, lastCombustionTorqueNm / definition.peakTorqueNm(), temperatureC, definition,
                upgrades.wearFactor());
        maintenance.updateParts(EngineUnits.SECONDS_PER_TICK, rpm, lastCombustionTorqueNm / definition.peakTorqueNm(), temperatureC,
                definition, upgrades.wearFactor(), !isElectric(), lastCombustionTorqueNm > 0,
                state == EngineState.CRANKING && stepStarterPowered && definition.hasStarter());
        chargeFromAlternator(env);
        coolExternally(env);
        updateState(stepStarterPowered, stepFueled, env.fuelMismatch());
    }

    private double combustionTorque(double currentRpm, boolean fueled) {
        if (!state.isCombustionAllowed() || !fueled || currentRpm < definition.minFiringRpm()
                || currentRpm >= definition.redlineRpm() || !ignitionPossible(currentRpm, temperatureC)) {
            return 0;
        }
        double throttleEff = definition.cylinderFill(fuelOpening(currentRpm), currentRpm) * definition.limiterFactor(currentRpm);
        return throttleEff * definition.peakTorqueNm() * definition.torqueCurve(currentRpm) * maintenance.torqueFactor() * maintenance.fuelTorqueFactor() * (1 + airBoost * airFraction)
                * upgrades.torqueFactor(currentRpm, definition.redlineRpm());
    }

    /**
     * Closed-throttle pumping loss. While running the throttle plate is open as far as the player throttle or the
     * idle governor asks; once the engine is shut off (stopping, stalled, faulted) it counts as closed, which gives
     * the heavy crank its engine braking. Not applied while cranking (the starter tuning already covers it).
     */
    private double pumpingTorque(double currentRpm) {
        if (state == EngineState.CRANKING || (!definition.hasStarter() && !state.isActive())) {
            return 0; // starterless engines (marine diesel) turn decompressed while not running
        }
        double fill = state == EngineState.RUNNING ? definition.cylinderFill(fuelOpening(currentRpm), currentRpm) : 0;
        return definition.pumpingTorque(currentRpm, fill);
    }

    /**
     * Throttle-plate opening in [0, 1]: the player throttle with the idle governor filling the rest of the travel,
     * open = throttle + governor × (1 − throttle), so every throttle step adds air immediately (a plain
     * max(throttle, governor) ignored the throttle below the governor's idle opening). Torque then follows the
     * air-flow-limited cylinder fill ({@link EngineDefinition#cylinderFill}). Engine types without a throttle plate
     * override it with their fuel governor (the opening is then the injected fuel quantity).
     */
    protected double fuelOpening(double currentRpm) {
        double governor = definition.governorThrottle(currentRpm);
        return throttle + governor * (1.0 - throttle);
    }

    private void consumeFuel(EngineEnvironment env, double combustionWorkJ) {
        double ml = definition.fuelMlForWork(combustionWorkJ) * upgrades.fuelFactor(lastCombustionTorqueNm / definition.peakTorqueNm())
                * maintenance.fuelUseFactor();
        lastFuelRateMlPerSec = ml / EngineUnits.SECONDS_PER_TICK;
        if (!isElectric()) {
            // optional intake air (more torque next tick) and exhaust
            airFraction = env.supplyIntakeAir(ml * AIR_PER_FUEL);
            env.emitExhaust(ml * EXHAUST_PER_FUEL);
        }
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

    /**
     * External cooling loop ({@link ExternalCooling}): takes Coolant in and gives Hot Coolant back through the
     * environment (the engine's coolant ports); the heat it carries off is what the moved coolant can hold.
     */
    private void coolExternally(EngineEnvironment env) {
        if (!Double.isFinite(temperatureC)) {
            lastExternalCoolingW = 0;
            return;
        }
        double demandJ = ExternalCooling.engineDemandW(temperatureC, env.ambientTemperatureC(), ExternalCooling.sizeScale(definition))
                * EngineUnits.SECONDS_PER_TICK;
        coolantCarryMb += ExternalCooling.coolantMbFor(demandJ);
        int whole = (int) Math.floor(coolantCarryMb);
        int moved = whole > 0 ? env.circulateCoolant(whole) : 0;
        coolantCarryMb = moved < whole ? 0 : coolantCarryMb - whole; // starved: do not build up a debt
        double removedJ = moved * ExternalCooling.JOULES_PER_MB;
        temperatureC -= removedJ / definition.heatCapacityJoulesPerKelvin();
        // Whole mB per tick: smooth over ~1 s so the readout does not jump between e.g. 1 and 2 mB worth.
        double instantW = removedJ / EngineUnits.SECONDS_PER_TICK;
        // Starved (no Coolant or no room for Hot Coolant): show 0 at once.
        lastExternalCoolingW = whole > 0 && moved == 0 ? 0 : lastExternalCoolingW + 0.1 * (instantW - lastExternalCoolingW);
    }

    /** Heat the external cooling loop takes, W, averaged over about a second (0 without coolant / ports). */
    public double externalCoolingW() {
        return lastExternalCoolingW;
    }

    /** Built-in alternator upgrade: the shaft work it took this tick, × efficiency, into the starter buffer. */
    private void chargeFromAlternator(EngineEnvironment env) {
        if (stepAlternatorJ <= 0) {
            return;
        }
        alternatorCarryFe += stepAlternatorJ * EngineUpgrades.ALTERNATOR_EFFICIENCY / EngineUpgrades.JOULES_PER_FE;
        int whole = (int) Math.floor(alternatorCarryFe);
        if (whole > 0) {
            env.receiveStarterEnergy(whole); // a full buffer simply refuses: the load stays (constant alternator load)
            alternatorCarryFe -= whole;
        }
    }

    /** @param airflow air-side cooling factor from the ship's speed ({@link ExternalCooling#airflowFactor}), 1 at rest */
    private void updateTemperature(double ambient, double airflow, double combustionPowerW, double wearFrictionPowerW) {
        double heatIn = definition.heatToCoolantFraction() * combustionPowerW * upgrades.heatFactor() + wearFrictionPowerW;
        double heatOut = definition.coolingWattsPerKelvin() * upgrades.coolingFactor() * maintenance.coolingFactor() * coolingFlowFactor(rpm) * airflow
                * (temperatureC - ambient);
        temperatureC += (heatIn - heatOut) / definition.heatCapacityJoulesPerKelvin() * EngineUnits.SECONDS_PER_TICK;
    }

    /** Coolant/air flow factor: {@link #STOPPED_COOLING_FRACTION} at rest, 1 from idle speed up. */
    public double coolingFlowFactor(double currentRpm) {
        double turning = Math.min(1.0, Math.max(0.0, currentRpm / definition.idleRpm()));
        return STOPPED_COOLING_FRACTION + (1.0 - STOPPED_COOLING_FRACTION) * turning;
    }

    private void updateState(boolean starterPowered, boolean fueled, boolean wrongFuel) {
        if (maintenance.isSeized() && state.isActive()) {
            state = EngineState.FAULTED; // worn out: seized (friction now brakes the drivetrain)
            setNotice(EngineNotice.SEIZED);
            return;
        }
        switch (state) {
            case CRANKING -> {
                crankTicks++;
                if (rpm >= definition.runningRpm() && crankTicks >= definition.minCrankTicks()) {
                    state = EngineState.RUNNING;
                    setNotice(EngineNotice.NONE);
                } else if (!definition.hasStarter() && rpm < REST_RPM) {
                    // Driven start (no starter): the drivetrain stopped turning it.
                    state = EngineState.STALLED;
                    setNotice(EngineNotice.NO_STARTER);
                } else if (!starterPowered && definition.starterEnergyPerTick() > 0 && rpm < definition.minFiringRpm()) {
                    // Starter energy ran out below firing speed: nothing can turn it over any more, so stop now
                    // instead of "cranking" (sound, GUI) without a starter until the crank timeout.
                    state = EngineState.STALLED;
                    setNotice(!fueled && wrongFuel ? EngineNotice.WRONG_FUEL : EngineNotice.NO_ENERGY);
                } else if (crankTicks >= definition.maxCrankTicks()) {
                    state = EngineState.STALLED;
                    setNotice(!fueled ? (wrongFuel ? EngineNotice.WRONG_FUEL : EngineNotice.NO_FUEL) : !starterPowered ? EngineNotice.NO_ENERGY : EngineNotice.START_FAILED);
                }
            }
            case RUNNING -> {
                if (temperatureC >= definition.overheatC()) {
                    state = EngineState.FAULTED;
                    setNotice(EngineNotice.OVERHEATED);
                    maintenance.onOverheat();
                } else if (rpm < definition.stallRpm()) {
                    state = EngineState.STALLED;
                    setNotice(fuelStarved || !fueled ? (wrongFuel ? EngineNotice.WRONG_FUEL : EngineNotice.OUT_OF_FUEL) : EngineNotice.STALLED);
                }
            }
            case STOPPING -> {
                if (rpm == 0) {
                    state = EngineState.STOPPED;
                } else if (lastShaftTorqueNm < -DRIVEN_TORQUE_NM) {
                    // Fuel is cut and the drivetrain (another engine) keeps it turning: it is simply off, not "stopping".
                    state = EngineState.STOPPED;
                    setNotice(EngineNotice.DRIVEN_WHILE_OFF);
                }
            }
            case STOPPED, STALLED, FAULTED -> {
                if (rpm == 0 && notice == EngineNotice.DRIVEN_WHILE_OFF) {
                    setNotice(EngineNotice.NONE);
                } else if (rpm > 0 && lastShaftTorqueNm < -DRIVEN_TORQUE_NM && notice == EngineNotice.NONE) {
                    setNotice(EngineNotice.DRIVEN_WHILE_OFF);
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

    /** Set by the drivetrain when the engine's network cannot be simulated this tick (unloaded part etc.). */
    public void markDrivetrainUnavailable() {
        setNotice(EngineNotice.DRIVETRAIN_UNAVAILABLE);
    }

    public void clearNotice(EngineNotice ifEquals) {
        if (notice == ifEquals) {
            notice = EngineNotice.NONE;
        }
    }

    // ------------------------------------------------------------------ output

    /** Current crankshaft speed = output speed at the drivetrain port, RPM (IE-RPM). */
    public double outputRpm() {
        return rpm;
    }

    /** Net torque the engine can currently deliver at its shaft (combustion − friction − pumping, ≥ 0), N·m. */
    public double availableTorqueNm() {
        return Math.max(0, lastCombustionTorqueNm - definition.frictionTorque(rpm) - lastPumpingTorqueNm);
    }

    /** {@link #availableTorqueNm()} × ω, W. */
    public double availablePowerW() {
        return EngineUnits.powerWatts(availableTorqueNm(), rpm);
    }

    /** External brake load for the standalone {@link #tick} (tests), N·m ≥ 0. The drivetrain does not use it. */
    public void setLoadTorqueNm(double loadTorqueNm) {
        this.loadTorqueNm = Math.max(0, loadTorqueNm);
    }

    // ------------------------------------------------------------------ observation

    public EngineDefinition definition() {
        return definition;
    }

    /** Ticks spent cranking in the current start attempt. */
    protected int crankTicks() {
        return crankTicks;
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

    /** The temperature, or {@code ambientC} while it has never been stepped (instead of 0 °C). */
    public double temperatureOr(double ambientC) {
        return Double.isNaN(temperatureC) ? ambientC : temperatureC;
    }

    public double throttle() {
        return throttle;
    }

    /** Torque delivered into the drivetrain last tick (negative = the engine was being driven), N·m. */
    public double shaftTorqueNm() {
        return lastShaftTorqueNm;
    }

    public double combustionTorqueNm() {
        return lastCombustionTorqueNm;
    }

    /** Gross combustion power (before friction and load), W. */
    public double combustionPowerW() {
        return EngineUnits.powerWatts(lastCombustionTorqueNm, rpm);
    }

    /** Power delivered into the drivetrain (shaft torque × ω), W; negative while being driven. */
    public double shaftPowerW() {
        return EngineUnits.powerWatts(lastShaftTorqueNm, rpm);
    }

    public double fuelRateMlPerSec() {
        return lastFuelRateMlPerSec;
    }

    // ------------------------------------------------------------------ persistence

    /** Persistent runtime state. Per-tick inputs (load, external cranking torque) are intentionally not saved. */
    public record Snapshot(EngineState state, EngineNotice notice, double rpm, double temperatureC, double throttle,
                           int crankTicks, double fuelDebtMl, boolean fuelStarved, double condition, double oilLife) {
        /** Without maintenance values (new engine, fresh oil). */
        public Snapshot(EngineState state, EngineNotice notice, double rpm, double temperatureC, double throttle,
                        int crankTicks, double fuelDebtMl, boolean fuelStarved) {
            this(state, notice, rpm, temperatureC, throttle, crankTicks, fuelDebtMl, fuelStarved, 1.0, 1.0);
        }
    }

    public Snapshot snapshot() {
        return new Snapshot(state, notice, rpm, temperatureC, throttle, crankTicks, fuelDebtMl, fuelStarved,
                maintenance.condition(), maintenance.oilLife());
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
        maintenance.restore(s.condition(), s.oilLife());
    }
}
