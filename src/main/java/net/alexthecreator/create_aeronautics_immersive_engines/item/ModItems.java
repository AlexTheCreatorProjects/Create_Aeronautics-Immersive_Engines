package net.alexthecreator.create_aeronautics_immersive_engines.item;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Item registrations. Block items are registered alongside their blocks in ModBlocks. */
public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CreateAeronauticsImmersiveEngines.MOD_ID);

    /**
     * Identity item for the I4 engine as a whole. The engine itself is a multiblock (controller + structural parts),
     * not a single placeable block. This item has no behavior yet; its final role is decided in Stage 2/3.
     */
    public static final DeferredItem<Item> SIMPLE_4_STROKE_I4_GASOLINE_ENGINE =
            ITEMS.registerSimpleItem("simple_4_stroke_i4_gasoline_engine", new Item.Properties().stacksTo(1));

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
