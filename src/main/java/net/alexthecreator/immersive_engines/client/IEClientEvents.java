package net.alexthecreator.immersive_engines.client;

import net.alexthecreator.immersive_engines.client.screen.AutomaticClutchScreen;
import net.alexthecreator.immersive_engines.client.render.EngineAnimationRenderer;
import net.alexthecreator.immersive_engines.client.screen.EngineControllerScreen;
import net.alexthecreator.immersive_engines.client.render.animation.EngineFlywheelApi;
import net.alexthecreator.immersive_engines.client.render.EngineVisuals;
import net.alexthecreator.immersive_engines.client.render.model.SplitCellGeometry;
import net.alexthecreator.immersive_engines.client.render.rotor.RotorModels;
import net.alexthecreator.immersive_engines.client.render.rotor.RotorRenderer;
import net.alexthecreator.immersive_engines.client.screen.GiganticPropellerScreen;
import net.alexthecreator.immersive_engines.client.screen.GearboxScreen;
import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.entity.IEBlockEntities;
import net.alexthecreator.immersive_engines.fluid.IEFluidTypes;
import net.alexthecreator.immersive_engines.menu.IEMenuTypes;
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
import net.alexthecreator.immersive_engines.client.render.model.EnginePortGeometry;
import net.alexthecreator.immersive_engines.client.render.model.MultiblockPartGeometry;
import net.alexthecreator.immersive_engines.client.screen.MaintenanceScreen;
import net.alexthecreator.immersive_engines.client.screen.PortModeScreen;
import net.alexthecreator.immersive_engines.item.IEItems;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.alexthecreator.immersive_engines.client.screen.GuiSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.neoforge.client.model.DynamicFluidContainerModel;

/** CLIENT ONLY mod-bus registrations (screens, renderers, extra models, fluid rendering). Never loaded on a server. */
@EventBusSubscriber(modid = ImmersiveEngines.MOD_ID, value = Dist.CLIENT)
public final class IEClientEvents {
    private IEClientEvents() {
    }

    /** The built-in "Dark GUI" resource pack (off by default; see {@link GuiSkin}). */
    @SubscribeEvent
    public static void addPacks(AddPackFindersEvent event) {
        event.addPackFinders(ResourceLocation.fromNamespaceAndPath(ImmersiveEngines.MOD_ID, "resourcepacks/dark_mode"),
                PackType.CLIENT_RESOURCES, Component.translatable("pack." + ImmersiveEngines.MOD_ID + ".dark_mode"),
                PackSource.BUILT_IN, false, Pack.Position.TOP);
    }

    @SubscribeEvent
    public static void registerReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(GuiSkin.RELOAD_LISTENER);
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(IEMenuTypes.ENGINE_CONTROLLER.get(), EngineControllerScreen::new);
        event.register(IEMenuTypes.AUTOMATIC_CLUTCH.get(), AutomaticClutchScreen::new);
        event.register(IEMenuTypes.GEARBOX.get(), GearboxScreen::new);
        event.register(IEMenuTypes.MAINTENANCE.get(), MaintenanceScreen::new);
        event.register(IEMenuTypes.PORT_MODE.get(), PortModeScreen::new);
        event.register(IEMenuTypes.GIGANTIC_PROPELLER.get(), GiganticPropellerScreen::new);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(IEBlockEntities.ENGINE_CONTROLLER.get(), EngineAnimationRenderer::new);
        // Rotor fallbacks (Flywheel off); RotorVisual is used otherwise.
        event.registerBlockEntityRenderer(IEBlockEntities.HIGH_SPEED_LARGE_PROPELLER.get(), RotorRenderer::new);
        event.registerBlockEntityRenderer(IEBlockEntities.GIGANTIC_PROPELLER.get(), RotorRenderer::new);
    }

    /** Flywheel visual for engine moving parts; the BER above stays as the fallback. */
    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(EngineVisuals::register);
    }

    /** Split structure models (one cell of a whole-engine model per block). */
    @SubscribeEvent
    public static void registerGeometryLoaders(ModelEvent.RegisterGeometryLoaders event) {
        event.register(SplitCellGeometry.LOADER_ID, SplitCellGeometry.Loader.INSTANCE);
        event.register(MultiblockPartGeometry.LOADER_ID,
                MultiblockPartGeometry.Loader.INSTANCE);
        event.register(EnginePortGeometry.LOADER_ID,
                EnginePortGeometry.Loader.INSTANCE);
    }

    @SubscribeEvent
    public static void registerAdditionalModels(ModelEvent.RegisterAdditional event) {
        EngineFlywheelApi.registerAdditional(event);
        RotorModels.registerAdditional(event);
    }

    /** Fluids reuse the vanilla water textures, tinted (TEMPORARY; swap for own textures later). */
    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerFluidType(tintedWater(0xD040D0C8), IEFluidTypes.COOLANT.get());
        event.registerFluidType(tintedWater(0xD0E06A30), IEFluidTypes.HOT_COOLANT.get());
    }

    /** Coolant buckets (NeoForge dynamic bucket model): the fluid layer is tinted only through this item colour handler. */
    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register(new DynamicFluidContainerModel.Colors(),
                IEItems.COOLANT_BUCKET.get(),
                IEItems.HOT_COOLANT_BUCKET.get());
    }

    private static IClientFluidTypeExtensions tintedWater(int argb) {
        return new IClientFluidTypeExtensions() {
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
                return argb;
            }
        };
    }
}
