package net.alexthecreator.create_aeronautics_immersive_engines.block.custom;

import com.mojang.serialization.MapCodec;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.CreativeDynamometerBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.IEBlockEntities;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.DrivetrainBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.HighSpeedNetworkManager;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.NetworkTopology;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.PortLayouts;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * CREATIVE / TESTING block: an adjustable brake (dynamometer) for the high-speed network, so engine output and load
 * handling can be tested before real consumers exist (converter: Stage 5, propeller: Stage 6). Connects on all six
 * faces, 1:1. Right-click: brake +20 N·m, sneak + right-click: −20 N·m; each click shows the reading.
 */
public class CreativeDynamometerBlock extends Block implements EntityBlock, DrivetrainBlock {
    public static final MapCodec<CreativeDynamometerBlock> CODEC = simpleCodec(CreativeDynamometerBlock::new);
    public CreativeDynamometerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    public NetworkTopology.Component drivetrainComponent(BlockState state, BlockPos pos) {
        return new NetworkTopology.Component(PortLayouts.allSides(), HighSpeedAxisBlock.SAFE_RPM, pos);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CreativeDynamometerBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || type != IEBlockEntities.CREATIVE_DYNAMOMETER.get()) {
            return null;
        }
        return (lvl, pos, st, be) -> ((CreativeDynamometerBlockEntity) be).serverTick();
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
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof CreativeDynamometerBlockEntity dyno) {
            dyno.adjustBrake(player.isShiftKeyDown());
            dyno.sendReading(player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
