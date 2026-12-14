package net.alexthecreator.immersive_engines.block.custom;

import com.mojang.serialization.MapCodec;
import net.alexthecreator.immersive_engines.multiblock.FormedShapes;
import net.alexthecreator.immersive_engines.multiblock.FormedState;
import net.alexthecreator.immersive_engines.multiblock.MultiblockFormation;
import net.alexthecreator.immersive_engines.multiblock.MultiblockParts;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A multiblock member that stays <b>itself</b> when its structure forms (Prerelease10.3; was the base of every member
 * before): it only gets a FORMED state (none or the structure facing). Used for members with their own function that a
 * generic {@link MultiblockPartBlock} cannot carry — the Engine Port (modes, Create pipes, Power Grid wires). Every
 * other member is replaced by a {@link MultiblockPartBlock} while formed.
 */
public class FormedMemberBlock extends Block {
    public static final MapCodec<FormedMemberBlock> CODEC = simpleCodec(FormedMemberBlock::new);

    public FormedMemberBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(MultiblockFormation.FORMED, FormedState.NONE));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(MultiblockFormation.FORMED);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return MultiblockFormation.rotateFormed(state, rotation);
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return MultiblockFormation.mirrorFormed(state, mirror);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!movedByPiston && isStructuralChange(state, newState)) {
            MultiblockParts.onRemove(state, level, pos, newState);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    /**
     * Whether a state change at a formed member must make its controller re-check the structure. Subclasses return
     * false for changes of purely functional properties that cannot affect validity (e.g. an Engine Port's mode or
     * redstone output level), so frequent updates do not trigger structure validation.
     */
    protected boolean isStructuralChange(BlockState oldState, BlockState newState) {
        return true;
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return MultiblockParts.isRandomlyTicking(state);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        MultiblockParts.randomTick(state, level, pos);
    }

    // Formed appearance: the blockstate model is this block's formed piece (see MultiblockParts).
    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        float value = MultiblockParts.shadeBrightnessOrNaN(state);
        return Float.isNaN(value) ? super.getShadeBrightness(state, level, pos) : value;
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        VoxelShape shape = MultiblockParts.occlusionShapeOrNull(state);
        return shape != null ? shape : super.getOcclusionShape(state, level, pos);
    }

    @Override
    protected int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
        int value = MultiblockParts.lightBlockOrDefault(state);
        return value >= 0 ? value : super.getLightBlock(state, level, pos);
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return MultiblockParts.isFormed(state) || super.propagatesSkylightDown(state, level, pos);
    }

    /** Formed hitbox (outline + collision) from data/<modid>/formed_shapes/<block>.json, see FormedShapes. */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = FormedShapes.shapeOrNull(state);
        return shape != null ? shape : super.getShape(state, level, pos, context);
    }
}
