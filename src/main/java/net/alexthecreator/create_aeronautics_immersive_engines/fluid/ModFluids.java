package net.alexthecreator.create_aeronautics_immersive_engines.fluid;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.block.ModBlocks;
import net.alexthecreator.create_aeronautics_immersive_engines.item.ModItems;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Gasoline fluid (source + flowing), with a world block and a bucket. Engines accept any fluid in the
 * {@code create_aeronautics_immersive_engines:gasoline} fluid tag, so other mods' gasoline can be added by data pack.
 */
public class ModFluids {
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, CreateAeronauticsImmersiveEngines.MOD_ID);

    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> GASOLINE =
            FLUIDS.register("gasoline", () -> new BaseFlowingFluid.Source(ModFluids.gasolineProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING_GASOLINE =
            FLUIDS.register("flowing_gasoline", () -> new BaseFlowingFluid.Flowing(ModFluids.gasolineProperties()));

    private static BaseFlowingFluid.Properties gasolineProperties() {
        return new BaseFlowingFluid.Properties(ModFluidTypes.GASOLINE, GASOLINE, FLOWING_GASOLINE)
                .bucket(ModItems.GASOLINE_BUCKET)
                .block(ModBlocks.GASOLINE);
    }

    public static void register(IEventBus eventBus) {
        FLUIDS.register(eventBus);
    }
}
