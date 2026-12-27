package net.alexthecreator.immersive_engines.api.engine;

import net.alexthecreator.immersive_engines.simulation.engine.EngineDefinitions;

/**
 * Type-specific limits and tuning of an engine. Immutable; one instance per engine type (see {@link EngineDefinitions}).
 * All values use the units documented in {@link EngineUnits}.
 *
 * @param idleRpm                  target speed of the idle governor at zero throttle
 * @param redlineRpm               rev limiter: no combustion at or above this speed
 * @param limiterBandRpm           soft limiter: throttle fades linearly to 0 over this band below redline
 *                                 (a hard cut makes the engine bounce and readouts flicker)
 * @param minFiringRpm             below this speed the engine cannot fire
 * @param runningRpm               CRANKING becomes RUNNING at or above this speed
 * @param stallRpm                 RUNNING becomes STALLED below this speed
 * @param peakTorqueNm             full-throttle combustion torque at {@code peakTorqueRpm}
 * @param peakTorqueRpm            speed of peak torque
 * @param torqueCurveHalfWidthRpm  torque falls off parabolically: f = 1 − ((rpm − peak) / halfWidth)²
 * @param minTorqueFraction        lower clamp of the torque curve factor
 * @param throttleFlowRpm          throttle air-flow limit: at plate opening o the cylinders fill completely only up to
 *                                 o × throttleFlowRpm; above that, torque scales with o × throttleFlowRpm / rpm (air
 *                                 per second is limited, so air per revolution falls). Gives a smooth, stable part-throttle
 *                                 speed response; at wide-open throttle it must exceed the redline (no effect).
 *                                 {@code 0} = no throttle plate ({@link #hasThrottlePlate()}; diesel): the opening is the
 *                                 injected fuel quantity, torque follows it directly, and the pumping loss does not depend
 *                                 on it.
 * @param idleBaseThrottle         governor throttle at exactly idle speed
 * @param idleGovernorGain         extra governor throttle per unit of relative under-speed ((idle − rpm) / idle)
 * @param frictionStaticNm         friction torque while turning (independent of throttle), constant part
 * @param frictionViscousNmPerRadS friction torque, part proportional to ω
 * @param pumpingLossNm            closed-throttle pumping loss (engine braking), constant part. Scaled by
 *                                 (1 − throttle opening): none at wide-open throttle, full when the engine is
 *                                 shut off. Lets a heavy crank still coast down in a reasonable time.
 * @param pumpingLossNmPerKRpm     closed-throttle pumping loss, part proportional to speed (per 1000 RPM)
 * @param inertiaKgM2              rotating inertia (crank, flywheel, attached rotating parts)
 * @param bsfcGramsPerKWh          fuel mass per unit of combustion work
 * @param fuelDensityGramsPerMl    fuel density (1 mB = 1 mL)
 * @param starterStallTorqueNm     electric starter torque at 0 RPM (linear DC-motor line); {@code 0} = no starter
 *                                 ({@link #hasStarter()}: it only starts when the drivetrain already turns it past
 *                                 {@code minFiringRpm}, e.g. a gigantic engine started by a smaller one)
 * @param starterNoLoadRpm         electric starter speed at which its torque reaches 0
 * @param starterEnergyPerTick     FE drawn each tick while the electric starter is engaged
 * @param minCrankTicks            minimum cranking time before RUNNING (avoids instant starts)
 * @param maxCrankTicks            cranking timeout; then STALLED (start failed)
 * @param heatToCoolantFraction    fraction of combustion power that heats the engine block
 * @param coolingWattsPerKelvin    heat rejected per K above ambient
 * @param heatCapacityJoulesPerKelvin thermal mass of the engine
 * @param overheatC                RUNNING becomes FAULTED at or above this temperature
 * @param restartBelowC            a FAULTED engine can only be restarted below this temperature
 */
public record EngineDefinition(
        double idleRpm, double redlineRpm, double limiterBandRpm, double minFiringRpm, double runningRpm, double stallRpm,
        double peakTorqueNm, double peakTorqueRpm, double torqueCurveHalfWidthRpm, double minTorqueFraction,
        double throttleFlowRpm, double idleBaseThrottle, double idleGovernorGain,
        double frictionStaticNm, double frictionViscousNmPerRadS,
        double pumpingLossNm, double pumpingLossNmPerKRpm, double inertiaKgM2,
        double bsfcGramsPerKWh, double fuelDensityGramsPerMl,
        double starterStallTorqueNm, double starterNoLoadRpm, int starterEnergyPerTick, int minCrankTicks, int maxCrankTicks,
        double heatToCoolantFraction, double coolingWattsPerKelvin, double heatCapacityJoulesPerKelvin,
        double overheatC, double restartBelowC) {

    public EngineDefinition {
        require(minFiringRpm < runningRpm && stallRpm < runningRpm && runningRpm < idleRpm && idleRpm < redlineRpm,
                "speeds must satisfy minFiring, stall < running < idle < redline");
        require(limiterBandRpm > 0 && redlineRpm - limiterBandRpm > idleRpm, "limiter band must lie above idle");
        require(peakTorqueNm > 0 && inertiaKgM2 > 0 && torqueCurveHalfWidthRpm > 0, "torque/inertia must be positive");
        require(throttleFlowRpm == 0 || throttleFlowRpm >= redlineRpm, "wide-open throttle must not restrict air flow below the redline");
        require(pumpingLossNm >= 0 && pumpingLossNmPerKRpm >= 0, "pumping losses must not be negative");
        require(minTorqueFraction >= 0&& minTorqueFraction <= 1, "minTorqueFraction must be in [0,1]");
        require(starterStallTorqueNm >= 0, "starter torque must not be negative");
        require(starterStallTorqueNm == 0 || starterNoLoadRpm > minFiringRpm, "the starter must be able to reach the minimum firing speed");
        require(starterEnergyPerTick >= 0 && minCrankTicks >= 0 && maxCrankTicks > minCrankTicks, "invalid starter timing");
        require(coolingWattsPerKelvin > 0 && heatCapacityJoulesPerKelvin > 0, "thermal values must be positive");
        require(restartBelowC < overheatC, "restart temperature must be below overheat temperature");
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalArgumentException("Invalid engine definition: " + message);
        }
    }

    /** Whether an electric starter cranks it (see {@code starterStallTorqueNm}). */
    public boolean hasStarter() {
        return starterStallTorqueNm > 0;
    }

    /** Whether the air flow is throttled (spark ignition) or only the fuel quantity (diesel), see {@code throttleFlowRpm}. */
    public boolean hasThrottlePlate() {
        return throttleFlowRpm > 0;
    }

    /** Full-throttle torque curve factor in [minTorqueFraction, 1]. */
    public double torqueCurve(double rpm) {
        double x = (rpm - peakTorqueRpm) / torqueCurveHalfWidthRpm;
        return Math.max(minTorqueFraction, 1.0 - x * x);
    }

    /** Friction/pumping torque at a given speed (only acts while turning). */
    public double frictionTorque(double rpm) {
        return rpm <= 0 ? 0 : frictionStaticNm + frictionViscousNmPerRadS * EngineUnits.rpmToRadPerSec(rpm);
    }

    /**
     * Pumping loss (engine braking) for a throttle-plate opening in [0, 1]: full when closed, none when wide open.
     * Without a throttle plate always the full value (gas exchange; a diesel brakes little). Only acts while turning.
     */
    public double pumpingTorque(double rpm, double throttleOpening) {
        if (rpm <= 0) {
            return 0;
        }
        double closed = hasThrottlePlate() ? 1.0 - Math.min(1.0, Math.max(0.0, throttleOpening)) : 1.0;
        return closed * (pumpingLossNm + pumpingLossNmPerKRpm * rpm / 1000.0);
    }

    /** Electric starter torque (linear motor line), 0 at or above its no-load speed. */
    public double starterTorque(double rpm) {
        if (!hasStarter()) {
            return 0;
        }
        return starterStallTorqueNm * Math.max(0.0, 1.0 - rpm / starterNoLoadRpm);
    }

    /**
     * Cylinder fill in [0, 1] for a throttle-plate opening at this speed (see {@code throttleFlowRpm}). Without a throttle
     * plate the opening itself (the fuel quantity).
     */
    public double cylinderFill(double throttleOpening, double rpm) {
        if (!hasThrottlePlate()) {
            return Math.min(1.0, Math.max(0.0, throttleOpening));
        }
        if (rpm <= 1) {
            return 1.0;
        }
        return Math.min(1.0, Math.max(0.0, throttleOpening) * throttleFlowRpm / rpm);
    }

    /** Idle governor throttle: base at idle, more when below idle, never more than 1. */
    public double governorThrottle(double rpm) {
        double underSpeed = (idleRpm - rpm) / idleRpm;
        return Math.min(1.0, Math.max(0.0, idleBaseThrottle + idleGovernorGain * underSpeed));
    }

    /** Soft rev limiter factor in [0, 1]: 1 below the band, falling linearly to 0 at redline. */
    public double limiterFactor(double rpm) {
        return Math.min(1.0, Math.max(0.0, (redlineRpm - rpm) / limiterBandRpm));
    }

    /** Fuel volume (mL = mB) for a given amount of combustion work in joules. */
    public double fuelMlForWork(double joules) {
        return joules / EngineUnits.JOULES_PER_KWH * bsfcGramsPerKWh / fuelDensityGramsPerMl;
    }
}
