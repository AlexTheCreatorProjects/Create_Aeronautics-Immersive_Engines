package net.alexthecreator.immersive_engines.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * A multiblock controller whose structure gives off heat (Prerelease11.4), e.g. to Cold Sweat's player temperature
 * ({@code compat/coldsweat/MultiblockHeatBlockTemp}). Common code; no integration types.
 */
public interface HeatEmitter {
    boolean isFormed();

    /** How much hotter than the surrounding air its surface is, K (0 = not warm). Server side. */
    double surfaceExcessK();

    /** Its structure (every member block radiates). */
    MultiblockDefinition heatShape();

    Direction facing();

    /** The controller's position (the structure's origin). */
    BlockPos getBlockPos();
}
