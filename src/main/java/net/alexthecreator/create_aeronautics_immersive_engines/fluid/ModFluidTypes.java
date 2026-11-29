package net.alexthecreator.create_aeronautics_immersive_engines.fluid;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public class ModFluidTypes {
    public static final DeferredRegister<FluidType> FLUID_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, CreateAeronauticsImmersiveEngines.MOD_ID);

    /** Gasoline: density ≈ 0.74 g/mL (density in kg/m³ as NeoForge expects), thinner than water. */
    public static final Supplier<FluidType> GASOLINE = FLUID_TYPES.register("gasoline", () -> new FluidType(
            FluidType.Properties.create()
                    .descriptionId("fluid_type." + CreateAeronauticsImmersiveEngines.MOD_ID + ".gasoline")
                    .density(740)
                    .viscosity(600)
                    .canExtinguish(false)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)));

    public static void register(IEventBus eventBus) {
        FLUID_TYPES.register(eventBus);
    }
}
