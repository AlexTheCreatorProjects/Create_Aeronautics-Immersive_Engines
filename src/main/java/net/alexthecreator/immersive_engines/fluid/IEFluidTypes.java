package net.alexthecreator.immersive_engines.fluid;

import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

/**
 * Fluid type registrations (coolant, hot coolant): density, temperature, sounds. Their tint is set client-side in {@code IEClientEvents}.
 */
public class IEFluidTypes {
    public static final DeferredRegister<FluidType> FLUID_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, ImmersiveEngines.MOD_ID);

    /** Coolant: water-glycol-like, cold side of the external cooling loop. */
    public static final Supplier<FluidType> COOLANT = FLUID_TYPES.register("coolant", () -> new FluidType(
            FluidType.Properties.create()
                    .descriptionId("fluid_type." + ImmersiveEngines.MOD_ID + ".coolant")
                    .density(1070)
                    .viscosity(1400)
                    .temperature(303)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)));

    /** Hot Coolant: the same coolant after it took up an engine's heat (≈ 90 °C); a Radiator cools it back. */
    public static final Supplier<FluidType> HOT_COOLANT = FLUID_TYPES.register("hot_coolant", () -> new FluidType(
            FluidType.Properties.create()
                    .descriptionId("fluid_type." + ImmersiveEngines.MOD_ID + ".hot_coolant")
                    .density(1040)
                    .viscosity(900)
                    .temperature(363)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)));

    public static void register(IEventBus eventBus) {
        FLUID_TYPES.register(eventBus);
    }
}
