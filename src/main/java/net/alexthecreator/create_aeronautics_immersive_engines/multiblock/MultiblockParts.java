package net.alexthecreator.create_aeronautics_immersive_engines.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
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
        if (level.isClientSide || !oldState.getValue(MultiblockFormation.FORMED)) {
            return;
        }
        if (newState.is(oldState.getBlock()) && !newState.getValue(MultiblockFormation.FORMED)) {
            return; // the framework itself is releasing this part
        }
        if (MultiblockFormation.findOwner(level, pos, oldState.getBlock(), null) instanceof MultiblockFormation.OwnerLookup.Found found) {
            found.controller().onMemberChanged(pos);
        }
    }

    // ---------------------------------------------------------------- formed appearance (IE-style transformation)
    //
    // A formed block stays a real block (collision, hitbox, mining, Jade, drops are unchanged) but is not drawn;
    // the controller's renderer draws the combined engine model instead. Because the block no longer looks solid,
    // it must also stop hiding neighbour faces and stop blocking light, otherwise the model would be unlit and
    // neighbouring blocks would show holes. All of these are per-state values that vanilla caches per BlockState.

    public static boolean isFormed(BlockState state) {
        return state.hasProperty(MultiblockFormation.FORMED) && state.getValue(MultiblockFormation.FORMED);
    }

    public static RenderShape renderShape(BlockState state) {
        return isFormed(state) ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }

    /** @return null to fall back to the default occlusion shape */
    public static VoxelShape occlusionShapeOrNull(BlockState state) {
        return isFormed(state) ? Shapes.empty() : null;
    }

    /** @return -1 to fall back to the default light block value */
    public static int lightBlockOrDefault(BlockState state) {
        return isFormed(state) ? 0 : -1;
    }

    // ---------------------------------------------------------------- healing

    /** Formed parts random-tick so that a part whose controller vanished (e.g. while its chunk was unloaded) heals. */
    public static boolean isRandomlyTicking(BlockState state) {
        return state.getValue(MultiblockFormation.FORMED);
    }

    public static void randomTick(BlockState state, ServerLevel level, BlockPos pos) {
        if (state.getValue(MultiblockFormation.FORMED)
                && MultiblockFormation.findOwner(level, pos, state.getBlock(), null) instanceof MultiblockFormation.OwnerLookup.None) {
            level.setBlock(pos, state.setValue(MultiblockFormation.FORMED, false), Block.UPDATE_ALL);
        }
    }
}
