package net.alexthecreator.create_aeronautics_immersive_engines.menu;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class IEMenuTypes {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, CreateAeronauticsImmersiveEngines.MOD_ID);

    public static final Supplier<MenuType<EngineControllerMenu>> ENGINE_CONTROLLER =
            MENUS.register("engine_controller", () -> IMenuTypeExtension.create(EngineControllerMenu::new));

    public static final Supplier<MenuType<GearboxMenu>> GEARBOX =
            MENUS.register("gearbox", () -> IMenuTypeExtension.create(GearboxMenu::new));

    public static final Supplier<MenuType<AutomaticClutchMenu>> AUTOMATIC_CLUTCH =
            MENUS.register("automatic_clutch", () -> IMenuTypeExtension.create(AutomaticClutchMenu::new));

    public static final Supplier<MenuType<GiganticPropellerMenu>> GIGANTIC_PROPELLER =
            MENUS.register("gigantic_propeller", () -> IMenuTypeExtension.create(GiganticPropellerMenu::new));

    public static void register(IEventBus eventBus) {
        MENUS.register(eventBus);
    }
}
