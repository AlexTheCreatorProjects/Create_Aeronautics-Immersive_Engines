package net.alexthecreator.create_aeronautics_immersive_engines.compat.create;

import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.HighSpeedAxisBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.ModBlockEntities;
import net.alexthecreator.create_aeronautics_immersive_engines.network.DrivetrainBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.network.HighSpeedNetworkManager;
import net.alexthecreator.create_aeronautics_immersive_engines.network.NetworkTopology;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;

/**
 * High-Speed Converter block. FACING is the Create side (a Create shaft connects there, like on Create's motor); the
 * opposite face is the high-speed port. It is never a Create shaft on the high-speed side and never a high-speed part
 * on the Create side. Right-click (empty hand) cycles the reduction ratio and shows the current conversion.
 */
public class HighSpeedConverterBlock extends DirectionalKineticBlock implements IBE<HighSpeedConverterBlockEntity>, DrivetrainBlock {
    public static final String MSG_STATUS = "message." + CreateAeronauticsImmersiveEngines.MOD_ID + ".converter.status";

    public HighSpeedConverterBlock(Properties properties) {
        super(properties);
    }

    // ---------------------------------------------------------------- Create side

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(FACING).getAxis();
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face == state.getValue(FACING);
    }

    @Override
    public Class<HighSpeedConverterBlockEntity> getBlockEntityClass() {
        return HighSpeedConverterBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends HighSpeedConverterBlockEntity> getBlockEntityType() {
        return ModBlockEntities.HIGH_SPEED_CONVERTER.get();
    }

    // ---------------------------------------------------------------- high-speed side

    @Override
    public NetworkTopology.Component drivetrainComponent(BlockState state, BlockPos pos) {
        Direction port = state.getValue(FACING).getOpposite();
        return new NetworkTopology.Component(List.of(new NetworkTopology.Port(port, 0, 1.0)), HighSpeedAxisBlock.SAFE_RPM, pos);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
        super.onPlace(state, level, pos, oldState, isMoving);
        if (oldState != state) {
            HighSpeedNetworkManager.onBlockChanged(level, pos);
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (newState != state) {
            HighSpeedNetworkManager.onBlockChanged(level, pos);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof HighSpeedConverterBlockEntity converter) {
            if (!player.isShiftKeyDown()) {
                converter.cycleRatio();
            }
            player.displayClientMessage(Component.translatable(MSG_STATUS, converter.ratio(),
                    Math.round(converter.ieRpm()), converter.createRpm(), Math.round(converter.loadTorqueNm())), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
