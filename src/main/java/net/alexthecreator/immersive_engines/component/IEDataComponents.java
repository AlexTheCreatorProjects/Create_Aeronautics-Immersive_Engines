package net.alexthecreator.immersive_engines.component;

import com.mojang.serialization.Codec;
import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

/** Item data components of this mod. */
public final class IEDataComponents {
    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, ImmersiveEngines.MOD_ID);

    /**
     * An engine controller's saved engine (condition, oil, telemetry, starter charge) carried by the dropped controller
     * item, so breaking and replacing the controller does not give a fresh engine. Same layout as the block entity's
     * NBT ("Energy", "Engine", "Telemetry"); written by {@code EngineControllerBlockEntity#collectImplicitComponents}.
     */
    public static final Supplier<DataComponentType<CustomData>> ENGINE_STATE = DATA_COMPONENTS.register("engine_state",
            () -> DataComponentType.<CustomData>builder().persistent(CustomData.CODEC).networkSynchronized(CustomData.STREAM_CODEC).build());

    /**
     * Blade fatigue of a dropped High-Speed Large Propeller (0 = new, {@code PropellerMath.FATIGUE_LIMIT} = broken), so
     * breaking and replacing the propeller does not give new blades. Absent on a new propeller. Written by
     * {@code HighSpeedLargePropellerBlockEntity#collectImplicitComponents}, copied by the loot table.
     */
    public static final Supplier<DataComponentType<Double>> BLADE_FATIGUE = DATA_COMPONENTS.register("blade_fatigue",
            () -> DataComponentType.<Double>builder().persistent(Codec.DOUBLE).networkSynchronized(ByteBufCodecs.DOUBLE).build());

    private IEDataComponents() {
    }

    public static void register(IEventBus eventBus) {
        DATA_COMPONENTS.register(eventBus);
    }
}
