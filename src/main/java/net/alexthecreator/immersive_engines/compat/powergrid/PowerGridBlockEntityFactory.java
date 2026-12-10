package net.alexthecreator.immersive_engines.compat.powergrid;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import net.alexthecreator.immersive_engines.block.entity.EnginePortBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Factory for the block entities that implement Power Grid interfaces ({@link ElectricEnginePortBlockEntity},
 * {@link AlternatorBlockEntity}). A separate class on purpose: {@link PowerGridCompat} is loaded with or without Power
 * Grid, and verifying a method that returns a Power Grid-implementing class could load it (and its missing Power Grid
 * interfaces). This class is only loaded when {@link PowerGridCompat#isLoaded()} is true.
 */
final class PowerGridBlockEntityFactory {
    private PowerGridBlockEntityFactory() {
    }

    static EnginePortBlockEntity enginePort(BlockPos pos, BlockState state) {
        return new ElectricEnginePortBlockEntity(pos, state);
    }

    static SmartBlockEntity alternator(BlockPos pos, BlockState state) {
        return new AlternatorBlockEntity(pos, state);
    }
}
