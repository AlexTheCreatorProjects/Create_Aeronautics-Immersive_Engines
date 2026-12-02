package net.alexthecreator.create_aeronautics_immersive_engines.block.entity;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.block.ModBlocks;
import net.alexthecreator.create_aeronautics_immersive_engines.compat.create.HighSpeedConverterBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.compat.sable.HighSpeedLargePropellerBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CreateAeronauticsImmersiveEngines.MOD_ID);

    /** Shared by all engine controller blocks; add future controllers to the valid-block list. */
    public static final Supplier<BlockEntityType<EngineControllerBlockEntity>> ENGINE_CONTROLLER =
            BLOCK_ENTITY_TYPES.register("engine_controller", () -> BlockEntityType.Builder.of(
                    EngineControllerBlockEntity::new,
                    ModBlocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE_CONTROLLER.get()
            ).build(null));

    public static final Supplier<BlockEntityType<AutomaticClutchBlockEntity>> AUTOMATIC_CLUTCH =
            BLOCK_ENTITY_TYPES.register("automatic_clutch", () -> BlockEntityType.Builder.of(
                    AutomaticClutchBlockEntity::new, ModBlocks.HIGH_SPEED_AUTOMATIC_CLUTCH.get()).build(null));

    public static final Supplier<BlockEntityType<CreativeDynamometerBlockEntity>> CREATIVE_DYNAMOMETER =
            BLOCK_ENTITY_TYPES.register("creative_dynamometer", () -> BlockEntityType.Builder.of(
                    CreativeDynamometerBlockEntity::new, ModBlocks.CREATIVE_DYNAMOMETER.get()).build(null));

    /** Create kinetic block entity (Create is a required dependency; the class lives in compat/create). */
    public static final Supplier<BlockEntityType<HighSpeedConverterBlockEntity>> HIGH_SPEED_CONVERTER =
            BLOCK_ENTITY_TYPES.register("high_speed_converter", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new HighSpeedConverterBlockEntity(ModBlockEntities.HIGH_SPEED_CONVERTER.get(), pos, state),
                    ModBlocks.HIGH_SPEED_CONVERTER.get()).build(null));

    /** Sable propeller actor + drivetrain member (Sable is a required dependency; the class lives in compat/sable). */
    public static final Supplier<BlockEntityType<HighSpeedLargePropellerBlockEntity>> HIGH_SPEED_LARGE_PROPELLER =
            BLOCK_ENTITY_TYPES.register("high_speed_large_propeller", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new HighSpeedLargePropellerBlockEntity(ModBlockEntities.HIGH_SPEED_LARGE_PROPELLER.get(), pos, state),
                    ModBlocks.HIGH_SPEED_LARGE_PROPELLER.get()).build(null));

    public static final Supplier<BlockEntityType<FuelTankBlockEntity>> FUEL_TANK =
            BLOCK_ENTITY_TYPES.register("fuel_tank", () -> BlockEntityType.Builder.of(
                    FuelTankBlockEntity::new, ModBlocks.ENGINE_FUEL_TANK.get()).build(null));

    public static void register(IEventBus eventBus) {
        BLOCK_ENTITY_TYPES.register(eventBus);
    }
}
