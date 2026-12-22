package net.alexthecreator.immersive_engines.block.custom;

import com.mojang.serialization.MapCodec;
import net.alexthecreator.immersive_engines.block.entity.MultiblockPartBlockEntity;
import net.alexthecreator.immersive_engines.multiblock.MultiblockController;
import net.alexthecreator.immersive_engines.multiblock.MultiblockFormation;
import net.alexthecreator.immersive_engines.multiblock.PartShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Multiblock Part (Prerelease10.3, Immersive Engineering style): what every member of a formed multiblock becomes,
 * except the controller and blocks that keep their own function ({@link FormedMemberBlock}, the Engine Port).
 * One block for all multiblocks; its {@link MultiblockPartBlockEntity} stores the multiblock and the offset from the
 * controller, the blockstate only the structure facing. Everything else comes from there:
 * <ul>
 *   <li>look: its cell of the multiblock's split model, or its original block's model (client, model data);</li>
 *   <li>hitbox: {@link PartShapes} (hand-written per multiblock);</li>
 *   <li>mining speed, harvest tool, drops and pick-block: those of the original block;</li>
 *   <li>clicks and fluid capability: the controller ({@link MultiblockController});</li>
 *   <li>breaking or replacing it (not moving it) disassembles the whole structure: every other part turns back into
 *       the block of the structure file, this one drops its original block.</li>
 * </ul>
 * Parts never occlude, never block light and do not darken neighbours' ambient occlusion (their shapes vary per
 * position, and vanilla caches those per blockstate). Pistons cannot move them.
 */
public class MultiblockPartBlock extends Block implements EntityBlock {
    public static final MapCodec<MultiblockPartBlock> CODEC = simpleCodec(MultiblockPartBlock::new);
    /** The structure facing (= controller facing; UP/DOWN only for vertical-capable multiblocks). */
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    /**
     * Prerelease12.6: the part replaced a Create Andesite Casing (gearbox walls). Only these join Andesite Casings with
     * connected textures; Create's casing connectivity sees only the blockstate, so engine parts would join them too.
     */
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty ANDESITE =
            net.minecraft.world.level.block.state.properties.BooleanProperty.create("andesite");

    public MultiblockPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ANDESITE, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ANDESITE);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MultiblockPartBlockEntity(pos, state);
    }

    @Nullable
    private static MultiblockPartBlockEntity part(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof MultiblockPartBlockEntity part ? part : null;
    }

    @Nullable
    private static BlockState original(BlockGetter level, BlockPos pos) {
        MultiblockPartBlockEntity part = part(level, pos);
        return part == null ? null : part.originalState();
    }

    // ---------------------------------------------------------------- orientation

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    // ---------------------------------------------------------------- structure

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        // Moving (Sable ship assembly, contraptions) copies the whole structure: never disassemble then.
        if (!level.isClientSide && !movedByPiston && !newState.is(this)) {
            MultiblockPartBlockEntity part = part(level, pos);
            MultiblockController controller = part == null ? null : part.controller();
            if (controller != null) {
                controller.onMemberChanged(pos); // the structure is incomplete now → the controller disassembles it
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    /** A part whose controller is gone or no longer owns it (e.g. it was unloaded during a disassembly) heals itself. */
    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        MultiblockFormation.healOrphanedPart(level, pos);
    }

    // ---------------------------------------------------------------- interaction

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        MultiblockPartBlockEntity part = part(level, pos);
        MultiblockController controller = part == null ? null : controllerForUse(level, part);
        BlockState original = part == null ? null : part.originalState();
        if (controller == null || original == null) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        return controller.useItemOnPart(part.offset(), original, stack, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        MultiblockPartBlockEntity part = part(level, pos);
        MultiblockController controller = part == null ? null : controllerForUse(level, part);
        BlockState original = part == null ? null : part.originalState();
        if (controller == null || original == null) {
            return InteractionResult.PASS;
        }
        return controller.useWithoutItemOnPart(part.offset(), original, player, hit);
    }

    /** On the client the controller's FORMED state is synced, so the same lookup works there (for sided results). */
    @Nullable
    private static MultiblockController controllerForUse(Level level, MultiblockPartBlockEntity part) {
        return part.controller();
    }

    // ---------------------------------------------------------------- original block: mining, drops, pick block

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        BlockState original = original(level, pos);
        return original != null ? original.getDestroyProgress(player, level, pos) : super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    public boolean canHarvestBlock(BlockState state, BlockGetter level, BlockPos pos, Player player) {
        BlockState original = original(level, pos);
        return original != null ? original.canHarvestBlock(level, pos, player) : super.canHarvestBlock(state, level, pos, player);
    }

    /** Drops what the original block would drop (its own loot table, same tool and context). */
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        BlockEntity be = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        BlockState original = be instanceof MultiblockPartBlockEntity part ? part.originalState() : null;
        if (original == null) {
            return List.of();
        }
        return original.getDrops(params.withParameter(LootContextParams.BLOCK_STATE, original)
                .withOptionalParameter(LootContextParams.BLOCK_ENTITY, null));
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        BlockState original = original(level, pos);
        return original != null ? original.getCloneItemStack(target, level, pos, player) : ItemStack.EMPTY;
    }

    // ---------------------------------------------------------------- shape, light

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        MultiblockPartBlockEntity part = part(level, pos);
        if (part == null || part.definition() == null) {
            return Shapes.block();
        }
        return PartShapes.shape(part.definition(), part.offset(), part.facing());
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0F;
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return Shapes.empty();
    }

    @Override
    protected int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
        return 0;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }
}
