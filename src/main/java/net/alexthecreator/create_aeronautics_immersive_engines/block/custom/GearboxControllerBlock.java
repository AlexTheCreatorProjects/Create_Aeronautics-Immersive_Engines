package net.alexthecreator.create_aeronautics_immersive_engines.block.custom;

import com.mojang.serialization.MapCodec;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.GearboxControllerBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.IEBlockEntities;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.gearbox.GearboxKind;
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
 * Controller of a gearbox multiblock (mechanical or advanced). Placed in the middle of a long side face; its front
 * points out of the gearbox, the box extends behind it. Right-click: form (unformed) or open the target-RPM GUI.
 * Removing or rotating a formed controller releases the structure. Same formed-appearance rules as the engine
 * controller.
 */
public class GearboxControllerBlock extends HorizontalFacingBlock implements EntityBlock {
    public static final MapCodec<GearboxControllerBlock> MECHANICAL_CODEC =
            simpleCodec(p -> new GearboxControllerBlock(p, GearboxKind.MECHANICAL));
    public static final MapCodec<GearboxControllerBlock> ADVANCED_CODEC =
            simpleCodec(p -> new GearboxControllerBlock(p, GearboxKind.ADVANCED));

    private final GearboxKind kind;

    public GearboxControllerBlock(Properties properties, GearboxKind kind) {
        super(properties);
        this.kind = kind;
        registerDefaultState(defaultBlockState().setValue(MultiblockFormation.FORMED, FormedState.NONE));
    }

    public GearboxKind kind() {
        return kind;
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return kind == GearboxKind.MECHANICAL ? MECHANICAL_CODEC : ADVANCED_CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(MultiblockFormation.FORMED);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GearboxControllerBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || type != IEBlockEntities.GEARBOX_CONTROLLER.get()) {
            return null;
        }
        return (lvl, pos, st, blockEntity) -> ((GearboxControllerBlockEntity) blockEntity).serverTick();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof GearboxControllerBlockEntity controller) {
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
                if (level.getBlockEntity(pos) instanceof GearboxControllerBlockEntity controller) {
                    controller.onUnformed();
                }
                // Use the OLD facing: that is the orientation the structure was formed with.
                IEMultiblocks.forController(this).ifPresent(def ->
                        MultiblockFormation.release(level, pos, state.getValue(FACING), def));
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
