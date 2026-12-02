package net.alexthecreator.create_aeronautics_immersive_engines.block;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.FacingBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.compat.create.HighSpeedConverterBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.compat.sable.HighSpeedLargePropellerBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.FuelTankBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.fluid.ModFluids;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.HighSpeedShaftBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.HighSpeedGearboxBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.HighSpeedClutchBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.HighSpeedAutomaticClutchBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.CreativeDynamometerBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.CreativeEnergySourceBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.EngineControllerBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.HorizontalMultiblockPartBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.MultiblockPartBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.EnginePortBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.EngineCasingBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.item.ModItems;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

/**
 * Block registrations. Engine parts carry the multiblock FORMED state (Stage 2).
 * Drivetrain blocks implement the high-speed network (Stage 4). No thrust behavior yet.
 */
public class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(CreateAeronauticsImmersiveEngines.MOD_ID);

    // --- Engine controller and multiblock structural parts ---
    public static final DeferredBlock<EngineControllerBlock> SIMPLE_4_STROKE_I4_GASOLINE_ENGINE_CONTROLLER =
            registerBlock("simple_4_stroke_i4_gasoline_engine_controller", () -> new EngineControllerBlock(metal()));
    public static final DeferredBlock<EngineCasingBlock> ENGINE_CASING =
            registerBlock("engine_casing", () -> new EngineCasingBlock(metal()));
    public static final DeferredBlock<EnginePortBlock> ENGINE_PORT =
            registerBlock("engine_port", () -> new EnginePortBlock(metal()));
    public static final DeferredBlock<MultiblockPartBlock> ENGINE_CYLINDER =
            registerBlock("engine_cylinder", () -> new MultiblockPartBlock(metal()));
    public static final DeferredBlock<MultiblockPartBlock> ENGINE_CYLINDER_HEAD =
            registerBlock("engine_cylinder_head", () -> new MultiblockPartBlock(metal()));
    public static final DeferredBlock<HorizontalMultiblockPartBlock> ENGINE_MAINTENANCE_HATCH =
            registerBlock("engine_maintenance_hatch", () -> new HorizontalMultiblockPartBlock(metal()));
    public static final DeferredBlock<FuelTankBlock> ENGINE_FUEL_TANK =
            registerBlock("engine_fuel_tank", () -> new FuelTankBlock(metal()));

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

    // --- Propeller ---
    public static final DeferredBlock<HighSpeedLargePropellerBlock> HIGH_SPEED_LARGE_PROPELLER =
            registerBlock("high_speed_large_propeller", () -> new HighSpeedLargePropellerBlock(metal()));
    public static final DeferredBlock<FacingBlock> LARGE_PROPELLER_MOUNT =
            registerBlock("large_propeller_mount", () -> new FacingBlock(metal()));

    // --- Creative / testing ---
    public static final DeferredBlock<CreativeEnergySourceBlock> CREATIVE_ENERGY_SOURCE =
            registerBlock("creative_energy_source", () -> new CreativeEnergySourceBlock(metal()));
    public static final DeferredBlock<CreativeDynamometerBlock> CREATIVE_DYNAMOMETER =
            registerBlock("creative_dynamometer", () -> new CreativeDynamometerBlock(metal()));

    // --- Fluids (no block item; the bucket is registered in ModItems) ---
    public static final DeferredBlock<LiquidBlock> GASOLINE = BLOCKS.register("gasoline",
            () -> new LiquidBlock(ModFluids.GASOLINE.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).mapColor(MapColor.COLOR_YELLOW)));

    /** Shared base properties for machined-metal parts. Returns a fresh instance per call. */
    private static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(3.5F, 6.0F)
                .sound(SoundType.METAL)
                .requiresCorrectToolForDrops();
    }

    private static <T extends Block> DeferredBlock<T> registerBlock(String name, Supplier<T> block) {
        DeferredBlock<T> toReturn = BLOCKS.register(name, block);
        registerBlockItem(name, toReturn);
        return toReturn;
    }

    private static <T extends Block> void registerBlockItem(String name, DeferredBlock<T> block) {
        ModItems.ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
    }
}
