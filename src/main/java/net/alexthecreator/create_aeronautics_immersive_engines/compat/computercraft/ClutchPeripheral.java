package net.alexthecreator.create_aeronautics_immersive_engines.compat.computercraft;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.peripheral.IPeripheral;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.ClutchControlMode;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.HighSpeedClutchBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * Peripheral type {@code ie_clutch} on the High-Speed Clutch (a block without a block entity, so it is read from the
 * world each call). setEngaged works in manual mode, exactly like right-clicking it; in redstone mode the redstone
 * signal decides (a computer can still drive it through its redstone outputs, or switch it to manual with setMode).
 */
public final class ClutchPeripheral implements IPeripheral {
    private final Level level;
    private final BlockPos pos;

    public ClutchPeripheral(Level level, BlockPos pos) {
        this.level = level;
        this.pos = pos.immutable();
    }

    @Override
    public String getType() {
        return "ie_clutch";
    }

    @Override
    public boolean equals(@Nullable IPeripheral other) {
        return other instanceof ClutchPeripheral o && o.level == level && o.pos.equals(pos);
    }

    private BlockState state() throws LuaException {
        BlockState state = level.getBlockState(pos);
        if (!state.hasProperty(HighSpeedClutchBlock.ENGAGED) || !state.hasProperty(HighSpeedClutchBlock.MODE)) {
            throw new LuaException("the clutch is gone");
        }
        return state;
    }

    @LuaFunction(mainThread = true)
    public final boolean isEngaged() throws LuaException {
        return state().getValue(HighSpeedClutchBlock.ENGAGED);
    }

    /** "manual" or "redstone". */
    @LuaFunction(mainThread = true)
    public final String getMode() throws LuaException {
        return state().getValue(HighSpeedClutchBlock.MODE).getSerializedName();
    }

    /** "manual" or "redstone" (redstone: the clutch follows its signal immediately, powered = disengaged). */
    @LuaFunction(mainThread = true)
    public final void setMode(String mode) throws LuaException {
        ClutchControlMode value = switch (mode.toLowerCase(Locale.ROOT)) {
            case "manual" -> ClutchControlMode.MANUAL;
            case "redstone" -> ClutchControlMode.REDSTONE;
            default -> throw new LuaException("mode must be \"manual\" or \"redstone\"");
        };
        BlockState next = state().setValue(HighSpeedClutchBlock.MODE, value);
        if (value == ClutchControlMode.REDSTONE) {
            next = next.setValue(HighSpeedClutchBlock.ENGAGED, !level.hasNeighborSignal(pos));
        }
        level.setBlock(pos, next, Block.UPDATE_ALL);
    }

    /** Manual mode only (redstone mode: the signal decides). */
    @LuaFunction(mainThread = true)
    public final void setEngaged(boolean engaged) throws LuaException {
        BlockState state = state();
        if (state.getValue(HighSpeedClutchBlock.MODE) != ClutchControlMode.MANUAL) {
            throw new LuaException("the clutch is in redstone mode: use a redstone output, or setMode(\"manual\")");
        }
        if (state.getValue(HighSpeedClutchBlock.ENGAGED) != engaged) {
            level.setBlock(pos, state.setValue(HighSpeedClutchBlock.ENGAGED, engaged), Block.UPDATE_ALL);
        }
    }
}
