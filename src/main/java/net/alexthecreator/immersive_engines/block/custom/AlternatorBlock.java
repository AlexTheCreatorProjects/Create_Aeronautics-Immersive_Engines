package net.alexthecreator.immersive_engines.block.custom;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import net.alexthecreator.immersive_engines.block.entity.IEBlockEntities;
import net.alexthecreator.immersive_engines.simulation.drivetrain.DrivetrainBlock;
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

/**
 * Alternator (Create: Power Grid only — registered only when Power Grid is installed, see {@code IEBlocks.ALTERNATOR}).
 * A high-speed drivetrain member: the shaft connects to the <b>back</b> face (opposite {@link #FACING}); the + / −
 * terminals sit on the front face. This class references no Power Grid type; the block entity
 * ({@code compat/powergrid/AlternatorBlockEntity}) does the electrical and mechanical work.
 */
public class AlternatorBlock extends HorizontalFacingBlock implements EntityBlock, DrivetrainBlock {
    public static final MapCodec<AlternatorBlock> CODEC = simpleCodec(AlternatorBlock::new);
    /** Shaft speed limit (IE-RPM) before the drivetrain counts it as overspeed. */
    public static final double SAFE_RPM = 10_000;

    public AlternatorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    public void appendHoverText(net.minecraft.world.item.ItemStack stack, net.minecraft.world.item.Item.TooltipContext context,
                                List<net.minecraft.network.chat.Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(net.minecraft.network.chat.Component.translatable("tooltip." + net.alexthecreator.immersive_engines.ImmersiveEngines.MOD_ID
                + ".alternator").withStyle(net.minecraft.ChatFormatting.GRAY));
    }

    @Override
    public NetworkTopology.Component drivetrainComponent(BlockState state, BlockPos pos) {
        return new NetworkTopology.Component(List.of(new NetworkTopology.Port(state.getValue(FACING).getOpposite(), 0, 1.0)),
                SAFE_RPM, pos);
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
