package net.alexthecreator.immersive_engines.compat.sable;

import net.alexthecreator.immersive_engines.api.drivetrain.DrivetrainBlock;
import net.alexthecreator.immersive_engines.api.drivetrain.DrivetrainComponent;
import net.alexthecreator.immersive_engines.api.drivetrain.DrivetrainPort;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.foundation.block.IBE;
import net.alexthecreator.immersive_engines.block.custom.FacingBlock;
import net.alexthecreator.immersive_engines.block.entity.IEBlockEntities;
import net.alexthecreator.immersive_engines.item.IEItems;
import net.alexthecreator.immersive_engines.simulation.drivetrain.HighSpeedNetworkManager;
import net.alexthecreator.immersive_engines.simulation.propeller.PropellerMath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * High-Speed Large Propeller. FACING is the front (blade side); the high-speed port is the back face. Placed with its
 * back against the clicked block (e.g. a shaft end). The thrust direction (towards the front or the back) is chosen
 * with Create's value box on the four sides. Thrust reaches a ship only when the block is on a Sable sub-level.
 */
public class HighSpeedLargePropellerBlock extends FacingBlock implements IBE<HighSpeedLargePropellerBlockEntity>, DrivetrainBlock {
    public static final MapCodec<HighSpeedLargePropellerBlock> CODEC = simpleCodec(HighSpeedLargePropellerBlock::new);

    public HighSpeedLargePropellerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends DirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    public Class<HighSpeedLargePropellerBlockEntity> getBlockEntityClass() {
        return HighSpeedLargePropellerBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends HighSpeedLargePropellerBlockEntity> getBlockEntityType() {
        return IEBlockEntities.HIGH_SPEED_LARGE_PROPELLER.get();
    }

    @Override
    public DrivetrainComponent drivetrainComponent(BlockState state, BlockPos pos) {
        Direction port = state.getValue(FACING).getOpposite();
        return new DrivetrainComponent(List.of(new DrivetrainPort(port, 0, 1.0)), PropellerMath.SAFE_RPM, pos);
    }

    /** An Engine Repair Kit removes blade fatigue (see {@link HighSpeedLargePropellerBlockEntity#repair}). */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hitResult) {
        if (!stack.is(IEItems.ENGINE_REPAIR_KIT.get())) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof HighSpeedLargePropellerBlockEntity propeller) {
            propeller.repair(player, stack);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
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
        IBE.onRemove(state, level, pos, newState);
    }
}
