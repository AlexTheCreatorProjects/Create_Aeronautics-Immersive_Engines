package net.alexthecreator.create_aeronautics_immersive_engines.item;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class ModCreativeModeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TAB =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CreateAeronauticsImmersiveEngines.MOD_ID);

    public static final Supplier<CreativeModeTab> IMMERSIVE_ENGINES_TAB = CREATIVE_MODE_TAB.register("immersive_engines_tab",
            () -> CreativeModeTab.builder().icon(() -> new ItemStack(Items.IRON_INGOT))
                    .title(Component.translatable("creativetab.create_aeronautics_immersive_engines"))
                    .displayItems((itemDisplayParameters, output) -> {

                    }).build());

    public static void register(IEventBus eventBus) {
        CREATIVE_MODE_TAB.register(eventBus);
    }
}
