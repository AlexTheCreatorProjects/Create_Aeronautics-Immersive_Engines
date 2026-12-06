package net.alexthecreator.create_aeronautics_immersive_engines.compat.computercraft;

import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.peripheral.IPeripheral;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.HighSpeedClutchBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.AutomaticClutchBlockEntity;
import org.jetbrains.annotations.Nullable;

/** Peripheral type {@code ie_automatic_clutch}. Speeds in RPM; the setters clamp like the GUI. */
public final class AutomaticClutchPeripheral implements IPeripheral {
    private final AutomaticClutchBlockEntity clutch;

    public AutomaticClutchPeripheral(AutomaticClutchBlockEntity clutch) {
        this.clutch = clutch;
    }

    @Override
    public String getType() {
        return "ie_automatic_clutch";
    }

    @Override
    public Object getTarget() {
        return clutch;
    }

    @Override
    public boolean equals(@Nullable IPeripheral other) {
        return other instanceof AutomaticClutchPeripheral o && o.clutch == clutch;
    }

    @LuaFunction(mainThread = true)
    public final boolean isEngaged() {
        return clutch.getBlockState().getValue(HighSpeedClutchBlock.ENGAGED);
    }

    /** Disengages above this speed. */
    @LuaFunction(mainThread = true)
    public final int getThreshold() {
        return clutch.thresholdRpm();
    }

    @LuaFunction(mainThread = true)
    public final void setThreshold(int rpm) {
        clutch.setThresholdRpm(rpm);
    }

    /** Re-engages below this speed. */
    @LuaFunction(mainThread = true)
    public final int getReconnect() {
        return clutch.reconnectRpm();
    }

    @LuaFunction(mainThread = true)
    public final void setReconnect(int rpm) {
        clutch.setReconnectRpm(rpm);
    }
}
