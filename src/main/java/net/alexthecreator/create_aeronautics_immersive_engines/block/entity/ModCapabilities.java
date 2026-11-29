package net.alexthecreator.create_aeronautics_immersive_engines.block.entity;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/**
 * NeoForge capabilities exposed by this mod (common side):
 * <ul>
 *   <li>FE input ({@code Capabilities.EnergyStorage.BLOCK}) on the engine controller, all sides — feeds the electric
 *       starter; insert-only.</li>
 *   <li>Fluid handler ({@code Capabilities.FluidHandler.BLOCK}) on the Engine Fuel Tank, all sides — gasoline only.</li>
 * </ul>
 */
@EventBusSubscriber(modid = CreateAeronauticsImmersiveEngines.MOD_ID)
public final class ModCapabilities {
    private ModCapabilities() {
    }

    @SubscribeEvent
    public static void register(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ModBlockEntities.ENGINE_CONTROLLER.get(),
                (controller, side) -> controller.energyStorage());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ModBlockEntities.FUEL_TANK.get(),
                (tank, side) -> tank.fluidHandler());
    }
}
