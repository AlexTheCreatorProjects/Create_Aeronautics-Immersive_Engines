package net.alexthecreator.create_aeronautics_immersive_engines.block.custom;

import com.mojang.serialization.MapCodec;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.FormedState;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.MultiblockFormation;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.MultiblockParts;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.FormedRenderHook;
import net.minecraft.world.level.block.RenderShape;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.FormedShapes;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A plain (non-oriented) multiblock member block with a FORMED state (none or the engine facing). */
public class MultiblockPartBlock extends Block {
    public static final MapCodec<MultiblockPartBlock> CODEC = simpleCodec(MultiblockPartBlock::new);

    public MultiblockPartBlock(Properties properties) {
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
        if (isStructuralChange(state, newState)) {
            MultiblockParts.onRemove(state, level, pos, newState);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    /**
     * Whether a state change at a formed part must make its controller re-check the structure. Subclasses return false
     * for changes of purely functional properties that cannot affect validity (e.g. an Engine Port's mode or redstone
     * output level), so frequent updates do not trigger structure validation.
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

    /**
     * Whether a formed state switches to the IE-style formed appearance (no occlusion, no light blocking). Blocks that
     * stay an ordinary full cube while formed (Gearbox Casing) return false.
     */
    protected boolean usesFormedAppearance() {
        return true;
    }

    // Formed appearance: the blockstate model is this block's piece of the formed engine (see MultiblockParts).
    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        float value = usesFormedAppearance() ? MultiblockParts.shadeBrightnessOrNaN(state) : Float.NaN;
        return Float.isNaN(value) ? super.getShadeBrightness(state, level, pos) : value;
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        VoxelShape shape = usesFormedAppearance() ? MultiblockParts.occlusionShapeOrNull(state) : null;
        return shape != null ? shape : super.getOcclusionShape(state, level, pos);
    }

    @Override
    protected int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
        int value = usesFormedAppearance() ? MultiblockParts.lightBlockOrDefault(state) : -1;
        return value >= 0 ? value : super.getLightBlock(state, level, pos);
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return (usesFormedAppearance() && MultiblockParts.isFormed(state)) || super.propagatesSkylightDown(state, level, pos);
    }

    /** Stage 10 prototype: may hide the formed chunk geometry (see FormedRenderHook); default unchanged. */
    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return FormedRenderHook.renderShape(state, super.getRenderShape(state));
    }

    /** Formed hitbox (outline + collision) from data/<modid>/formed_shapes/<block>.json, see FormedShapes. */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = usesFormedAppearance() ? FormedShapes.shapeOrNull(state) : null;
        return shape != null ? shape : super.getShape(state, level, pos, context);
    }
}
