package net.alexthecreator.create_aeronautics_immersive_engines.multiblock;

import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Supplier;

/**
 * One required position of a multiblock layout.
 *
 * @param offset controller-local offset {@code (right, up, back)}, see {@link StructureOrientation}
 * @param block  the required block (a supplier, because layouts are defined before registration completes)
 * @param rule   additional state requirement, evaluated with the controller's facing
 */
public record MultiblockMember(Vec3i offset, Supplier<? extends Block> block, StateRule rule) {

    @FunctionalInterface
    public interface StateRule {
        StateRule ANY = (state, controllerFacing) -> true;

        boolean test(BlockState state, Direction controllerFacing);
    }

    public MultiblockMember(int right, int up, int back, Supplier<? extends Block> block) {
        this(new Vec3i(right, up, back), block, StateRule.ANY);
    }

    public MultiblockMember(int right, int up, int back, Supplier<? extends Block> block, StateRule rule) {
        this(new Vec3i(right, up, back), block, rule);
    }

    public boolean matches(BlockState state, Direction controllerFacing) {
        return state.is(block.get()) && rule.test(state, controllerFacing);
    }
}
