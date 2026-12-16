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
 * Gasoline fluid (source + flowing), with a world block and a bucket. Engines accept any fluid in the
 * {@code immersive_engines:gasoline} fluid tag, so other mods' gasoline can be added by data pack.
 */
public class IEFluids {
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, ImmersiveEngines.MOD_ID);

    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> GASOLINE =
            FLUIDS.register("gasoline", () -> new BaseFlowingFluid.Source(IEFluids.gasolineProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_GASOLINE =
            FLUIDS.register("flowing_gasoline", () -> new BaseFlowingFluid.Flowing(IEFluids.gasolineProperties()));

    private static BaseFlowingFluid.Properties gasolineProperties() {
        return new BaseFlowingFluid.Properties(IEFluidTypes.GASOLINE, GASOLINE, FLOWING_GASOLINE)
                .bucket(IEItems.GASOLINE_BUCKET)
                .block(IEBlocks.GASOLINE);
    }

    /** Diesel (Prerelease11), burned by diesel engines (tag {@code immersive_engines:diesel}). */
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> DIESEL =
            FLUIDS.register("diesel", () -> new BaseFlowingFluid.Source(IEFluids.dieselProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_DIESEL =
            FLUIDS.register("flowing_diesel", () -> new BaseFlowingFluid.Flowing(IEFluids.dieselProperties()));

    private static BaseFlowingFluid.Properties dieselProperties() {
        return new BaseFlowingFluid.Properties(IEFluidTypes.DIESEL, DIESEL, FLOWING_DIESEL)
                .bucket(IEItems.DIESEL_BUCKET)
                .block(IEBlocks.DIESEL);
    }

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
