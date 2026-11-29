package net.alexthecreator.create_aeronautics_immersive_engines.multiblock;

import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * One required position of a multiblock layout.
 *
 * @param offset          controller-local offset {@code (right, up, back)}, see {@link StructureOrientation}
 * @param block           the required block (a supplier, because layouts are defined before registration completes)
 * @param requiredFacing  if non-null, the block's HORIZONTAL_FACING must point this way relative to the engine
 */
public record MultiblockMember(Vec3i offset, Supplier<? extends Block> block, @Nullable RelativeFacing requiredFacing) {

    /** A horizontal direction expressed relative to the engine (the controller's front is FRONT). */
    public enum RelativeFacing {
        FRONT, BACK, LEFT, RIGHT;

        /** World direction for a controller facing {@code controllerFacing}. LEFT/RIGHT as seen by a player looking at the front. */
        public Direction resolve(Direction controllerFacing) {
            Direction viewersRight = controllerFacing.getOpposite().getClockWise();
            return switch (this) {
                case FRONT -> controllerFacing;
                case BACK -> controllerFacing.getOpposite();
                case RIGHT -> viewersRight;
                case LEFT -> viewersRight.getOpposite();
            };
        }
    }

    public MultiblockMember(int right, int up, int back, Supplier<? extends Block> block) {
        this(new Vec3i(right, up, back), block, null);
    }

    public MultiblockMember(int right, int up, int back, Supplier<? extends Block> block, RelativeFacing requiredFacing) {
        this(new Vec3i(right, up, back), block, requiredFacing);
    }

    public boolean matchesBlock(BlockState state) {
        return state.is(block.get());
    }

    /** True if no orientation is required, or the state faces the required world direction. */
    public boolean matchesOrientation(BlockState state, Direction controllerFacing) {
        if (requiredFacing == null) {
            return true;
        }
        return state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                && state.getValue(BlockStateProperties.HORIZONTAL_FACING) == requiredFacing.resolve(controllerFacing);
    }

    public boolean matches(BlockState state, Direction controllerFacing) {
        return matchesBlock(state) && matchesOrientation(state, controllerFacing);
    }
}
