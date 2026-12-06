package net.alexthecreator.create_aeronautics_immersive_engines.multiblock;

import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Supplier;

/**
 * One required position of a multiblock layout.
 *
 * @param offset          controller-local offset {@code (right, up, back)}, see {@link StructureOrientation}
 * @param block           the required block (a supplier, because layouts are defined before registration completes)
 * @param requiredFacing  if non-null, the block's HORIZONTAL_FACING must point this way relative to the engine
 * @param alternatives    other blocks also accepted at this position (e.g. an Engine Port instead of an Engine Casing)
 * @param piece           formed-model variant written to {@link MultiblockFormation#PIECE} on formation (for blocks that
 *                        have that property), so one block type can look different in different slots
 * @param formedAs        if non-null, the block this position is <b>replaced with</b> while formed (and replaced back with
 *                        {@code block} on release), for members that are blocks of another mod without a formed state —
 *                        e.g. Create's Andesite Casing becomes a Gearbox Casing. Validation accepts either block.
 */
public record MultiblockMember(Vec3i offset, Supplier<? extends Block> block, @Nullable RelativeFacing requiredFacing,
                               List<Supplier<? extends Block>> alternatives, int piece,
                               @Nullable Supplier<? extends Block> formedAs) {

    public MultiblockMember {
        alternatives = List.copyOf(alternatives);
        if (piece < 0 || piece > MultiblockFormation.MAX_PIECE) {
            throw new IllegalArgumentException("piece out of range: " + piece);
        }
    }

    /** The same member with another formed-model variant. */
    public MultiblockMember withPiece(int newPiece) {
        return new MultiblockMember(offset, block, requiredFacing, alternatives, newPiece, formedAs);
    }

    /** The same member, swapped to {@code formedBlock} while formed (see {@link #formedAs}). */
    public MultiblockMember withFormedAs(Supplier<? extends Block> formedBlock) {
        return new MultiblockMember(offset, block, requiredFacing, alternatives, piece, formedBlock);
    }

    /** A horizontal direction expressed relative to the engine (the controller's front is FRONT). */
    public enum RelativeFacing {
        FRONT, BACK, LEFT, RIGHT;

        /** World direction for a controller facing {@code controllerFacing}. LEFT/RIGHT as seen by a player looking at the front. */
        public Direction resolve(Direction controllerFacing) {
            return switch (this) {
                case FRONT -> controllerFacing;
                case BACK -> controllerFacing.getOpposite();
                // LEFT/RIGHT are only defined for horizontal controllers (getClockWise throws for UP/DOWN).
                case RIGHT -> controllerFacing.getOpposite().getClockWise();
                case LEFT -> controllerFacing.getOpposite().getCounterClockWise();
            };
        }
    }

    public MultiblockMember(int right, int up, int back, Supplier<? extends Block> block) {
        this(new Vec3i(right, up, back), block, null, List.of(), 0, null);
    }

    public MultiblockMember(int right, int up, int back, Supplier<? extends Block> block, RelativeFacing requiredFacing) {
        this(new Vec3i(right, up, back), block, requiredFacing, List.of(), 0, null);
    }

    /** A position that accepts {@code block} or one of {@code alternatives}. */
    @SafeVarargs
    public static MultiblockMember oneOf(int right, int up, int back, Supplier<? extends Block> block, Supplier<? extends Block>... alternatives) {
        return new MultiblockMember(new Vec3i(right, up, back), block, null, List.of(alternatives), 0, null);
    }

    public boolean accepts(Block candidate) {
        if (block.get() == candidate || (formedAs != null && formedAs.get() == candidate)) {
            return true;
        }
        for (Supplier<? extends Block> alternative : alternatives) {
            if (alternative.get() == candidate) {
                return true;
            }
        }
        return false;
    }

    public boolean matchesBlock(BlockState state) {
        return accepts(state.getBlock());
    }

    /** True if no orientation is required, or the state faces the required world direction. */
    public boolean matchesOrientation(BlockState state, Direction controllerFacing) {
        if (requiredFacing == null) {
            return true;
        }
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            return state.getValue(BlockStateProperties.HORIZONTAL_FACING) == requiredFacing.resolve(controllerFacing);
        }
        // Six-way blocks (e.g. the Large Propeller Mount in the gigantic propeller, which may face up).
        return state.hasProperty(BlockStateProperties.FACING)
                && state.getValue(BlockStateProperties.FACING) == requiredFacing.resolve(controllerFacing);
    }

    public boolean matches(BlockState state, Direction controllerFacing) {
        return matchesBlock(state) && matchesOrientation(state, controllerFacing);
    }
}
