package net.alexthecreator.create_aeronautics_immersive_engines.block.entity;

import net.alexthecreator.create_aeronautics_immersive_engines.compat.computercraft.ComputerCraftCompat;
import net.neoforged.fml.ModList;
import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.block.IEBlocks;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.EnginePortBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.EnginePortMode;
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
 *   <li>Engine Port, all sides, only while its engine is formed: FUEL_INPUT mode → the engine's fuel tank handler;
 *       ENERGY_INPUT mode → the controller's starter buffer. The port invalidates its capability cache whenever its
 *       mode or formed state changes.</li>
 * </ul>
 */
@EventBusSubscriber(modid = CreateAeronauticsImmersiveEngines.MOD_ID)
public final class IECapabilities {
    private IECapabilities() {
    }

    @SubscribeEvent
    public static void register(RegisterCapabilitiesEvent event) {
        // Optional ComputerCraft peripherals: CC classes are only loaded when CC is present.
        if (ModList.get().isLoaded(ComputerCraftCompat.MOD_ID)) {
            ComputerCraftCompat.registerCapabilities(event);
        }
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, IEBlockEntities.ENGINE_CONTROLLER.get(),
                (controller, side) -> controller.energyStorage());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, IEBlockEntities.FUEL_TANK.get(),
                (tank, side) -> tank.fluidHandler());
        event.registerBlock(Capabilities.FluidHandler.BLOCK, (level, pos, state, be, side) -> {
            if (state.getValue(EnginePortBlock.MODE) != EnginePortMode.FUEL_INPUT) {
                return null;
            }
            EngineControllerBlockEntity owner = EnginePortBlock.owner(level, pos, state);
            return owner == null ? null : owner.fuelInputHandler();
        }, IEBlocks.ENGINE_PORT.get());
        event.registerBlock(Capabilities.EnergyStorage.BLOCK, (level, pos, state, be, side) -> {
            if (state.getValue(EnginePortBlock.MODE) != EnginePortMode.ENERGY_INPUT) {
                return null;
            }
            EngineControllerBlockEntity owner = EnginePortBlock.owner(level, pos, state);
            return owner == null ? null : owner.energyStorage();
        }, IEBlocks.ENGINE_PORT.get());
    }
}
