package net.alexthecreator.create_aeronautics_immersive_engines.block.custom;

import com.mojang.serialization.MapCodec;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.IEBlockEntities;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.FormedState;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.IEMultiblocks;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.MultiblockFormation;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.MultiblockParts;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.FormedRenderHook;
import net.minecraft.world.level.block.RenderShape;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.FormedShapes;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Engine controller: anchor and interaction point of an engine multiblock. Right-click attempts to form the structure
 * (or reports its status). Removing or rotating a formed controller releases the structure.
 */
public class EngineControllerBlock extends HorizontalFacingBlock implements EntityBlock {
    public static final MapCodec<EngineControllerBlock> CODEC = simpleCodec(EngineControllerBlock::new);

    public EngineControllerBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(MultiblockFormation.FORMED, FormedState.NONE));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(MultiblockFormation.FORMED);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EngineControllerBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (type != IEBlockEntities.ENGINE_CONTROLLER.get()) {
            return null;
        }
        if (level.isClientSide) {
            // Client: only advances the animation crank angle from synced RPM; no simulation.
            return (lvl, pos, st, blockEntity) -> ((EngineControllerBlockEntity) blockEntity).clientTick();
        }
        return (lvl, pos, st, blockEntity) -> ((EngineControllerBlockEntity) blockEntity).serverTick();
    }

    /** Unformed: right-click tries to form the structure. Formed: right-click opens the engine GUI. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof EngineControllerBlockEntity controller) {
            if (controller.isFormed()) {
                player.openMenu(controller, pos);
            } else {
                controller.onUse(player);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!level.isClientSide && MultiblockFormation.isFormed(state)) {
            boolean removed = !newState.is(this);
            boolean rotated = !removed && newState.getValue(FACING) != state.getValue(FACING);
            if (removed || rotated) {
                if (level.getBlockEntity(pos) instanceof EngineControllerBlockEntity controller) {
                    controller.onUnformed();
                }
                // Use the OLD facing: that is the orientation the structure was formed with.
                IEMultiblocks.forController(this).ifPresent(def ->
                        MultiblockFormation.release(level, pos, state.getValue(FACING), def));
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // Formed appearance: the blockstate model is this block's piece of the formed engine (see MultiblockParts).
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

    /** Stage 10 prototype: may hide the formed chunk geometry (see FormedRenderHook); default unchanged. */
    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return FormedRenderHook.renderShape(state, super.getRenderShape(state));
    }

    /** Formed hitbox (outline + collision) from data/<modid>/formed_shapes/<block>.json, see FormedShapes. */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = FormedShapes.shapeOrNull(state);
        return shape != null ? shape : super.getShape(state, level, pos, context);
    }
}
