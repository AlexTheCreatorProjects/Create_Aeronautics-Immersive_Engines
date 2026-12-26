package net.alexthecreator.immersive_engines.compat.ponder;

import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.createmod.ponder.api.level.PonderLevel;
import net.createmod.ponder.api.registration.*;
import net.minecraft.resources.ResourceLocation;

/**
 * Ponder plugin of the mod: registers its scenes ({@link IEPonderScenes}) and tags ({@link IEPonderTags}) with Create's Ponder.
 */
public class IEPonderPlugin implements PonderPlugin {
    public IEPonderPlugin() {

    }

    public String getModId() {
        return ImmersiveEngines.MOD_ID;
    }

    @Override
    public void registerScenes(final PonderSceneRegistrationHelper<ResourceLocation> helper) {
        IEPonderScenes.register(helper);
    }

    @Override
    public void registerTags(final PonderTagRegistrationHelper<ResourceLocation> helper) {
        IEPonderTags.register(helper);
    }

    @Override
    public void registerSharedText(final SharedTextRegistrationHelper helper) {

    }

    @Override
    public void onPonderLevelRestore(final PonderLevel ponderLevel) {

    }

    @Override
    public void indexExclusions(final IndexExclusionHelper helper) {

    }
}
