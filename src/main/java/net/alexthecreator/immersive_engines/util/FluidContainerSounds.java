package net.alexthecreator.immersive_engines.util;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Bucket (or other container) ↔ tank interaction with a sound for every fluid (Prerelease11.4). NeoForge's
 * {@link FluidUtil} plays only the sound the fluid type defines; other mods' fluids (e.g. Create: Diesel Generators\'
 * fuels) define none, so the vanilla bucket sounds are played for them instead.
 */
public final class FluidContainerSounds {
    private FluidContainerSounds() {
    }

    /** Like {@link FluidUtil#interactWithFluidHandler(Player, InteractionHand, IFluidHandler)}, with a fallback sound. */
    public static boolean interact(Player player, InteractionHand hand, Level level, BlockPos pos, IFluidHandler handler) {
        FluidStack inTankBefore = handler.getFluidInTank(0).copy();
        if (!FluidUtil.interactWithFluidHandler(player, hand, handler)) {
            return false;
        }
        FluidStack inTankAfter = handler.getFluidInTank(0);
        boolean filledTank = inTankAfter.getAmount() > inTankBefore.getAmount();
        FluidStack moved = filledTank ? inTankAfter : inTankBefore;
        if (!moved.isEmpty() && moved.getFluidType().getSound(moved, filledTank ? SoundActions.BUCKET_EMPTY : SoundActions.BUCKET_FILL) == null) {
            SoundEvent sound = filledTank ? SoundEvents.BUCKET_EMPTY : SoundEvents.BUCKET_FILL;
            level.playSound(null, pos, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return true;
    }
}
