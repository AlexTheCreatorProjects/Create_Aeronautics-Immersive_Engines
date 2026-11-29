package net.alexthecreator.create_aeronautics_immersive_engines.block.custom;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * CREATIVE / TESTING block: an infinite FE source. Every tick it pushes up to {@link #FE_PER_TICK} into each adjacent
 * block that exposes the NeoForge energy capability (e.g. the engine controller). Uses scheduled block ticks, so it
 * needs no block entity; the tick is re-scheduled each time and saved with the chunk.
 */
public class CreativeEnergySourceBlock extends Block {
    public static final MapCodec<CreativeEnergySourceBlock> CODEC = simpleCodec(CreativeEnergySourceBlock::new);
    public static final int FE_PER_TICK = 1_000;

    public CreativeEnergySourceBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!level.isClientSide && !oldState.is(this)) {
            level.scheduleTick(pos, this, 1);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        for (Direction direction : Direction.values()) {
            BlockPos target = pos.relative(direction);
            if (!level.isLoaded(target)) {
                continue;
            }
            IEnergyStorage storage = level.getCapability(Capabilities.EnergyStorage.BLOCK, target, direction.getOpposite());
            if (storage != null && storage.canReceive()) {
                storage.receiveEnergy(FE_PER_TICK, false);
            }
        }
        level.scheduleTick(pos, this, 1);
    }
}
