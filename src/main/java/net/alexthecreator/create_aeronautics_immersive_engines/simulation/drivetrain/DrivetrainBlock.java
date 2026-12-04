package net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Implemented by blocks that take part in the high-speed network. The returned component must depend only on the
 * block's own state (and position), so the blockstate stays the single source of truth for topology.
 * Implementations must call {@link HighSpeedNetworkManager#invalidate} when their state changes.
 */
public interface DrivetrainBlock {
    @Nullable
    NetworkTopology.Component drivetrainComponent(BlockState state, BlockPos pos);
}
