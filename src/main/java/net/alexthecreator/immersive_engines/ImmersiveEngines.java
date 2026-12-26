package net.alexthecreator.immersive_engines;

import net.alexthecreator.immersive_engines.sound.IESounds;
import com.mojang.logging.LogUtils;
import net.alexthecreator.immersive_engines.block.IEBlocks;
import net.alexthecreator.immersive_engines.block.entity.IEBlockEntities;
import net.alexthecreator.immersive_engines.config.IEConfig;
import net.alexthecreator.immersive_engines.config.RecipeEnabledCondition;
import net.alexthecreator.immersive_engines.fluid.IEFluidTypes;
import net.alexthecreator.immersive_engines.fluid.IEFluids;
import net.alexthecreator.immersive_engines.item.IECreativeModeTabs;
import net.alexthecreator.immersive_engines.item.IEItems;
import net.alexthecreator.immersive_engines.menu.IEMenuTypes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.slf4j.Logger;
import net.alexthecreator.immersive_engines.advancement.IECriteriaTriggers;
import net.alexthecreator.immersive_engines.compat.coldsweat.ColdSweatCompat;
import net.alexthecreator.immersive_engines.component.IEDataComponents;
import net.alexthecreator.immersive_engines.network.IENetwork;
import net.alexthecreator.immersive_engines.simulation.engine.IEEngineTypes;

// The value here must match the modId in META-INF/neoforge.mods.toml (filled from gradle.properties).
/**
 * Mod entry point: registers all deferred registers, configs, network payloads, capabilities and optional compat on the mod event bus.
 */
@Mod(ImmersiveEngines.MOD_ID)
public class ImmersiveEngines {
    public static final String MOD_ID = "immersive_engines";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ImmersiveEngines(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(this::commonSetup);

        IECreativeModeTabs.register(modEventBus);
        IEItems.register(modEventBus);
        IEBlocks.register(modEventBus);
        IEEngineTypes.init(); // engine types, before the registries fire
        IEBlockEntities.register(modEventBus);
        IEDataComponents.register(modEventBus);
        IEFluidTypes.register(modEventBus);
        IEFluids.register(modEventBus);
        IEMenuTypes.register(modEventBus);
        IESounds.register(modEventBus);
        IECriteriaTriggers.register(modEventBus);
        RecipeEnabledCondition.register(modEventBus);
        IENetwork.register(modEventBus);
        ColdSweatCompat.init(); // optional
        modContainer.registerConfig(ModConfig.Type.COMMON, IEConfig.SPEC);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {

    }

    // Client-only setup. FML 4.0.x (NeoForge 21.1) routes IModBusEvent handlers to the mod bus automatically;
    // the old `bus` attribute is deprecated. Must not reference client classes from common code paths.
    @EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
    public static class ClientModEvents {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {

        }
    }
}
