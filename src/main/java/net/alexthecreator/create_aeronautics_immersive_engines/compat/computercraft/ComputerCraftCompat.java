package net.alexthecreator.create_aeronautics_immersive_engines.compat.computercraft;

import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.peripheral.PeripheralCapability;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.IEBlockEntities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Optional CC: Tweaked integration (verified against CC: Tweaked 1.122.0 for MC 1.21.1 / NeoForge, API
 * {@code cc.tweaked:cc-tweaked-1.21.1-core-api} + {@code -forge-api}): peripherals on the engine controller
 * ({@code ie_engine}), both gearbox controllers ({@code ie_gearbox}), the propellers ({@code ie_propeller},
 * {@code ie_gigantic_propeller}) and the clutches ({@code ie_clutch}, {@code ie_automatic_clutch}), exposed through CC's NeoForge block
 * capability {@link PeripheralCapability#get()}.
 *
 * <p><b>Isolation:</b> this package is the only code that references CC classes. It is entered only through
 * {@link #registerCapabilities}, which {@code IECapabilities} calls only when {@code ModList.isLoaded("computercraft")};
 * without CC these classes are never loaded, so the mod loads normally (verified with {@code -Pie_cc_runtime=false}).
 */
public final class ComputerCraftCompat {
    public static final String MOD_ID = "computercraft";

    private ComputerCraftCompat() {
    }

    /** Peripheral type exposed at {@code pos} (any side), or null. For GameTests; keeps CC types out of callers. */
    public static @Nullable String peripheralType(Level level, BlockPos pos) {
        IPeripheral peripheral = level.getCapability(PeripheralCapability.get(), pos, Direction.UP);
        return peripheral == null ? null : peripheral.getType();
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(PeripheralCapability.get(), IEBlockEntities.ENGINE_CONTROLLER.get(),
                (controller, side) -> new EnginePeripheral(controller));
        event.registerBlockEntity(PeripheralCapability.get(), IEBlockEntities.GEARBOX_CONTROLLER.get(),
                (gearbox, side) -> new GearboxPeripheral(gearbox));
        event.registerBlockEntity(PeripheralCapability.get(), IEBlockEntities.HIGH_SPEED_LARGE_PROPELLER.get(),
                (propeller, side) -> new PropellerPeripheral(propeller));
        event.registerBlockEntity(PeripheralCapability.get(), IEBlockEntities.GIGANTIC_PROPELLER.get(),
                (propeller, side) -> new PropellerPeripheral(propeller));
        event.registerBlockEntity(PeripheralCapability.get(), IEBlockEntities.AUTOMATIC_CLUTCH.get(),
                (clutch, side) -> new AutomaticClutchPeripheral(clutch));
        // The manual High-Speed Clutch has no block entity.
        event.registerBlock(PeripheralCapability.get(), (level, pos, state, blockEntity, side) -> new ClutchPeripheral(level, pos),
                net.alexthecreator.create_aeronautics_immersive_engines.block.IEBlocks.HIGH_SPEED_CLUTCH.get());
    }
}
