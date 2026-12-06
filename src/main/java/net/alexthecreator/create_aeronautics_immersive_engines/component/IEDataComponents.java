package net.alexthecreator.create_aeronautics_immersive_engines.component;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

/** Item data components of this mod. */
public final class IEDataComponents {
    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, CreateAeronauticsImmersiveEngines.MOD_ID);

    /**
     * An engine controller's saved engine (condition, oil, telemetry, starter charge) carried by the dropped controller
     * item, so breaking and replacing the controller does not give a fresh engine. Same layout as the block entity's
     * NBT ("Energy", "Engine", "Telemetry"); written by {@code EngineControllerBlockEntity#collectImplicitComponents}.
     */
    public static final Supplier<DataComponentType<CustomData>> ENGINE_STATE = DATA_COMPONENTS.register("engine_state",
            () -> DataComponentType.<CustomData>builder().persistent(CustomData.CODEC).networkSynchronized(CustomData.STREAM_CODEC).build());

    private IEDataComponents() {
    }

    public static void register(IEventBus eventBus) {
        DATA_COMPONENTS.register(eventBus);
    }
}
