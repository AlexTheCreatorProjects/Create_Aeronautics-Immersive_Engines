package net.alexthecreator.immersive_engines.block.custom;

import com.mojang.serialization.MapCodec;
import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.entity.EngineControllerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Engine Maintenance Hatch: the service access point of an assembled engine. While the engine is formed the hatch is a
 * Multiblock Part (Prerelease10.3) and its clicks reach {@link EngineControllerBlockEntity#useOnPart}:
 * <ul>
 *   <li>Empty hand: service report (condition, oil life, temperature, running hours, advice) in the action bar.</li>
 *   <li>Engine Oil / Engine Repair Kit: the service action ({@link EngineControllerBlockEntity#service}).</li>
 * </ul>
 * A loose hatch (this block) only says "Assemble the engine first".
 */
public class MaintenanceHatchBlock extends HorizontalFacingBlock {
    public static final MapCodec<MaintenanceHatchBlock> CODEC = simpleCodec(MaintenanceHatchBlock::new);
    public static final String MSG_NOT_ASSEMBLED = "message." + ImmersiveEngines.MOD_ID + ".service.not_assembled";

    public MaintenanceHatchBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hitResult) {
        if (!(stack.getItem() instanceof net.alexthecreator.immersive_engines.item.custom.EngineServiceItem)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            player.displayClientMessage(Component.translatable(MSG_NOT_ASSEMBLED), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide) {
            player.displayClientMessage(Component.translatable(MSG_NOT_ASSEMBLED), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
