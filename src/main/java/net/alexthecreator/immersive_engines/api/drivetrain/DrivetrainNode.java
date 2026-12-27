package net.alexthecreator.immersive_engines.api.drivetrain;

import net.minecraft.core.BlockPos;

/**
 * One rigid part of a drivetrain block: blocks with several groups (a disengaged clutch) are several nodes.
 *
 * @param pos   the block
 * @param group which rigid part of it (see {@link DrivetrainPort#group()}); 0 for blocks with one part
 */
public record DrivetrainNode(BlockPos pos, int group) {
}
