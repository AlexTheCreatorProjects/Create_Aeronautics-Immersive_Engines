package net.alexthecreator.create_aeronautics_immersive_engines.block.custom;

import com.mojang.serialization.MapCodec;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.AutomaticClutchBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.IEBlockEntities;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.NetworkTopology;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.PortLayouts;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * High-Speed Automatic Clutch: like the manual clutch (ENGAGED = one rigid part, otherwise two), but its block entity
 * disengages it above a configurable IE-RPM threshold and re-engages with hysteresis (see
 * {@link net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.AutomaticClutchLogic}).
 * Right-click opens a small GUI where both speeds can be typed in.
 */
public class HighSpeedAutomaticClutchBlock extends HighSpeedAxisBlock implements EntityBlock {
    public static final MapCodec<HighSpeedAutomaticClutchBlock> CODEC = simpleCodec(HighSpeedAutomaticClutchBlock::new);

    public HighSpeedAutomaticClutchBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(HighSpeedClutchBlock.ENGAGED, true));
    }

    @Override
    public MapCodec<? extends RotatedPillarBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(HighSpeedClutchBlock.ENGAGED);
    }

    @Override
    public NetworkTopology.Component drivetrainComponent(BlockState state, BlockPos pos) {
        boolean engaged = state.getValue(HighSpeedClutchBlock.ENGAGED);
        return new NetworkTopology.Component(PortLayouts.axial(state.getValue(AXIS), 0, engaged ? 0 : 1), SAFE_RPM, null);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AutomaticClutchBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || type != IEBlockEntities.AUTOMATIC_CLUTCH.get()) {
            return null;
        }
        return (lvl, pos, st, be) -> ((AutomaticClutchBlockEntity) be).serverTick();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof AutomaticClutchBlockEntity clutch) {
            player.openMenu(clutch, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
