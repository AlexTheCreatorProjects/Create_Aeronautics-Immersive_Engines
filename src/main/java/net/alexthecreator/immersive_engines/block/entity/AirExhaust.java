package net.alexthecreator.immersive_engines.block.entity;

import net.alexthecreator.immersive_engines.util.IETags;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.jetbrains.annotations.NotNull;

/**
 * Optional air intake and exhaust of an engine (Prerelease12.7), for mods that have such fluids (e.g. Create: The
 * Factory Must Grow). Air In ports fill a small air buffer the engine draws from while burning fuel; the exhaust it
 * makes goes into a small buffer Exhaust Out ports drain (overflow is vented, so nothing ever chokes the engine).
 */
public class AirExhaust {
    public static final int AIR_CAPACITY_MB = 4_000;
    public static final int EXHAUST_CAPACITY_MB = 8_000;

    private final FluidTank air;
    private final FluidTank exhaust = new FluidTank(EXHAUST_CAPACITY_MB);
    private final Runnable onChanged;
    private double airDebtMb;
    private double exhaustCarryMb;
    private double lastAirFraction;

    public AirExhaust(Runnable onChanged) {
        this.onChanged = onChanged;
        this.air = new FluidTank(AIR_CAPACITY_MB, stack -> stack.is(IETags.Fluids.INTAKE_AIR));
    }

    /**
     * Takes {@code demandMb} of air (fractions carried over) and returns the share that was there, 0..1. Without any
     * air in the buffer this is 0, so engines without an air supply simply run as before.
     */
    public double takeAir(double demandMb) {
        if (!(demandMb > 0)) {
            return lastAirFraction;
        }
        airDebtMb += demandMb;
        int whole = (int) Math.floor(airDebtMb);
        if (whole <= 0) {
            return lastAirFraction;
        }
        airDebtMb -= whole;
        int drained = air.drain(whole, IFluidHandler.FluidAction.EXECUTE).getAmount();
        if (drained > 0) {
            onChanged.run();
        }
        lastAirFraction = drained / (double) whole;
        return lastAirFraction;
    }

    /** Adds exhaust (first fluid of #immersive_engines:exhaust; nothing if no mod has one). Overflow is vented. */
    public void emitExhaust(double mb) {
        if (!(mb > 0)) {
            return;
        }
        exhaustCarryMb += mb;
        int whole = (int) Math.floor(exhaustCarryMb);
        if (whole <= 0) {
            return;
        }
        exhaustCarryMb -= whole;
        Fluid fluid = exhaust.isEmpty() ? IETags.Fluids.first(IETags.Fluids.EXHAUST) : exhaust.getFluid().getFluid();
        if (fluid == null) {
            return;
        }
        if (exhaust.fill(new FluidStack(fluid, whole), IFluidHandler.FluidAction.EXECUTE) > 0) {
            onChanged.run();
        }
    }

    public IFluidHandler airInputHandler() {
        return new IFluidHandler() {
            @Override
            public int getTanks() {
                return 1;
            }

            @Override
            public @NotNull FluidStack getFluidInTank(int tank) {
                return air.getFluid();
            }

            @Override
            public int getTankCapacity(int tank) {
                return AIR_CAPACITY_MB;
            }

            @Override
            public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
                return air.isFluidValid(stack);
            }

            @Override
            public int fill(FluidStack resource, FluidAction action) {
                int filled = air.fill(resource, action);
                if (filled > 0 && action.execute()) {
                    onChanged.run();
                }
                return filled;
            }

            @Override
            public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
                return FluidStack.EMPTY;
            }

            @Override
            public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
                return FluidStack.EMPTY;
            }
        };
    }

    public IFluidHandler exhaustOutputHandler() {
        return new IFluidHandler() {
            @Override
            public int getTanks() {
                return 1;
            }

            @Override
            public @NotNull FluidStack getFluidInTank(int tank) {
                return exhaust.getFluid();
            }

            @Override
            public int getTankCapacity(int tank) {
                return EXHAUST_CAPACITY_MB;
            }

            @Override
            public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
                return false;
            }

            @Override
            public int fill(FluidStack resource, FluidAction action) {
                return 0;
            }

            @Override
            public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
                FluidStack drained = exhaust.drain(resource, action);
                if (!drained.isEmpty() && action.execute()) {
                    onChanged.run();
                }
                return drained;
            }

            @Override
            public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
                FluidStack drained = exhaust.drain(maxDrain, action);
                if (!drained.isEmpty() && action.execute()) {
                    onChanged.run();
                }
                return drained;
            }
        };
    }

    public int airMb() {
        return air.getFluidAmount();
    }

    public int exhaustMb() {
        return exhaust.getFluidAmount();
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.put("Air", air.writeToNBT(registries, new CompoundTag()));
        tag.put("Exhaust", exhaust.writeToNBT(registries, new CompoundTag()));
        return tag;
    }

    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        air.readFromNBT(registries, tag.getCompound("Air"));
        exhaust.readFromNBT(registries, tag.getCompound("Exhaust"));
    }
}
