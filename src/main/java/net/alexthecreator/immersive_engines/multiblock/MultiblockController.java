package net.alexthecreator.immersive_engines.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

/**
 * Implemented by the block entity of a multiblock controller. Server-side calls unless noted.
 *
 * <p>Since Prerelease10.3 most members are {@link net.alexthecreator.immersive_engines.block.custom.MultiblockPartBlock
 * Multiblock Parts} while formed; the controller is their single owner (IE style) and the hooks below let it take over
 * what the original blocks did: their contents ({@link #absorbMember} / {@link #restoreMember}), their clicks and
 * their fluid capability. {@code original} is always the structure-file blockstate of that position, in world
 * orientation.
 */
public interface MultiblockController {
    /** A formed member at {@code memberPos} was removed, replaced or changed state. Must re-check promptly. */
    void onMemberChanged(BlockPos memberPos);

    /**
     * Called once whenever this controller's structure stops being formed, for any reason. Implementations must stop
     * any running machine and clear runtime state here.
     */
    void onUnformed();

    /** Forming: the block at {@code offset} is about to become a part; take over its contents (e.g. a tank's fuel). */
    default void absorbMember(Vec3i offset, BlockState original, @Nullable BlockEntity blockEntity) {
    }

    /** Disassembly: the part at {@code offset} was turned back into {@code original}; give its contents back. */
    default void restoreMember(Vec3i offset, BlockState original, @Nullable BlockEntity blockEntity) {
    }

    /** Disassembly finished: anything not given back (e.g. the fuel of a broken tank) is lost now. */
    default void afterRelease() {
    }

    /** An item used on a formed part. Both sides (the client gets PASS-like defaults unless overridden). */
    default ItemInteractionResult useItemOnPart(Vec3i offset, BlockState original, ItemStack stack, Player player,
                                                InteractionHand hand, BlockHitResult hit) {
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** An empty-hand click on a formed part. Both sides. */
    default InteractionResult useWithoutItemOnPart(Vec3i offset, BlockState original, Player player, BlockHitResult hit) {
        return InteractionResult.PASS;
    }

    /** The fluid handler a formed part offers on {@code side} (e.g. the engine's fuel at the fuel tank), or null. */
    @Nullable
    default IFluidHandler partFluidHandler(Vec3i offset, BlockState original, @Nullable Direction side) {
        return null;
    }
}
