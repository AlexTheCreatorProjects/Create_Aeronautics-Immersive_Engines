package net.alexthecreator.create_aeronautics_immersive_engines.block.custom;

import net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.DrivetrainBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.HighSpeedNetworkManager;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Base of axis-oriented high-speed drivetrain blocks (shaft, clutches). Keeps the network cache in sync with the
 * block: every placement, removal and state change invalidates the networks at and around it.
 * Diagnostics are read with the Drivetrain Analyzer item.
 */
public abstract class HighSpeedAxisBlock extends RotatedPillarBlock implements DrivetrainBlock {
    /** Safe operating speed of shafts, gearboxes and clutches, IE-RPM (exceeding it is reported; consequences: Stage 7). */
    public static final double SAFE_RPM = 10_000;

    protected HighSpeedAxisBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (oldState != state) {
            HighSpeedNetworkManager.onBlockChanged(level, pos);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (newState != state) {
            HighSpeedNetworkManager.onBlockChanged(level, pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
