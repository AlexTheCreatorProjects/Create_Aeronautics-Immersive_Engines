package net.alexthecreator.create_aeronautics_immersive_engines.block.custom;

import net.alexthecreator.create_aeronautics_immersive_engines.network.DrivetrainBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.network.HighSpeedNetworkManager;
import net.alexthecreator.create_aeronautics_immersive_engines.network.NetworkDiagnostics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Base of axis-oriented high-speed drivetrain blocks (shaft, gearbox, clutches). Keeps the network cache in sync with
 * the block: every placement, removal and state change invalidates the networks at and around it.
 * Right-click with an empty hand shows network diagnostics unless a subclass uses the click itself.
 */
public abstract class HighSpeedAxisBlock extends RotatedPillarBlock implements DrivetrainBlock {
    /** Safe operating speed of shafts, gearboxes and clutches, IE-RPM (exceeding it is reported; consequences: Stage 7). */
    public static final double SAFE_RPM = 10_000;

    protected HighSpeedAxisBlock(Properties properties) {
        super(properties);
    }

    /** Number of independent rigid parts in this state (2 for a disengaged clutch). */
    protected int groupCount(BlockState state) {
        return 1;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (level instanceof ServerLevel serverLevel && oldState != state) {
            HighSpeedNetworkManager.get(serverLevel).invalidate(pos);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (level instanceof ServerLevel serverLevel && newState != state) {
            HighSpeedNetworkManager.get(serverLevel).invalidate(pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        showDiagnostics(state, level, pos, player);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    protected void showDiagnostics(BlockState state, Level level, BlockPos pos, Player player) {
        if (level instanceof ServerLevel serverLevel) {
            NetworkDiagnostics.send(serverLevel, pos, groupCount(state), state.getValue(AXIS), player);
        }
    }
}
