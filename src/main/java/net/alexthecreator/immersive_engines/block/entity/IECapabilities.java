package net.alexthecreator.immersive_engines.block.entity;

import net.alexthecreator.immersive_engines.compat.computercraft.ComputerCraftCompat;
import net.alexthecreator.immersive_engines.compat.powergrid.PowerGridCompat;
import net.neoforged.fml.ModList;
import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.IEBlocks;
import net.alexthecreator.immersive_engines.block.custom.EnginePortBlock;
import net.alexthecreator.immersive_engines.block.custom.EnginePortMode;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/**
 * NeoForge capabilities exposed by this mod (common side):
 * <ul>
 *   <li>The engine controller accepts no energy (Prerelease5): FE reaches the starter buffer only through an Engine
 *       Port in ENERGY_INPUT mode (or Power Grid wiring / the built-in alternator upgrade).</li>
 *   <li>Fluid handler ({@code Capabilities.FluidHandler.BLOCK}) on the Engine Fuel Tank, all sides — gasoline only.</li>
 *   <li>Engine Port, all sides, only while its engine is formed: FUEL_INPUT mode → the engine's fuel tank handler;
 *       ENERGY_INPUT mode → the controller's starter buffer. The port invalidates its capability cache whenever its
 *       mode or formed state changes.</li>
 * </ul>
 * The port's FE input goes through {@code PowerGridCompat.mayOfferEnergy}: without Create: Power Grid (or with its
 * {@code powerGrid.allowPlainFe} config) they answer every side as before; with it they answer only towards this mod's
 * Creative Energy Source: electricity comes by wiring the energy port directly (compat/powergrid).
 */
@EventBusSubscriber(modid = ImmersiveEngines.MOD_ID)
public final class IECapabilities {
    private IECapabilities() {
    }

    @SubscribeEvent
    public static void register(RegisterCapabilitiesEvent event) {
        // Optional ComputerCraft peripherals: CC classes are only loaded when CC is present.
        if (ModList.get().isLoaded(ComputerCraftCompat.MOD_ID)) {
            ComputerCraftCompat.registerCapabilities(event);
        }
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, IEBlockEntities.FUEL_TANK.get(),
                (tank, side) -> tank.fluidHandler());
        // Multiblock Parts (Prerelease10.3): whatever the controller offers there (e.g. the engine fuel at the fuel tank).
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, IEBlockEntities.MULTIBLOCK_PART.get(), (part, side) -> {
            var controller = part.controller();
            var original = part.originalState();
            return controller == null || original == null ? null : controller.partFluidHandler(part.offset(), original, side);
        });
        event.registerBlock(Capabilities.FluidHandler.BLOCK, (level, pos, state, be, side) -> {
            // Radiator port (Prerelease6): its role comes from its position (input: Hot Coolant in, output: Coolant out).
            if (EnginePortBlock.isRadiatorPiece(level, pos, state)) {
                return net.alexthecreator.immersive_engines.multiblock.MultiblockFormation.findOwner(level, pos, state, null)
                        instanceof net.alexthecreator.immersive_engines.multiblock.MultiblockFormation.OwnerLookup.Found found
                        && found.controller() instanceof RadiatorControllerBlockEntity radiator ? radiator.portHandler(pos) : null;
            }
            EnginePortMode mode = state.getValue(EnginePortBlock.MODE);
            if (mode != EnginePortMode.FUEL_INPUT && mode != EnginePortMode.COOLANT_COLD_IN && mode != EnginePortMode.COOLANT_HOT_OUT
                    && mode != EnginePortMode.AIR_INPUT && mode != EnginePortMode.EXHAUST_OUTPUT) {
                return null;
            }
            EngineControllerBlockEntity owner = EnginePortBlock.owner(level, pos, state);
            if (owner == null) {
                return null;
            }
            return switch (mode) {
                case COOLANT_COLD_IN -> owner.coolantInputHandler();
                case COOLANT_HOT_OUT -> owner.coolantOutputHandler();
                case AIR_INPUT -> owner.airExhaust().airInputHandler();
                case EXHAUST_OUTPUT -> owner.airExhaust().exhaustOutputHandler();
                default -> owner.fuelInputHandler();
            };
        }, IEBlocks.ENGINE_PORT.get());
        event.registerBlock(Capabilities.EnergyStorage.BLOCK, (level, pos, state, be, side) -> {
            if (state.getValue(EnginePortBlock.MODE) != EnginePortMode.ENERGY_INPUT) {
                return null;
            }
            EngineControllerBlockEntity owner = EnginePortBlock.owner(level, pos, state);
            return owner == null || !PowerGridCompat.mayOfferEnergy(level, pos, side) ? null : owner.energyStorage();
        }, IEBlocks.ENGINE_PORT.get());
    }
}
