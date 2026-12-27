package net.alexthecreator.immersive_engines.api.engine;

/**
 * Read and control access to one engine, implemented by the engine controller's block entity (get it with
 * {@code ImmersiveEnginesApi.engineAt}). Server side: values are live. On the client only {@link #engineType()} and
 * {@link #isFormed()} are reliable (the rest is synchronized for displays, not for logic).
 */
public interface EngineInfo {
    /** The engine's type (never null; the controller block decides it). */
    EngineType engineType();

    /** Whether the structure is assembled. An unformed engine cannot start. */
    boolean isFormed();

    EngineState engineState();

    /** Why the engine refused or stopped last, or {@link EngineNotice#NONE}. */
    EngineNotice engineNotice();

    /** Crankshaft speed, RPM. */
    double engineRpm();

    /** Throttle 0..1. */
    double engineThrottle();

    /** Engine temperature, °C. */
    double engineTemperatureC();

    /** Torque delivered into the drivetrain, N·m (negative = the drivetrain turns the engine). */
    double engineShaftTorqueNm();

    /** Power delivered into the drivetrain, W. */
    double engineShaftPowerW();

    /** Fuel in the engine's tanks, mB (0 for electric engines). */
    int fuelMb();

    int fuelCapacity();

    /** Energy in the starter (or electric supply) buffer, FE. */
    int energyStoredFe();

    /** Requests a start (server only). Returns {@link EngineNotice#NONE} when the start sequence began. */
    EngineNotice start();

    /** Requests a stop (server only). */
    void requestStop();

    /** Sets the throttle 0..1 (server only); false while a redstone throttle port controls it. */
    boolean setThrottleCommand(double throttle);
}
