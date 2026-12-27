package net.alexthecreator.immersive_engines.block.custom;

import net.alexthecreator.immersive_engines.api.drivetrain.DrivetrainComponent;
import net.alexthecreator.immersive_engines.api.drivetrain.PortLayouts;
import com.mojang.serialization.MapCodec;
import net.alexthecreator.immersive_engines.simulation.drivetrain.NetworkTopology;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * High-Speed Shaft: a thin straight box along its AXIS. Connects only through its two end faces (opposite faces along
 * the axis), 1:1, massless and lossless. No speed limit (it cannot overspeed). No rotation animation by design.
 */
public class HighSpeedShaftBlock extends HighSpeedAxisBlock {
    public static final MapCodec<HighSpeedShaftBlock> CODEC = simpleCodec(HighSpeedShaftBlock::new);

    private static final VoxelShape SHAPE_X = Block.box(0, 5, 5, 16, 11, 11);
    private static final VoxelShape SHAPE_Y = Block.box(5, 0, 5, 11, 16, 11);
    private static final VoxelShape SHAPE_Z = Block.box(5, 5, 0, 11, 11, 16);

    public HighSpeedShaftBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<? extends RotatedPillarBlock> codec() {
        return CODEC;
    }

    @Override
    public DrivetrainComponent drivetrainComponent(BlockState state, BlockPos pos) {
        return new DrivetrainComponent(PortLayouts.axial(state.getValue(AXIS), 0, 0), NetworkTopology.NO_LIMIT, null);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(AXIS)) {
            case X -> SHAPE_X;
            case Y -> SHAPE_Y;
            case Z -> SHAPE_Z;
        };
    }
}
