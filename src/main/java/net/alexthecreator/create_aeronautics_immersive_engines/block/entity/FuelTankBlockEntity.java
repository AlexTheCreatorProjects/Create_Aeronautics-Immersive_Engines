package net.alexthecreator.create_aeronautics_immersive_engines.block.entity;

import net.alexthecreator.create_aeronautics_immersive_engines.util.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * Engine Fuel Tank storage. Exposed as a NeoForge fluid handler capability (pipes, buckets) and drained by the engine
 * controller while its multiblock is formed. Accepts only fluids in {@link ModTags.Fluids#GASOLINE}.
 * The fuel belongs to this block: it survives forming/unforming, but is lost if the tank block is broken.
 */
public class FuelTankBlockEntity extends BlockEntity {
    public static final int CAPACITY_MB = 8000;

    private final FluidTank tank = new FluidTank(CAPACITY_MB, FuelTankBlockEntity::isFuel) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };

    public FuelTankBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FUEL_TANK.get(), pos, state);
    }

    public static boolean isFuel(FluidStack stack) {
        return stack.is(ModTags.Fluids.GASOLINE);
    }

    public IFluidHandler fluidHandler() {
        return tank;
    }

    public int fuelAmountMb() {
        return isFuel(tank.getFluid()) ? tank.getFluidAmount() : 0;
    }

    /**
     * Drains fuel for combustion. If the stored fluid is no longer valid fuel (e.g. a data pack changed the tag), it is
     * left in place and nothing is burned; it can still be pumped out.
     */
    public int drainFuel(int amountMb, boolean simulate) {
        if (amountMb <= 0 || !isFuel(tank.getFluid())) {
            return 0;
        }
        return tank.drain(amountMb, simulate ? IFluidHandler.FluidAction.SIMULATE : IFluidHandler.FluidAction.EXECUTE).getAmount();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Tank", tank.writeToNBT(registries, new CompoundTag()));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        tank.readFromNBT(registries, tag.getCompound("Tank"));
    }
}
