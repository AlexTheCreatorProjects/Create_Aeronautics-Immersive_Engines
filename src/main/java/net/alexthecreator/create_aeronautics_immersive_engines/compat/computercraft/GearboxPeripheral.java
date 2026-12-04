package net.alexthecreator.create_aeronautics_immersive_engines.compat.computercraft;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.peripheral.IPeripheral;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.GearboxControllerBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.gearbox.GearboxMath;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/** Peripheral type {@code ie_gearbox} on both gearbox controllers. Main-thread functions; units RPM, kW. */
public final class GearboxPeripheral implements IPeripheral {
    private final GearboxControllerBlockEntity gearbox;

    public GearboxPeripheral(GearboxControllerBlockEntity gearbox) {
        this.gearbox = gearbox;
    }

    @Override
    public String getType() {
        return "ie_gearbox";
    }

    @Override
    public Object getTarget() {
        return gearbox;
    }

    @Override
    public boolean equals(@Nullable IPeripheral other) {
        return other instanceof GearboxPeripheral o && o.gearbox == gearbox;
    }

    /** "mechanical" or "advanced". */
    @LuaFunction(mainThread = true)
    public final String getKind() {
        return gearbox.kind().name().toLowerCase(Locale.ROOT);
    }

    @LuaFunction(mainThread = true)
    public final boolean isFormed() {
        return gearbox.isFormed();
    }

    @LuaFunction(mainThread = true)
    public final int getTargetRpm() {
        return gearbox.targetRpm();
    }

    /** Target output speed, 0..10000 RPM (clamped). */
    @LuaFunction(mainThread = true)
    public final void setTargetRpm(int rpm) throws LuaException {
        if (rpm < 0 || rpm > GearboxMath.MAX_TARGET_RPM) {
            throw new LuaException("target must be between 0 and " + GearboxMath.MAX_TARGET_RPM);
        }
        gearbox.setTargetRpm(rpm);
    }

    /** Output speed / input speed. */
    @LuaFunction(mainThread = true)
    public final double getRatio() {
        return gearbox.ratio();
    }

    @LuaFunction(mainThread = true)
    public final double getInputRpm() {
        return gearbox.inputRpm();
    }

    @LuaFunction(mainThread = true)
    public final double getOutputRpm() {
        return gearbox.outputRpm();
    }

    @LuaFunction(mainThread = true)
    public final double getLoss() {
        return gearbox.lossW() / 1000.0;
    }
}
