package net.alexthecreator.create_aeronautics_immersive_engines.compat.ponder;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.block.IEBlocks;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

public class IEPonderTags {
    public static final ResourceLocation IMMERSIVE_ENGINES_TAG = ResourceLocation.fromNamespaceAndPath(CreateAeronauticsImmersiveEngines.MOD_ID, "engine");

    public static void register(final PonderTagRegistrationHelper<ResourceLocation> helper) {
        helper.registerTag(IMMERSIVE_ENGINES_TAG)
                .item(IEBlocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE_CONTROLLER.get())
                .title("Immersive Engines")
                .description("How to build and use Engines from the Immersive Engines Mod")
                .addToIndex()
                .register();
    }
}
