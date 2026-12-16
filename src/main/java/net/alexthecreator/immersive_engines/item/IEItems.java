package net.alexthecreator.immersive_engines.item;

import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.fluid.IEFluids;
import net.alexthecreator.immersive_engines.item.custom.DrivetrainAnalyzerItem;
import net.alexthecreator.immersive_engines.item.custom.EngineServiceItem;
import net.alexthecreator.immersive_engines.item.custom.GiganticRotorItem;
import net.alexthecreator.immersive_engines.simulation.propeller.GiganticRotor;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Item registrations. Block items are registered alongside their blocks in IEBlocks. */
public class IEItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ImmersiveEngines.MOD_ID);

    public static final DeferredItem<DrivetrainAnalyzerItem> DRIVETRAIN_ANALYZER = ITEMS.register("drivetrain_analyzer",
            () -> new DrivetrainAnalyzerItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<BucketItem> COOLANT_BUCKET = ITEMS.register("coolant_bucket",
            () -> new BucketItem(IEFluids.COOLANT.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final DeferredItem<BucketItem> HOT_COOLANT_BUCKET = ITEMS.register("hot_coolant_bucket",
            () -> new BucketItem(IEFluids.HOT_COOLANT.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final DeferredItem<BucketItem> GASOLINE_BUCKET = ITEMS.register("gasoline_bucket",
            () -> new BucketItem(IEFluids.GASOLINE.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
    public static final DeferredItem<BucketItem> DIESEL_BUCKET = ITEMS.register("diesel_bucket",
            () -> new BucketItem(IEFluids.DIESEL.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));

    /** Oil change at the Maintenance Hatch; leaves the glass bottle. */
    public static final DeferredItem<EngineServiceItem> ENGINE_OIL = ITEMS.register("engine_oil",
            () -> new EngineServiceItem(new Item.Properties().stacksTo(16).craftRemainder(Items.GLASS_BOTTLE),
                    "tooltip.immersive_engines.engine_oil"));

    /** Restores engine condition at the Maintenance Hatch. */
    public static final DeferredItem<EngineServiceItem> ENGINE_REPAIR_KIT = ITEMS.register("engine_repair_kit",
            () -> new EngineServiceItem(new Item.Properties().stacksTo(16),
                    "tooltip.immersive_engines.engine_repair_kit"));

    /** Rotors for the Gigantic Propeller (Stage 11); durability = blade fatigue. */
    public static final DeferredItem<GiganticRotorItem> GIGANTIC_ROTOR_8 = ITEMS.register("gigantic_rotor_8",
            () -> new GiganticRotorItem(new Item.Properties(), GiganticRotor.RADIUS_8));
    public static final DeferredItem<GiganticRotorItem> GIGANTIC_ROTOR_16 = ITEMS.register("gigantic_rotor_16",
            () -> new GiganticRotorItem(new Item.Properties(), GiganticRotor.RADIUS_16));

    /** Engine upgrades (Prerelease5), see simulation/engine/EngineUpgrades. */
    public static final DeferredItem<net.alexthecreator.immersive_engines.item.custom.EngineUpgradeItem> INSULATION_UPGRADE = upgrade(
            net.alexthecreator.immersive_engines.simulation.engine.EngineUpgrade.INSULATION);
    public static final DeferredItem<net.alexthecreator.immersive_engines.item.custom.EngineUpgradeItem> AIR_COOLING_UPGRADE = upgrade(
            net.alexthecreator.immersive_engines.simulation.engine.EngineUpgrade.AIR_COOLING);
    public static final DeferredItem<net.alexthecreator.immersive_engines.item.custom.EngineUpgradeItem> TURBOCHARGER_UPGRADE = upgrade(
            net.alexthecreator.immersive_engines.simulation.engine.EngineUpgrade.TURBOCHARGER);
    public static final DeferredItem<net.alexthecreator.immersive_engines.item.custom.EngineUpgradeItem> ALTERNATOR_UPGRADE = upgrade(
            net.alexthecreator.immersive_engines.simulation.engine.EngineUpgrade.ALTERNATOR);

    private static DeferredItem<net.alexthecreator.immersive_engines.item.custom.EngineUpgradeItem> upgrade(
            net.alexthecreator.immersive_engines.simulation.engine.EngineUpgrade type) {
        return ITEMS.register(type.id() + "_upgrade",
                () -> new net.alexthecreator.immersive_engines.item.custom.EngineUpgradeItem(new Item.Properties(), type));
    }

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
