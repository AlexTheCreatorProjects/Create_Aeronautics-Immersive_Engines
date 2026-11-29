package net.alexthecreator.create_aeronautics_immersive_engines.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Shared behavior for multiblock member blocks. Member blocks stay ordinary, individually identifiable blocks;
 * they only carry a {@link MultiblockFormation#FORMED} blockstate property and no block entity.
 */
public final class MultiblockParts {
    private MultiblockParts() {
    }

    /**
     * Call from {@code Block#onRemove}. Vanilla calls it server-side for every state change at the position
     * (breaking, replacing, explosions, pistons, /setblock), after the new state is already in the world.
     */
    public static void onRemove(BlockState oldState, Level level, BlockPos pos, BlockState newState) {
        if (level.isClientSide || !isFormed(oldState)) {
            return;
        }
        if (newState.is(oldState.getBlock()) && !isFormed(newState)) {
            return; // the framework itself is releasing this part
        }
        if (MultiblockFormation.findOwner(level, pos, oldState, null) instanceof MultiblockFormation.OwnerLookup.Found found) {
            found.controller().onMemberChanged(pos);
        }
    }

    // ---------------------------------------------------------------- formed appearance (IE-style transformation)
    //
    // A formed block stays a real block (collision, hitbox, mining, Jade, drops are unchanged), but its blockstate
    // selects its piece of the formed engine model (rotated by the FORMED facing) instead of its normal cube model.
    // The pieces are not full cubes, so a formed block must stop hiding neighbour faces, stop blocking light and stop
    // darkening its neighbours' ambient occlusion — otherwise the model would be dark and neighbours would show holes.
    // All of these are per-state values that vanilla caches per BlockState.

    public static boolean isFormed(BlockState state) {
        return MultiblockFormation.isFormed(state);
    }

    /** @return null to fall back to the default occlusion shape */
    public static VoxelShape occlusionShapeOrNull(BlockState state) {
        return isFormed(state) ? Shapes.empty() : null;
    }

    /** @return -1 to fall back to the default light block value */
    public static int lightBlockOrDefault(BlockState state) {
        return isFormed(state) ? 0 : -1;
    }

    /** Ambient-occlusion contribution; 1.0 = does not darken neighbours (like air/glass). @return NaN for default */
    public static float shadeBrightnessOrNaN(BlockState state) {
        return isFormed(state) ? 1.0F : Float.NaN;
    }

    // ---------------------------------------------------------------- healing

    /** Formed parts random-tick so that a part whose controller vanished (e.g. while its chunk was unloaded) heals. */
    public static boolean isRandomlyTicking(BlockState state) {
        return isFormed(state);
    }

    public static void randomTick(BlockState state, ServerLevel level, BlockPos pos) {
        if (isFormed(state)
                && MultiblockFormation.findOwner(level, pos, state, null) instanceof MultiblockFormation.OwnerLookup.None) {
            level.setBlock(pos, state.setValue(MultiblockFormation.FORMED, FormedState.NONE), Block.UPDATE_ALL);
        }
    }
}
