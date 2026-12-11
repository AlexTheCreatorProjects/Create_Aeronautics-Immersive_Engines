package net.alexthecreator.immersive_engines.block.entity;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.jetbrains.annotations.NotNull;

import java.util.function.Supplier;

/**
 * One side of the external cooling loop (Prerelease6): an <b>input</b> tank that only takes {@code inFluid} (filled by
 * pipes through a port) and an <b>output</b> tank that only gives {@code outFluid} (drained through a port), with
 * {@link #transfer} turning input into output 1 : 1. The engine uses Coolant → Hot Coolant, the Radiator Hot Coolant →
 * Coolant. The handlers are one-way on purpose: nothing can be pushed into an output or pulled out of an input.
 */
public class CoolantLoop {
    private final Supplier<? extends Fluid> outFluid;
    private final FluidTank input;
    private final FluidTank output;

    public CoolantLoop(int capacityMb, Supplier<? extends Fluid> inFluid, Supplier<? extends Fluid> outFluid, Runnable onChanged) {
        this.outFluid = outFluid;
        this.input = new FluidTank(capacityMb, stack -> stack.getFluid() == inFluid.get()) {
            @Override
            protected void onContentsChanged() {
                onChanged.run();
            }
        };
        this.output = new FluidTank(capacityMb, stack -> stack.getFluid() == outFluid.get()) {
            @Override
            protected void onContentsChanged() {
                onChanged.run();
            }
        };
    }

    /** Turns up to {@code amountMb} of input into output; limited by the input and the output room. Returns the amount. */
    public int transfer(int amountMb) {
        int moved = Math.min(amountMb, Math.min(input.getFluidAmount(), output.getCapacity() - output.getFluidAmount()));
        if (moved <= 0) {
            return 0;
        }
        input.drain(moved, IFluidHandler.FluidAction.EXECUTE);
        output.fill(new FluidStack(outFluid.get(), moved), IFluidHandler.FluidAction.EXECUTE);
        return moved;
    }

    public int inputMb() {
        return input.getFluidAmount();
    }

    public int outputMb() {
        return output.getFluidAmount();
    }

    public int capacityMb() {
        return input.getCapacity();
    }

    /** For the input port: fill only. */
    public IFluidHandler inputHandler() {
        return new OneWay(input, true);
    }

    /** For the output port: drain only. */
    public IFluidHandler outputHandler() {
        return new OneWay(output, false);
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.put("In", input.writeToNBT(registries, new CompoundTag()));
        tag.put("Out", output.writeToNBT(registries, new CompoundTag()));
        return tag;
    }

    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        input.readFromNBT(registries, tag.getCompound("In"));
        output.readFromNBT(registries, tag.getCompound("Out"));
    }

    private record OneWay(FluidTank tank, boolean fillOnly) implements IFluidHandler {
        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public @NotNull FluidStack getFluidInTank(int index) {
            return tank.getFluid();
        }

        @Override
        public int getTankCapacity(int index) {
            return tank.getCapacity();
        }

        @Override
        public boolean isFluidValid(int index, @NotNull FluidStack stack) {
            return fillOnly && tank.isFluidValid(stack);
        }

        @Override
        public int fill(@NotNull FluidStack resource, @NotNull FluidAction action) {
            return fillOnly ? tank.fill(resource, action) : 0;
        }

        @Override
        public @NotNull FluidStack drain(@NotNull FluidStack resource, @NotNull FluidAction action) {
            return fillOnly ? FluidStack.EMPTY : tank.drain(resource, action);
        }

        @Override
        public @NotNull FluidStack drain(int maxDrain, @NotNull FluidAction action) {
            return fillOnly ? FluidStack.EMPTY : tank.drain(maxDrain, action);
        }
    }
}
