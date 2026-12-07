package net.alexthecreator.create_aeronautics_immersive_engines.client;

import net.alexthecreator.create_aeronautics_immersive_engines.client.screen.AutomaticClutchScreen;
import net.alexthecreator.create_aeronautics_immersive_engines.client.render.EngineAnimationRenderer;
import net.alexthecreator.create_aeronautics_immersive_engines.client.screen.EngineControllerScreen;
import net.alexthecreator.create_aeronautics_immersive_engines.client.render.animation.EngineFlywheelApi;
import net.alexthecreator.create_aeronautics_immersive_engines.client.render.EngineVisuals;
import net.alexthecreator.create_aeronautics_immersive_engines.client.render.model.SplitCellGeometry;
import net.alexthecreator.create_aeronautics_immersive_engines.client.render.rotor.RotorModels;
import net.alexthecreator.create_aeronautics_immersive_engines.client.render.rotor.RotorRenderer;
import net.alexthecreator.create_aeronautics_immersive_engines.client.screen.GiganticPropellerScreen;
import net.alexthecreator.create_aeronautics_immersive_engines.client.screen.GearboxScreen;
import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.IEBlockEntities;
import net.alexthecreator.create_aeronautics_immersive_engines.fluid.IEFluidTypes;
import net.alexthecreator.create_aeronautics_immersive_engines.menu.IEMenuTypes;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** CLIENT ONLY mod-bus registrations (screens, renderers, extra models, fluid rendering). Never loaded on a server. */
@EventBusSubscriber(modid = CreateAeronauticsImmersiveEngines.MOD_ID, value = Dist.CLIENT)
public final class IEClientEvents {
    private IEClientEvents() {
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(IEMenuTypes.ENGINE_CONTROLLER.get(), EngineControllerScreen::new);
        event.register(IEMenuTypes.AUTOMATIC_CLUTCH.get(), AutomaticClutchScreen::new);
        event.register(IEMenuTypes.GEARBOX.get(), GearboxScreen::new);
        event.register(IEMenuTypes.GIGANTIC_PROPELLER.get(), GiganticPropellerScreen::new);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(IEBlockEntities.ENGINE_CONTROLLER.get(), EngineAnimationRenderer::new);
        // Rotor fallbacks (Flywheel off); RotorVisual is used otherwise.
        event.registerBlockEntityRenderer(IEBlockEntities.HIGH_SPEED_LARGE_PROPELLER.get(), RotorRenderer::new);
        event.registerBlockEntityRenderer(IEBlockEntities.GIGANTIC_PROPELLER.get(), RotorRenderer::new);
    }

    /** Flywheel visual for engine moving parts (Stage 9); the BER above stays as the fallback. */
    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(EngineVisuals::register);
    }

    /** Split structure models (one cell of a whole-engine model per block). */
    @SubscribeEvent
    public static void registerGeometryLoaders(ModelEvent.RegisterGeometryLoaders event) {
        event.register(SplitCellGeometry.LOADER_ID, SplitCellGeometry.Loader.INSTANCE);
    }

    @SubscribeEvent
    public static void registerAdditionalModels(ModelEvent.RegisterAdditional event) {
        EngineFlywheelApi.registerAdditional(event);
        RotorModels.registerAdditional(event);
    }

    /** Gasoline reuses the vanilla water textures, tinted amber (TEMPORARY; swap for own textures later). */
    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return ResourceLocation.withDefaultNamespace("block/water_still");
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return ResourceLocation.withDefaultNamespace("block/water_flow");
            }

            @Override
            public int getTintColor() {
                return 0xD0E0B040;
            }
        }, IEFluidTypes.GASOLINE.get());
    }
}
