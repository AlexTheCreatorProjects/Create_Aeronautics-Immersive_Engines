package net.alexthecreator.create_aeronautics_immersive_engines.compat.sable;

import com.mojang.serialization.MapCodec;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.FacingBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.IEBlockEntities;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.FormedState;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.IEMultiblocks;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.MultiblockFormation;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.DrivetrainBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.HighSpeedNetworkManager;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.NetworkTopology;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.propeller.PropellerMath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Gigantic Propeller Controller. FACING (any of six directions) is the rotor side; the high-speed input is the back
 * face. Placed like the large propeller (back against the clicked block). It sits in the centre of the back face of
 * the 3×3×3 housing ({@link IEMultiblocks#GIGANTIC_PROPELLER}). Right-click: form (unformed) or open the rotor GUI.
 * The drive port works formed or not; thrust needs the formed housing and a mounted rotor.
 */
public class GiganticPropellerControllerBlock extends FacingBlock implements EntityBlock, DrivetrainBlock {
    public static final MapCodec<GiganticPropellerControllerBlock> CODEC = simpleCodec(GiganticPropellerControllerBlock::new);

    public GiganticPropellerControllerBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(MultiblockFormation.FORMED, FormedState.NONE));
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

    /**
     * Inverted compared with other facing blocks (user request): the front points INTO the clicked block, so placing the
     * controller against the back of the casing cube faces it into the cube; sneak-place to face away instead.
     */
    @Override
    public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext context) {
        Direction clicked = context.getClickedFace();
        boolean sneaking = context.getPlayer() != null && context.getPlayer().isShiftKeyDown();
        return defaultBlockState().setValue(FACING, sneaking ? clicked : clicked.getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return MultiblockFormation.rotateFormed(super.rotate(state, rotation), rotation);
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GiganticPropellerBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (type != IEBlockEntities.GIGANTIC_PROPELLER.get()) {
            return null;
        }
        return level.isClientSide
                ? (lvl, pos, st, be) -> ((GiganticPropellerBlockEntity) be).clientTick()
                : (lvl, pos, st, be) -> ((GiganticPropellerBlockEntity) be).serverTick();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof GiganticPropellerBlockEntity controller) {
            if (controller.isFormed()) {
                player.openMenu(controller, pos);
            } else {
                controller.onUse(player);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public NetworkTopology.Component drivetrainComponent(BlockState state, BlockPos pos) {
        Direction port = state.getValue(FACING).getOpposite();
        return new NetworkTopology.Component(List.of(new NetworkTopology.Port(port, 0, 1.0)), PropellerMath.SAFE_RPM, pos);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!oldState.is(this) || oldState.getValue(FACING) != state.getValue(FACING)) {
            HighSpeedNetworkManager.onBlockChanged(level, pos);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        boolean removed = !newState.is(this);
        boolean rotated = !removed && newState.getValue(FACING) != state.getValue(FACING);
        if (!level.isClientSide && MultiblockFormation.isFormed(state) && (removed || rotated)) {
            if (level.getBlockEntity(pos) instanceof GiganticPropellerBlockEntity controller) {
                controller.onUnformed();
            }
            // Use the OLD facing: that is the orientation the structure was formed with.
            MultiblockFormation.release(level, pos, state.getValue(FACING), IEMultiblocks.GIGANTIC_PROPELLER);
        }
        // Sable assembly moves blocks with isMoving = true and clears the old block entity first (Clearable), so the
        // rotor is never duplicated; only a real removal drops it.
        if (removed && !movedByPiston && level.getBlockEntity(pos) instanceof GiganticPropellerBlockEntity controller) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), controller.takeRotorForDrop());
        }
        if (removed || rotated) {
            HighSpeedNetworkManager.onBlockChanged(level, pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
