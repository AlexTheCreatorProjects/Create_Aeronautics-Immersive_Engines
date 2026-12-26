package net.alexthecreator.immersive_engines.block.entity;

import net.alexthecreator.immersive_engines.compat.powergrid.PowerGridCompat;
import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.IEBlocks;
import net.alexthecreator.immersive_engines.compat.create.HighSpeedConverterBlockEntity;
import net.alexthecreator.immersive_engines.compat.sable.HighSpeedLargePropellerBlockEntity;
import net.alexthecreator.immersive_engines.compat.sable.GiganticPropellerBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;
import net.alexthecreator.immersive_engines.api.engine.EngineTypes;

/**
 * Block entity type registrations (deferred register): every block entity type of the mod, including the optional-mod ones.
 */
public class IEBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ImmersiveEngines.MOD_ID);

    /**
     * Shared by all engine controller blocks: those of every registered engine type ({@link net.alexthecreator.immersive_engines.api.engine.EngineTypes}; addons register theirs in their constructor).
     */
    public static final Supplier<BlockEntityType<EngineControllerBlockEntity>> ENGINE_CONTROLLER =
            BLOCK_ENTITY_TYPES.register("engine_controller", () -> BlockEntityType.Builder.of(
                    EngineControllerBlockEntity::new,
                    EngineTypes.controllerBlocks()
            ).build(null));

    /** Shared by both gearbox controllers (the block decides the kind). */
    public static final Supplier<BlockEntityType<GearboxControllerBlockEntity>> GEARBOX_CONTROLLER =
            BLOCK_ENTITY_TYPES.register("gearbox_controller", () -> BlockEntityType.Builder.of(
                    GearboxControllerBlockEntity::new,
                    IEBlocks.MECHANICAL_GEARBOX_CONTROLLER.get(), IEBlocks.ADVANCED_GEARBOX_CONTROLLER.get()).build(null));

    public static final Supplier<BlockEntityType<AutomaticClutchBlockEntity>> AUTOMATIC_CLUTCH =
            BLOCK_ENTITY_TYPES.register("automatic_clutch", () -> BlockEntityType.Builder.of(
                    AutomaticClutchBlockEntity::new, IEBlocks.HIGH_SPEED_AUTOMATIC_CLUTCH.get()).build(null));

    public static final Supplier<BlockEntityType<CreativeDynamometerBlockEntity>> CREATIVE_DYNAMOMETER =
            BLOCK_ENTITY_TYPES.register("creative_dynamometer", () -> BlockEntityType.Builder.of(
                    CreativeDynamometerBlockEntity::new, IEBlocks.CREATIVE_DYNAMOMETER.get()).build(null));

    public static final Supplier<BlockEntityType<RadiatorControllerBlockEntity>> RADIATOR_CONTROLLER =
            BLOCK_ENTITY_TYPES.register("radiator_controller", () -> BlockEntityType.Builder.of(
                    RadiatorControllerBlockEntity::new, IEBlocks.RADIATOR_CONTROLLER.get()).build(null));

    /** Create: Power Grid only (null without it). The class implements Power Grid interfaces, so it is created through compat. */
    public static final Supplier<BlockEntityType<com.simibubi.create.foundation.blockEntity.SmartBlockEntity>> ALTERNATOR =
            PowerGridCompat.isLoaded() ? BLOCK_ENTITY_TYPES.register("alternator", () -> BlockEntityType.Builder.of(
                    PowerGridCompat::newAlternator, IEBlocks.ALTERNATOR.get()).build(null)) : null;

    /** Create kinetic block entity (Create is a required dependency; the class lives in compat/create). */
    public static final Supplier<BlockEntityType<HighSpeedConverterBlockEntity>> HIGH_SPEED_CONVERTER =
            BLOCK_ENTITY_TYPES.register("high_speed_converter", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new HighSpeedConverterBlockEntity(IEBlockEntities.HIGH_SPEED_CONVERTER.get(), pos, state),
                    IEBlocks.HIGH_SPEED_CONVERTER.get()).build(null));

    /** Sable propeller actor + drivetrain member (Sable is a required dependency; the class lives in compat/sable). */
    public static final Supplier<BlockEntityType<HighSpeedLargePropellerBlockEntity>> HIGH_SPEED_LARGE_PROPELLER =
            BLOCK_ENTITY_TYPES.register("high_speed_large_propeller", () -> BlockEntityType.Builder.of(
                    (pos, state) -> new HighSpeedLargePropellerBlockEntity(IEBlockEntities.HIGH_SPEED_LARGE_PROPELLER.get(), pos, state),
                    IEBlocks.HIGH_SPEED_LARGE_PROPELLER.get()).build(null));

    public static final Supplier<BlockEntityType<GiganticPropellerBlockEntity>> GIGANTIC_PROPELLER =
            BLOCK_ENTITY_TYPES.register("gigantic_propeller", () -> BlockEntityType.Builder.of(
                    GiganticPropellerBlockEntity::new, IEBlocks.GIGANTIC_PROPELLER_CONTROLLER.get()).build(null));

    /** Data-less; lets Create pipes connect to Engine Ports (see {@link EnginePortBlockEntity}). */
    public static final Supplier<BlockEntityType<EnginePortBlockEntity>> ENGINE_PORT =
            BLOCK_ENTITY_TYPES.register("engine_port", () -> BlockEntityType.Builder.of(
                    // With Create: Power Grid the port is wireable (compat/powergrid); that class loads only then.
                    (pos, state) -> PowerGridCompat.isLoaded() ? PowerGridCompat.newEnginePort(pos, state)
                            : new EnginePortBlockEntity(pos, state), IEBlocks.ENGINE_PORT.get()).build(null));

    public static final Supplier<BlockEntityType<FuelTankBlockEntity>> FUEL_TANK =
            BLOCK_ENTITY_TYPES.register("fuel_tank", () -> BlockEntityType.Builder.of(
                    FuelTankBlockEntity::new, IEBlocks.ENGINE_FUEL_TANK.get()).build(null));

    /** Multiblock Part: multiblock id + offset from the controller. */
    public static final Supplier<BlockEntityType<MultiblockPartBlockEntity>> MULTIBLOCK_PART =
            BLOCK_ENTITY_TYPES.register("multiblock_part", () -> BlockEntityType.Builder.of(
                    MultiblockPartBlockEntity::new, IEBlocks.MULTIBLOCK_PART.get()).build(null));

    public static void register(IEventBus eventBus) {
        BLOCK_ENTITY_TYPES.register(eventBus);
    }
}
