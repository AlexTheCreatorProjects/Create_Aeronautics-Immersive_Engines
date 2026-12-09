package net.alexthecreator.immersive_engines.block.entity;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Engine Port block entity: holds no data of its own. It exists because Create's fluid pipes only connect to (and
 * pumps only push into) positions that have a block entity ({@code FluidPropagator.hasFluidCapability} in Create
 * 6.0.10); the port's fluid/energy handlers are still the block capabilities in {@link IECapabilities}.
 *
 * <p>A Create {@link SmartBlockEntity} (Create is required) with no behaviours, so that with Create: Power Grid
 * installed the block entity type creates {@code compat/powergrid/ElectricEnginePortBlockEntity} instead, which adds
 * Power Grid's electric and thermal behaviours (wire terminals for the 12 V starter circuit). It only ticks then.
 */
public class EnginePortBlockEntity extends SmartBlockEntity {
    public EnginePortBlockEntity(BlockPos pos, BlockState state) {
        this(IEBlockEntities.ENGINE_PORT.get(), pos, state);
    }

    protected EnginePortBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }
}
