package net.alexthecreator.create_aeronautics_immersive_engines.item;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.block.ModBlocks;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class ModCreativeModeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TAB =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CreateAeronauticsImmersiveEngines.MOD_ID);

    public static final String TAB_TITLE_KEY = "creativetab.create_aeronautics_immersive_engines";

    public static final Supplier<CreativeModeTab> IMMERSIVE_ENGINES_TAB = CREATIVE_MODE_TAB.register("immersive_engines_tab",
            () -> CreativeModeTab.builder()
                    .icon(() -> new ItemStack(ModBlocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE_CONTROLLER.get()))
                    .title(Component.translatable(TAB_TITLE_KEY))
                    // Every item this mod registers (block items included), in registration order.
                    .displayItems((parameters, output) -> ModItems.ITEMS.getEntries().forEach(item -> output.accept(item.get())))
                    .build());

    public static void register(IEventBus eventBus) {
        CREATIVE_MODE_TAB.register(eventBus);
    }
}
