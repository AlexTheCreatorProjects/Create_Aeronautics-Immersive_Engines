package net.alexthecreator.immersive_engines.fluid;

import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.IEBlocks;
import net.alexthecreator.immersive_engines.item.IEItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The mod's fluids: coolant and hot coolant (source + flowing, world block, bucket). Since Prerelease11.4 there is no own
 * gasoline or diesel: engines burn other mods' fuels through the common fluid tags (see {@code IEFluidTagProvider}).
 */
public class IEFluids {
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, ImmersiveEngines.MOD_ID);

    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> COOLANT =
            FLUIDS.register("coolant", () -> new BaseFlowingFluid.Source(IEFluids.coolantProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_COOLANT =
            FLUIDS.register("flowing_coolant", () -> new BaseFlowingFluid.Flowing(IEFluids.coolantProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> HOT_COOLANT =
            FLUIDS.register("hot_coolant", () -> new BaseFlowingFluid.Source(IEFluids.hotCoolantProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_HOT_COOLANT =
            FLUIDS.register("flowing_hot_coolant", () -> new BaseFlowingFluid.Flowing(IEFluids.hotCoolantProperties()));

    private static BaseFlowingFluid.Properties coolantProperties() {
        return new BaseFlowingFluid.Properties(IEFluidTypes.COOLANT, COOLANT, FLOWING_COOLANT)
                .bucket(IEItems.COOLANT_BUCKET)
                .block(IEBlocks.COOLANT);
    }

    private static BaseFlowingFluid.Properties hotCoolantProperties() {
        return new BaseFlowingFluid.Properties(IEFluidTypes.HOT_COOLANT, HOT_COOLANT, FLOWING_HOT_COOLANT)
                .bucket(IEItems.HOT_COOLANT_BUCKET)
                .block(IEBlocks.HOT_COOLANT);
    }

    public static void register(IEventBus eventBus) {
        FLUIDS.register(eventBus);
    }
}
