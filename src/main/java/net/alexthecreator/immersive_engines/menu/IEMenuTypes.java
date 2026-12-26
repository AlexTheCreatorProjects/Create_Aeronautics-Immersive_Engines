package net.alexthecreator.immersive_engines.menu;

import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

/**
 * Menu type registrations for every screen of the mod (engine controller, gearbox, automatic clutch, gigantic propeller, maintenance, port mode).
 */
public class IEMenuTypes {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ImmersiveEngines.MOD_ID);

    public static final Supplier<MenuType<EngineControllerMenu>> ENGINE_CONTROLLER =
            MENUS.register("engine_controller", () -> IMenuTypeExtension.create(EngineControllerMenu::new));

    public static final Supplier<MenuType<GearboxMenu>> GEARBOX =
            MENUS.register("gearbox", () -> IMenuTypeExtension.create(GearboxMenu::new));

    public static final Supplier<MenuType<AutomaticClutchMenu>> AUTOMATIC_CLUTCH =
            MENUS.register("automatic_clutch", () -> IMenuTypeExtension.create(AutomaticClutchMenu::new));

    public static final Supplier<MenuType<GiganticPropellerMenu>> GIGANTIC_PROPELLER =
            MENUS.register("gigantic_propeller", () -> IMenuTypeExtension.create(GiganticPropellerMenu::new));

    /** Universal engine maintenance screen. */
    public static final Supplier<MenuType<MaintenanceMenu>> MAINTENANCE =
            MENUS.register("maintenance", () -> IMenuTypeExtension.create(MaintenanceMenu::new));

    /** Engine Port mode screen. */
    public static final Supplier<MenuType<PortModeMenu>> PORT_MODE =
            MENUS.register("port_mode", () -> IMenuTypeExtension.create(PortModeMenu::new));

    public static void register(IEventBus eventBus) {
        MENUS.register(eventBus);
    }
}
