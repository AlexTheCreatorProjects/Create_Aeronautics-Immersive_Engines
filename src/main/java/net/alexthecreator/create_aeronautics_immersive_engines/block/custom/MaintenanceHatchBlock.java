package net.alexthecreator.create_aeronautics_immersive_engines.block.custom;

import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.SlottedMultiblockPart;
import com.mojang.serialization.MapCodec;
import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.item.custom.EngineServiceItem;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.MultiblockFormation;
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
import org.jetbrains.annotations.Nullable;

/**
 * Engine Maintenance Hatch: the service access point of an assembled engine.
 * <ul>
 *   <li>Empty hand: service report (condition, oil life, temperature, running hours, advice) in the action bar.</li>
 *   <li>Engine Oil / Engine Repair Kit: the service action ({@link EngineControllerBlockEntity#service}); the rules
 *       (engine off, cool enough) live in the engine model.</li>
 * </ul>
 */
public class MaintenanceHatchBlock extends HorizontalMultiblockPartBlock implements SlottedMultiblockPart {
    public static final MapCodec<MaintenanceHatchBlock> CODEC = simpleCodec(MaintenanceHatchBlock::new);
    public static final String MSG_NOT_ASSEMBLED = "message." + CreateAeronauticsImmersiveEngines.MOD_ID + ".service.not_assembled";

    public MaintenanceHatchBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    private static @Nullable EngineControllerBlockEntity engine(Level level, BlockPos pos, BlockState state) {
        if (!MultiblockFormation.isFormed(state)) {
            return null;
        }
        return MultiblockFormation.findOwner(level, pos, state, null) instanceof MultiblockFormation.OwnerLookup.Found found
                && found.controller() instanceof EngineControllerBlockEntity engine ? engine : null;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hitResult) {
        if (!(stack.getItem() instanceof EngineServiceItem)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            EngineControllerBlockEntity engine = engine(level, pos, state);
            if (engine == null) {
                player.displayClientMessage(Component.translatable(MSG_NOT_ASSEMBLED), true);
            } else {
                engine.service(player, hand, stack);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide) {
            EngineControllerBlockEntity engine = engine(level, pos, state);
            player.displayClientMessage(engine == null ? Component.translatable(MSG_NOT_ASSEMBLED) : engine.serviceReport(), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
