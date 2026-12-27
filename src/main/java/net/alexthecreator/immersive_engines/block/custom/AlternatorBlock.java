package net.alexthecreator.immersive_engines.block.custom;

import net.alexthecreator.immersive_engines.api.drivetrain.DrivetrainBlock;
import net.alexthecreator.immersive_engines.api.drivetrain.DrivetrainComponent;
import net.alexthecreator.immersive_engines.api.drivetrain.DrivetrainPort;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import net.alexthecreator.immersive_engines.block.entity.IEBlockEntities;
import net.alexthecreator.immersive_engines.simulation.drivetrain.HighSpeedNetworkManager;
import net.alexthecreator.immersive_engines.simulation.drivetrain.NetworkTopology;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * Alternator (Create: Power Grid only — registered only when Power Grid is installed, see {@code IEBlocks.ALTERNATOR}).
 * A high-speed drivetrain member: the shaft connects to the <b>back</b> face (opposite {@link #FACING}); the + / −
 * terminals sit on the front face. This class references no Power Grid type; the block entity
 * ({@code compat/powergrid/AlternatorBlockEntity}) does the electrical and mechanical work.
 */
public class AlternatorBlock extends HorizontalFacingBlock implements EntityBlock, DrivetrainBlock {
    public static final MapCodec<AlternatorBlock> CODEC = simpleCodec(AlternatorBlock::new);

    public AlternatorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context,
                                List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("tooltip." + ImmersiveEngines.MOD_ID
                + ".alternator").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public DrivetrainComponent drivetrainComponent(BlockState state, BlockPos pos) {
        return new DrivetrainComponent(List.of(new DrivetrainPort(state.getValue(FACING).getOpposite(), 0, 1.0)),
                NetworkTopology.NO_LIMIT, pos);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return IEBlockEntities.ALTERNATOR.get().create(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return (lvl, pos, st, be) -> {
            if (be instanceof SmartBlockEntity smart) {
                smart.tick();
            }
        };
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
}
