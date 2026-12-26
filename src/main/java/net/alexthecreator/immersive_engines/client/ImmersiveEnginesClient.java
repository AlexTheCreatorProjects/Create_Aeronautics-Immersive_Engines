package net.alexthecreator.immersive_engines.client;

import net.alexthecreator.immersive_engines.client.render.CasingConnectedTextures;
import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.compat.ponder.IEPonderPlugin;
import net.createmod.ponder.foundation.PonderIndex;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.alexthecreator.immersive_engines.client.render.animation.IEEngineAnimations;
import net.alexthecreator.immersive_engines.config.IEClientConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;

/**
 * Client-only mod entry point: registers the client extensions, config screen and other things that must never load on a dedicated server.
 */
@Mod(value = ImmersiveEngines.MOD_ID, dist = Dist.CLIENT)
public class ImmersiveEnginesClient {

    public ImmersiveEnginesClient(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.CLIENT, IEClientConfig.SPEC);
        modEventBus.addListener(this::onClientSetup);
        IEEngineAnimations.register();
    }

    private void onClientSetup(FMLClientSetupEvent event) {
        PonderIndex.addPlugin(new IEPonderPlugin());
        event.enqueueWork(CasingConnectedTextures::registerConnectivity);
    }
}
