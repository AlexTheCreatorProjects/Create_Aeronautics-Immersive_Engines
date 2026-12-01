package net.alexthecreator.create_aeronautics_immersive_engines.compat.create.client;

import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.OrientedRotatingVisual;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.ModBlockEntities;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * CLIENT ONLY. Create-side rendering of the High-Speed Converter, registered the way Create registers its motor
 * (Flywheel visual with {@code SHAFT_HALF}, vanilla renderer skipped while visualized; renderer as fallback).
 */
@EventBusSubscriber(modid = CreateAeronauticsImmersiveEngines.MOD_ID, value = Dist.CLIENT)
public final class CreateClientCompat {
    private CreateClientCompat() {
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.HIGH_SPEED_CONVERTER.get(), HighSpeedConverterRenderer::new);
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> SimpleBlockEntityVisualizer.builder(ModBlockEntities.HIGH_SPEED_CONVERTER.get())
                .factory(OrientedRotatingVisual.of(AllPartialModels.SHAFT_HALF))
                .skipVanillaRender(be -> true)
                .apply());
    }
}
