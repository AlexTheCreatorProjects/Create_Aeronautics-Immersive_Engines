package net.alexthecreator.create_aeronautics_immersive_engines.block.custom;

import com.mojang.serialization.MapCodec;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.DrivetrainBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.HighSpeedNetworkManager;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.NetworkTopology;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.PortLayouts;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * High-Speed Gearbox: like Create's gearbox, a pure power router. Connects on all six faces, one rigid part, 1:1 on
 * every face (no speed change; rotation direction is not modelled in this mod). Safe limit {@link HighSpeedAxisBlock#SAFE_RPM}.
 */
public class HighSpeedGearboxBlock extends Block implements DrivetrainBlock {
    public static final MapCodec<HighSpeedGearboxBlock> CODEC = simpleCodec(HighSpeedGearboxBlock::new);

    public HighSpeedGearboxBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    public NetworkTopology.Component drivetrainComponent(BlockState state, BlockPos pos) {
        return new NetworkTopology.Component(PortLayouts.allSides(), HighSpeedAxisBlock.SAFE_RPM, null);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (oldState != state) {
            HighSpeedNetworkManager.onBlockChanged(level, pos);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (newState != state) {
            HighSpeedNetworkManager.onBlockChanged(level, pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
