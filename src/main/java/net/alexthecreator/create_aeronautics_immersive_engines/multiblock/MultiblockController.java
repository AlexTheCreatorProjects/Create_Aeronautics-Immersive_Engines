package net.alexthecreator.create_aeronautics_immersive_engines.multiblock;

import net.minecraft.core.BlockPos;

/** Implemented by the block entity of a multiblock controller. Server-side calls only. */
public interface MultiblockController {
    /** A formed member at {@code memberPos} was removed, replaced or changed state. Must re-check promptly. */
    void onMemberChanged(BlockPos memberPos);

    /**
     * Called once whenever this controller's structure stops being formed, for any reason. Implementations must stop
     * any running machine and clear runtime state here.
     */
    void onUnformed();
}
