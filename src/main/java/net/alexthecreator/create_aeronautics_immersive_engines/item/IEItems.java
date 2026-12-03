package net.alexthecreator.create_aeronautics_immersive_engines.item;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.fluid.IEFluids;
import net.alexthecreator.create_aeronautics_immersive_engines.item.custom.DrivetrainAnalyzerItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Item registrations. Block items are registered alongside their blocks in IEBlocks. */
public class IEItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CreateAeronauticsImmersiveEngines.MOD_ID);

    public static final DeferredItem<DrivetrainAnalyzerItem> DRIVETRAIN_ANALYZER = ITEMS.register("drivetrain_analyzer",
            () -> new DrivetrainAnalyzerItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<BucketItem> GASOLINE_BUCKET = ITEMS.register("gasoline_bucket",
            () -> new BucketItem(IEFluids.GASOLINE.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
