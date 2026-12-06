package net.alexthecreator.create_aeronautics_immersive_engines.block.custom;

import com.mojang.serialization.MapCodec;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.FormedState;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.MultiblockFormation;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.MultiblockParts;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/**
 * Large Propeller Mount: what a High-Speed Large Propeller leaves behind when its blades break, and the hub carrier in
 * the centre of a Gigantic Propeller's front face. It carries {@link MultiblockFormation#FORMED} only so that breaking
 * it inside a formed gigantic housing unforms the housing at once (like the casings); its look never changes.
 */
public class LargePropellerMountBlock extends FacingBlock {
    public static final MapCodec<LargePropellerMountBlock> CODEC = simpleCodec(LargePropellerMountBlock::new);

    public LargePropellerMountBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(MultiblockFormation.FORMED, FormedState.NONE));
    }

    @Override
    protected MapCodec<? extends DirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(MultiblockFormation.FORMED);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        MultiblockParts.onRemove(state, level, pos, newState);
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // No mirror override: FacingBlock mirrors through rotate(), which turns FORMED with the same rotation as FACING.
    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return MultiblockFormation.rotateFormed(super.rotate(state, rotation), rotation);
    }
}
