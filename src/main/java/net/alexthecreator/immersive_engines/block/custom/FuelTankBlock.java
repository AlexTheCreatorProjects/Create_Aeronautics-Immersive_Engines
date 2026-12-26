package net.alexthecreator.immersive_engines.block.custom;

import com.mojang.serialization.MapCodec;
import net.alexthecreator.immersive_engines.block.entity.FuelTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.alexthecreator.immersive_engines.util.FluidContainerSounds;
import net.neoforged.neoforge.capabilities.Capabilities;

/**
 * Engine Fuel Tank: a multiblock member that also stores fuel (see {@link FuelTankBlockEntity}). While its engine is
 * formed it is a Multiblock Part and its fuel lives in the engine controller; disassembly gives it back.
 */
public class FuelTankBlock extends Block implements EntityBlock {
    public static final MapCodec<FuelTankBlock> CODEC = simpleCodec(FuelTankBlock::new);

    public FuelTankBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FuelTankBlockEntity(pos, state);
    }

    /** Buckets and other fluid containers fill/empty the tank (uses the registered fluid handler capability). */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hitResult) {
        IFluidHandler handler = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, hitResult.getDirection());
        if (level.isClientSide) { // the server decides and plays the sound
            return FluidUtil.getFluidHandler(stack).isPresent() ? ItemInteractionResult.SUCCESS : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (handler != null && FluidContainerSounds.interact(player, hand, level, pos, handler)) {
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
}
