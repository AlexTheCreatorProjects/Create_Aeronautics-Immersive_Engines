package net.alexthecreator.create_aeronautics_immersive_engines.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Engine Port block entity: holds no data and does not tick. It exists because Create's fluid pipes only connect to
 * (and pumps only push into) positions that have a block entity ({@code FluidPropagator.hasFluidCapability} in Create
 * 6.0.10); the port's fluid/energy handlers are still the block capabilities in {@link IECapabilities}.
 */
public class EnginePortBlockEntity extends BlockEntity {
    public EnginePortBlockEntity(BlockPos pos, BlockState state) {
        super(IEBlockEntities.ENGINE_PORT.get(), pos, state);
    }
}
