package net.alexthecreator.immersive_engines.simulation.engine;

import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.api.engine.EngineType;
import net.alexthecreator.immersive_engines.api.engine.EngineTypes;
import net.alexthecreator.immersive_engines.block.IEBlocks;
import net.alexthecreator.immersive_engines.multiblock.IEMultiblocks;
import net.alexthecreator.immersive_engines.util.IETags;
import net.minecraft.resources.ResourceLocation;

/**
 * The mod's own engine types (Minecraft-side glue; the engine classes stay pure Java). Registered from the mod
 * constructor by {@link #init()}; see {@link EngineTypes} for addons.
 */
public final class IEEngineTypes {
    public static final EngineType GASOLINE_I4 = EngineTypes.register(EngineType.builder(id("simple_4_stroke_i4_gasoline_engine"),
                    IEBlocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE_CONTROLLER)
            .structure(IEMultiblocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE, IEMultiblocks.I4_PORT_SLOTS)
            .engine(EngineDefinitions.GASOLINE_I4, SparkIgnitionEngineController::new)
            .fuel(IETags.Fluids.GASOLINE)
            .build());

    public static final EngineType DIESEL_I4 = EngineTypes.register(EngineType.builder(id("simple_4_stroke_i4_diesel_engine"),
                    IEBlocks.SIMPLE_4_STROKE_I4_DIESEL_ENGINE_CONTROLLER)
            .structure(IEMultiblocks.SIMPLE_4_STROKE_I4_DIESEL_ENGINE, IEMultiblocks.I4_PORT_SLOTS)
            .engine(EngineDefinitions.DIESEL_I4, CompressionIgnitionEngineController::new)
            .fuel(IETags.Fluids.DIESEL)
            .sound(net.alexthecreator.immersive_engines.simulation.audio.InlineFourSynth.Voice.DIESEL)
            .build());

    /**
     * Gigantic Marine Diesel (Prerelease12): no starter, driven start with 3× the diesel ignition delay; run it through
     * a gearbox in HEAVY_DUTY clutch mode.
     */
    public static final double MARINE_IGNITION_DELAY_SCALE = 3.0;
    public static final EngineType GIGANTIC_MARINE_DIESEL = EngineTypes.register(EngineType.builder(id("gigantic_marine_diesel"),
                    IEBlocks.GIGANTIC_MARINE_DIESEL_CONTROLLER)
            .structure(IEMultiblocks.GIGANTIC_MARINE_DIESEL, IEMultiblocks.MARINE_PORT_SLOTS)
            .engine(EngineDefinitions.GIGANTIC_MARINE_DIESEL, def -> new CompressionIgnitionEngineController(def, MARINE_IGNITION_DELAY_SCALE))
            .fuel(IETags.Fluids.DIESEL)
            .sound(net.alexthecreator.immersive_engines.simulation.audio.InlineFourSynth.Voice.MARINE_DIESEL)
            .build());

    private IEEngineTypes() {
    }

    /** Loads this class (registers the types above); from the mod constructor, before the registries fire. */
    public static void init() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ImmersiveEngines.MOD_ID, path);
    }
}
