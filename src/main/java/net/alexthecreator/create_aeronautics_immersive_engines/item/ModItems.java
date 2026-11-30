package net.alexthecreator.create_aeronautics_immersive_engines.item;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.fluid.ModFluids;
import net.alexthecreator.create_aeronautics_immersive_engines.item.custom.DrivetrainAnalyzerItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Item registrations. Block items are registered alongside their blocks in ModBlocks. */
public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CreateAeronauticsImmersiveEngines.MOD_ID);

    /**
     * Identity item for the I4 engine as a whole. The engine itself is a multiblock (controller + structural parts),
     * not a single placeable block. Planned role (user decision): engine guide using Create's Ponder system, once Create
     * is a dependency. No behavior yet.
     */
    public static final DeferredItem<Item> SIMPLE_4_STROKE_I4_GASOLINE_ENGINE =
            ITEMS.registerSimpleItem("simple_4_stroke_i4_gasoline_engine", new Item.Properties().stacksTo(1));

    public static final DeferredItem<DrivetrainAnalyzerItem> DRIVETRAIN_ANALYZER = ITEMS.register("drivetrain_analyzer",
            () -> new DrivetrainAnalyzerItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<BucketItem> GASOLINE_BUCKET = ITEMS.register("gasoline_bucket",
            () -> new BucketItem(ModFluids.GASOLINE.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
