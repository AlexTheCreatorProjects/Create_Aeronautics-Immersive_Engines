package net.alexthecreator.immersive_engines.api.drivetrain;

import net.alexthecreator.immersive_engines.api.ImmersiveEnginesApi;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Implemented by blocks that take part in the high-speed network. The returned component must depend only on the
 * block's own state (and position), so the blockstate stays the single source of truth for topology.
 * Implementations must call {@link ImmersiveEnginesApi#drivetrainChanged} when their state changes (placed, removed,
 * connections changed).
 */
public interface DrivetrainBlock {
    @Nullable
    DrivetrainComponent drivetrainComponent(BlockState state, BlockPos pos);
}
