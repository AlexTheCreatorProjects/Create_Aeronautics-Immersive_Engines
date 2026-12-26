package net.alexthecreator.immersive_engines.compat.ponder;

import net.alexthecreator.immersive_engines.block.IEBlocks;
import net.alexthecreator.immersive_engines.compat.ponder.scenes.EngineScenes;
import net.alexthecreator.immersive_engines.compat.ponder.scenes.OperationScenes;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

/**
 * Registers every Ponder storyboard: which item shows which scene (schematic under {@code assets/immersive_engines/ponder/})
 * and its tag. Scene texts need English lang keys ({@code immersive_engines.ponder.<scene>.header} / {@code text_N}).
 */
public class IEPonderScenes {
    private static final String BUILD_PATH = "engine/building/";
    private static final String OPERATE_PATH = "engine/operation/";
    private static final String HIGH_SPEED_PATH = "engine/high_speed_components/";

    public static void register(final PonderSceneRegistrationHelper<ResourceLocation> helper) {
        /* === How to build an Engine === */
        // Simple I4 Gas
        helper.forComponents(IEBlocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE_CONTROLLER.getId())
                .addStoryBoard(BUILD_PATH + "simple_4s_i4_gas", EngineScenes::simple4StrokeI4Gas,
                        IEPonderTags.BUILDING_IMMERSIVE_ENGINES_TAG)
                .addStoryBoard(OPERATE_PATH + "engine_ports", OperationScenes::portsUsage,
                        IEPonderTags.USING_IMMERSIVE_ENGINES_TAG);
        // Marine Diesel
        helper.forComponents(IEBlocks.GIGANTIC_MARINE_DIESEL_CONTROLLER.getId())
                .addStoryBoard(BUILD_PATH + "gigantic_marine_diesel", EngineScenes::marineDiesel,
                        IEPonderTags.BUILDING_IMMERSIVE_ENGINES_TAG);

        // Using Engine Ports
        helper.forComponents(IEBlocks.ENGINE_PORT.getId())
                .addStoryBoard(OPERATE_PATH + "engine_ports", OperationScenes::portsUsage,
                        IEPonderTags.USING_IMMERSIVE_ENGINES_TAG);
    }
}
