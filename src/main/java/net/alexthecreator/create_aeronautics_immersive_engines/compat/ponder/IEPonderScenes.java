package net.alexthecreator.create_aeronautics_immersive_engines.compat.ponder;

import net.alexthecreator.create_aeronautics_immersive_engines.block.IEBlocks;
import net.alexthecreator.create_aeronautics_immersive_engines.compat.ponder.scenes.EngineScenes;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

public class IEPonderScenes {
    public static void register(final PonderSceneRegistrationHelper<ResourceLocation> helper) {

        helper.forComponents(IEBlocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE_CONTROLLER.getId())
                .addStoryBoard("engine/building/simple_4s_i4_gas", EngineScenes::simple4StrokeI4Gas,
                        IEPonderTags.IMMERSIVE_ENGINES_TAG);
    }
}
