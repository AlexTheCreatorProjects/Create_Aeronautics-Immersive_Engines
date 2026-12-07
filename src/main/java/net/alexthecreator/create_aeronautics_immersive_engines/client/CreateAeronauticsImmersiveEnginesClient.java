package net.alexthecreator.create_aeronautics_immersive_engines.client;

import net.alexthecreator.create_aeronautics_immersive_engines.client.render.CasingConnectedTextures;
import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.compat.ponder.IEPonderPlugin;
import net.createmod.ponder.foundation.PonderIndex;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@Mod(value = CreateAeronauticsImmersiveEngines.MOD_ID, dist = Dist.CLIENT)
public class CreateAeronauticsImmersiveEnginesClient {

    public CreateAeronauticsImmersiveEnginesClient(IEventBus modEventBus, net.neoforged.fml.ModContainer modContainer) {
        modContainer.registerConfig(net.neoforged.fml.config.ModConfig.Type.CLIENT, net.alexthecreator.create_aeronautics_immersive_engines.config.IEClientConfig.SPEC);
        modEventBus.addListener(this::onClientSetup);
        CasingConnectedTextures.registerModels();
        net.alexthecreator.create_aeronautics_immersive_engines.client.render.animation.IEEngineAnimations.register();
    }

    private void onClientSetup(FMLClientSetupEvent event) {
        PonderIndex.addPlugin(new IEPonderPlugin());
        event.enqueueWork(CasingConnectedTextures::registerConnectivity);
    }
}
