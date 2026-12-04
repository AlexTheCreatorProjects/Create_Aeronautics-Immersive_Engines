package net.alexthecreator.create_aeronautics_immersive_engines.compat.create;

import com.simibubi.create.AllShapes;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.HighSpeedAxisBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.IEBlockEntities;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.DrivetrainBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.HighSpeedNetworkManager;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.NetworkTopology;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/**
 * High-Speed Converter block. FACING is the Create side (a Create shaft connects there, like on Create's motor); the
 * opposite face is the high-speed port. It is never a Create shaft on the high-speed side and never a high-speed part
 * on the Create side. Status (connected / tripped) is read with the Drivetrain Analyzer; the Create rotation direction
 * is set with Create's value box on the converter's sides.
 */
public class HighSpeedConverterBlock extends DirectionalKineticBlock implements IBE<HighSpeedConverterBlockEntity>, DrivetrainBlock {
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
        return IEBlockEntities.HIGH_SPEED_CONVERTER.get();
    }

    /** Same 12 px body as the model (open toward the Create side), like Create's motor; a full-cube shape made the
     * block count as solid for lighting, so the rotating half shaft rendered inside it was black. */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return AllShapes.CASING_12PX.get(state.getValue(FACING));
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
}
