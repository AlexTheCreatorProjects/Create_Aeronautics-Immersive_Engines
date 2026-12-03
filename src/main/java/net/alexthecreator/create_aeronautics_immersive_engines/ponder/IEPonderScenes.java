package net.alexthecreator.create_aeronautics_immersive_engines.ponder;

import net.alexthecreator.create_aeronautics_immersive_engines.block.ModBlocks;
import net.alexthecreator.create_aeronautics_immersive_engines.ponder.scenes.EngineScenes;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

public class IEPonderScenes {
    public static void register(final PonderSceneRegistrationHelper<ResourceLocation> helper) {

        helper.forComponents(ModBlocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE_CONTROLLER.getId())
                .addStoryBoard("immersive_engines/building_simple_4s_i4_gas", EngineScenes::simple4StrokeI4Gas,
                        IEPonderTags.IMMERSIVE_ENGINES_TAG);
    }
}
