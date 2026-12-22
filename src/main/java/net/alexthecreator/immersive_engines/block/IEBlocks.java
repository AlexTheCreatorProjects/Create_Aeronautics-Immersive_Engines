package net.alexthecreator.immersive_engines.block;

import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.custom.*;
import net.alexthecreator.immersive_engines.simulation.gearbox.GearboxKind;
import net.alexthecreator.immersive_engines.compat.create.HighSpeedConverterBlock;
import net.alexthecreator.immersive_engines.compat.sable.HighSpeedLargePropellerBlock;
import net.alexthecreator.immersive_engines.compat.sable.GiganticPropellerControllerBlock;
import net.alexthecreator.immersive_engines.fluid.IEFluids;
import net.alexthecreator.immersive_engines.item.IEItems;
import net.alexthecreator.immersive_engines.item.custom.LargePropellerItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

/**
 * Block registrations. Engine parts carry the multiblock FORMED state (Stage 2).
 * Drivetrain blocks implement the high-speed network (Stage 4). No thrust behavior yet.
 */
public class IEBlocks {
    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(ImmersiveEngines.MOD_ID);

    // --- Engine controller and multiblock structural parts ---
    public static final DeferredBlock<EngineControllerBlock> SIMPLE_4_STROKE_I4_GASOLINE_ENGINE_CONTROLLER =
            registerBlock("simple_4_stroke_i4_gasoline_engine_controller", () -> new EngineControllerBlock(metal()));
    public static final DeferredBlock<EngineControllerBlock> SIMPLE_4_STROKE_I4_DIESEL_ENGINE_CONTROLLER =
            registerBlock("simple_4_stroke_i4_diesel_engine_controller", () -> new EngineControllerBlock(metal()));
    public static final DeferredBlock<EngineControllerBlock> GIGANTIC_MARINE_DIESEL_CONTROLLER =
            registerBlock("gigantic_marine_diesel_controller", () -> new EngineControllerBlock(metal()));
    public static final DeferredBlock<EngineControllerBlock> ELECTRIC_ENGINE_CONTROLLER =
            registerBlock("electric_engine_controller", () -> new EngineControllerBlock(metal()));
    public static final DeferredBlock<EngineControllerBlock> TURBOFAN_CONTROLLER =
            registerBlock("turbofan_controller", () -> new EngineControllerBlock(metal()));
    public static final DeferredBlock<Block> ENGINE_CASING =
            registerBlock("engine_casing", () -> new Block(metal()));
    public static final DeferredBlock<EnginePortBlock> ENGINE_PORT =
            registerBlock("engine_port", () -> new EnginePortBlock(metal().dynamicShape())); // shape depends on its block entity (kind)
    public static final DeferredBlock<Block> ENGINE_CYLINDER =
            registerBlock("engine_cylinder", () -> new Block(metal()));
    public static final DeferredBlock<Block> ENGINE_CYLINDER_HEAD =
            registerBlock("engine_cylinder_head", () -> new Block(metal()));
    public static final DeferredBlock<MaintenanceHatchBlock> ENGINE_MAINTENANCE_HATCH =
            registerBlock("engine_maintenance_hatch", () -> new MaintenanceHatchBlock(metal()));
    public static final DeferredBlock<FuelTankBlock> ENGINE_FUEL_TANK =
            registerBlock("engine_fuel_tank", () -> new FuelTankBlock(metal()));

    // --- Gearbox multiblocks (Stage 7) ---
    public static final DeferredBlock<GearboxControllerBlock> MECHANICAL_GEARBOX_CONTROLLER =
            registerBlock("mechanical_gearbox_controller", () -> new GearboxControllerBlock(metal(), GearboxKind.MECHANICAL));
    public static final DeferredBlock<GearboxControllerBlock> ADVANCED_GEARBOX_CONTROLLER =
            registerBlock("advanced_gearbox_controller", () -> new GearboxControllerBlock(metal(), GearboxKind.ADVANCED));

    // --- High-speed (IE-RPM) drivetrain ---
    public static final DeferredBlock<HighSpeedShaftBlock> HIGH_SPEED_SHAFT =
            registerBlock("high_speed_shaft", () -> new HighSpeedShaftBlock(metal().noOcclusion()));
    public static final DeferredBlock<HighSpeedGearboxBlock> HIGH_SPEED_GEARBOX =
            registerBlock("high_speed_gearbox", () -> new HighSpeedGearboxBlock(metal()));
    public static final DeferredBlock<HighSpeedClutchBlock> HIGH_SPEED_CLUTCH =
            registerBlock("high_speed_clutch", () -> new HighSpeedClutchBlock(metal()));
    public static final DeferredBlock<HighSpeedAutomaticClutchBlock> HIGH_SPEED_AUTOMATIC_CLUTCH =
            registerBlock("high_speed_automatic_clutch", () -> new HighSpeedAutomaticClutchBlock(metal()));
    public static final DeferredBlock<HighSpeedConverterBlock> HIGH_SPEED_CONVERTER =
            registerBlock("high_speed_converter", () -> new HighSpeedConverterBlock(metal().noOcclusion()));

    /** Multiblock Part (Prerelease10.3): every member of a formed multiblock except controllers and Engine Ports. No item. */
    public static final DeferredBlock<MultiblockPartBlock> MULTIBLOCK_PART = BLOCKS.register("multiblock_part",
            () -> new MultiblockPartBlock(metal().noOcclusion().dynamicShape().pushReaction(PushReaction.BLOCK).noLootTable()));

    // --- Propeller ---
    public static final DeferredBlock<HighSpeedLargePropellerBlock> HIGH_SPEED_LARGE_PROPELLER =
            BLOCKS.register("high_speed_large_propeller", () -> new HighSpeedLargePropellerBlock(metal()));
    static {
        // own item class: shows the blade fatigue a broken-out propeller keeps
        IEItems.ITEMS.register("high_speed_large_propeller",
                () -> new LargePropellerItem(HIGH_SPEED_LARGE_PROPELLER.get(), new Item.Properties()));
    }
    public static final DeferredBlock<LargePropellerMountBlock> LARGE_PROPELLER_MOUNT =
            registerBlock("large_propeller_mount", () -> new LargePropellerMountBlock(metal()));
    /** Gigantic Propeller: 3×3×3 housing (controller + 26 casings), rotor item in the controller (Stage 11). */
    public static final DeferredBlock<GiganticPropellerControllerBlock> GIGANTIC_PROPELLER_CONTROLLER =
            registerBlock("gigantic_propeller_controller", () -> new GiganticPropellerControllerBlock(metal()));
    public static final DeferredBlock<Block> GIGANTIC_PROPELLER_CASING =
            registerBlock("gigantic_propeller_casing", () -> new Block(metal()));

    // --- External cooling (Prerelease6) ---
    public static final DeferredBlock<RadiatorControllerBlock> RADIATOR_CONTROLLER =
            registerBlock("radiator_controller", () -> new RadiatorControllerBlock(metal()));

    // --- Create: Power Grid only (null without it: not registered, no item, never referenced) ---
    public static final DeferredBlock<AlternatorBlock> ALTERNATOR =
            net.alexthecreator.immersive_engines.compat.powergrid.PowerGridCompat.isLoaded()
                    ? registerBlock("alternator", () -> new AlternatorBlock(metal())) : null;

    // --- Creative / testing ---
    public static final DeferredBlock<CreativeEnergySourceBlock> CREATIVE_ENERGY_SOURCE =
            registerBlock("creative_energy_source", () -> new CreativeEnergySourceBlock(metal()));
    public static final DeferredBlock<CreativeDynamometerBlock> CREATIVE_DYNAMOMETER =
            registerBlock("creative_dynamometer", () -> new CreativeDynamometerBlock(metal()));

    // --- Fluids (no block item; the bucket is registered in IEItems) ---
    public static final DeferredBlock<LiquidBlock> COOLANT = BLOCKS.register("coolant",
            () -> new LiquidBlock(IEFluids.COOLANT.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).mapColor(MapColor.COLOR_CYAN)));
    public static final DeferredBlock<LiquidBlock> HOT_COOLANT = BLOCKS.register("hot_coolant",
            () -> new LiquidBlock(IEFluids.HOT_COOLANT.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).mapColor(MapColor.COLOR_ORANGE)));

    /**
     * Shared base properties for machined-metal parts. Returns a fresh instance per call.
     *
     * <p>{@code forceSolidOn} (Prerelease8): vanilla counts a state with a small or custom collision shape (formed
     * hitboxes, shafts) as "not solid", and flowing fluids then replace it like a torch. Forced solid, fluids stop at
     * our blocks; the hitboxes are unchanged and no block states are added (waterlogging would double them).
     */
    private static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(3.5F, 6.0F)
                .sound(SoundType.METAL)
                .requiresCorrectToolForDrops()
                .forceSolidOn();
    }

    private static <T extends Block> DeferredBlock<T> registerBlock(String name, Supplier<T> block) {
        DeferredBlock<T> toReturn = BLOCKS.register(name, block);
        registerBlockItem(name, toReturn);
        return toReturn;
    }

    private static <T extends Block> void registerBlockItem(String name, DeferredBlock<T> block) {
        IEItems.ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
    }
}
