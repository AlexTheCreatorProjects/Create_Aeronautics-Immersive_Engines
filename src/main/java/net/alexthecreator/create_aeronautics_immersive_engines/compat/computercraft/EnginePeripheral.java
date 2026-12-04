package net.alexthecreator.create_aeronautics_immersive_engines.compat.computercraft;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.peripheral.IPeripheral;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.engine.EngineNotice;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Peripheral type {@code ie_engine} on an engine controller. All functions run on the server main thread
 * ({@code mainThread = true}); commands go through the same server-side paths as the GUI (start re-validates the
 * structure, throttle is refused while a redstone throttle port controls it). Units: RPM, °C, mB, FE, N·m, kW.
 */
public final class EnginePeripheral implements IPeripheral {
    private final EngineControllerBlockEntity engine;

    public EnginePeripheral(EngineControllerBlockEntity engine) {
        this.engine = engine;
    }

    @Override
    public String getType() {
        return "ie_engine";
    }

    @Override
    public Object getTarget() {
        return engine;
    }

    @Override
    public boolean equals(@Nullable IPeripheral other) {
        return other instanceof EnginePeripheral o && o.engine == engine;
    }

    @LuaFunction(mainThread = true)
    public final boolean isFormed() {
        return engine.isFormed();
    }

    /** "stopped", "cranking", "running", "stopping", "stalled" or "faulted". */
    @LuaFunction(mainThread = true)
    public final String getState() {
        return engine.engine().state().name().toLowerCase(Locale.ROOT);
    }

    /** Last notice (e.g. "no_fuel"), "none" if there is none. */
    @LuaFunction(mainThread = true)
    public final String getNotice() {
        return engine.engine().notice().name().toLowerCase(Locale.ROOT);
    }

    @LuaFunction(mainThread = true)
    public final double getRpm() {
        return engine.engine().rpm();
    }

    /** 0..1 */
    @LuaFunction(mainThread = true)
    public final double getThrottle() {
        return engine.engine().throttle();
    }

    /** Sets the throttle (0..1, clamped). Error while a redstone throttle port controls it. */
    @LuaFunction(mainThread = true)
    public final void setThrottle(double throttle) throws LuaException {
        if (!Double.isFinite(throttle)) {
            throw new LuaException("throttle must be a number between 0 and 1");
        }
        if (!engine.setThrottleCommand(throttle)) {
            throw new LuaException("throttle is controlled by a redstone port");
        }
    }

    /** Requests a start. Returns true if accepted, else false and the reason (e.g. "not_formed", "no_energy"). */
    @LuaFunction(mainThread = true)
    public final Object[] start() {
        EngineNotice notice = engine.start();
        return notice == EngineNotice.NONE
                ? new Object[]{true}
                : new Object[]{false, notice.name().toLowerCase(Locale.ROOT)};
    }

    @LuaFunction(mainThread = true)
    public final void stop() {
        engine.engine().requestStop();
    }

    @LuaFunction(mainThread = true)
    public final double getTemperature() {
        return engine.engine().temperatureC();
    }

    /** Engine condition in percent (100 = new, 0 = seized). */
    @LuaFunction(mainThread = true)
    public final double getCondition() {
        return engine.engine().maintenance().condition() * 100;
    }

    /** Oil life in percent (100 = fresh oil). */
    @LuaFunction(mainThread = true)
    public final double getOilLife() {
        return engine.engine().maintenance().oilLife() * 100;
    }

    @LuaFunction(mainThread = true)
    public final int getFuel() {
        return engine.fuelMb();
    }

    @LuaFunction(mainThread = true)
    public final int getFuelCapacity() {
        return engine.fuelCapacity();
    }

    @LuaFunction(mainThread = true)
    public final int getEnergy() {
        return engine.energyStorage().getEnergyStored();
    }

    /** Torque delivered into the drivetrain, N·m (negative when driven). */
    @LuaFunction(mainThread = true)
    public final double getLoad() {
        return engine.engine().shaftTorqueNm();
    }

    /** Shaft output power, kW. */
    @LuaFunction(mainThread = true)
    public final double getPower() {
        return engine.engine().shaftPowerW() / 1000.0;
    }
}
