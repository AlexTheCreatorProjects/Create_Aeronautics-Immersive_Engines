package net.alexthecreator.immersive_engines.block.custom;

import com.mojang.serialization.MapCodec;
import net.alexthecreator.immersive_engines.block.entity.IEBlockEntities;
import net.alexthecreator.immersive_engines.block.entity.RadiatorControllerBlockEntity;
import net.alexthecreator.immersive_engines.multiblock.FormedShapes;
import net.alexthecreator.immersive_engines.multiblock.FormedState;
import net.alexthecreator.immersive_engines.multiblock.IEMultiblocks;
import net.alexthecreator.immersive_engines.multiblock.MultiblockFormation;
import net.alexthecreator.immersive_engines.multiblock.MultiblockParts;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Radiator Controller (Prerelease6): the controller of the 3×3×3 {@link IEMultiblocks#RADIATOR}. Right-click forms the
 * structure; once formed, right-click reports the coolant levels. While formed it shows its cell of the split radiator
 * model, like the I4 controller.
 */
public class RadiatorControllerBlock extends HorizontalFacingBlock implements EntityBlock {
    public static final MapCodec<RadiatorControllerBlock> CODEC = simpleCodec(RadiatorControllerBlock::new);

    public RadiatorControllerBlock(Properties properties) {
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
        return new RadiatorControllerBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || type != IEBlockEntities.RADIATOR_CONTROLLER.get()) {
            return null;
        }
        return (lvl, pos, st, blockEntity) -> ((RadiatorControllerBlockEntity) blockEntity).serverTick();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (MultiblockFormation.isFormed(state)) {
            return InteractionResult.PASS; // formed: nothing to do (Create goggles show the status)
        }
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof RadiatorControllerBlockEntity controller) {
            controller.onUse(player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!level.isClientSide && MultiblockFormation.isFormed(state)) {
            boolean removed = !newState.is(this);
            boolean rotated = !removed && newState.getValue(FACING) != state.getValue(FACING);
            if (removed || rotated) {
                if (level.getBlockEntity(pos) instanceof RadiatorControllerBlockEntity controller) {
                    controller.onUnformed();
                }
                // Use the OLD facing: that is the orientation the structure was formed with.
                MultiblockFormation.release(level, pos, state.getValue(FACING), IEMultiblocks.RADIATOR);
                RadiatorControllerBlockEntity.resetPortLooks(level, pos, state.getValue(FACING));
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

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
