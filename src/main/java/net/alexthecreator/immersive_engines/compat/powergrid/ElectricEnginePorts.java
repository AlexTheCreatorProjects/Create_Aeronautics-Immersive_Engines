package net.alexthecreator.immersive_engines.compat.powergrid;

import net.alexthecreator.immersive_engines.block.entity.EnginePortBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Factory for {@link ElectricEnginePortBlockEntity}. A separate class on purpose: {@link PowerGridCompat} is loaded with
 * or without Power Grid, and verifying a method that returns the Power Grid-implementing class could load it (and its
 * missing Power Grid interfaces). This class is only loaded when {@link PowerGridCompat#isLoaded()} is true.
 */
final class ElectricEnginePorts {
    private ElectricEnginePorts() {
    }

    static EnginePortBlockEntity create(BlockPos pos, BlockState state) {
        return new ElectricEnginePortBlockEntity(pos, state);
    }
}
