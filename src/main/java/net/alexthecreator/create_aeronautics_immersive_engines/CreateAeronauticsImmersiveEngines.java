package net.alexthecreator.create_aeronautics_immersive_engines;

import net.alexthecreator.create_aeronautics_immersive_engines.sound.IESounds;
import com.mojang.logging.LogUtils;
import net.alexthecreator.create_aeronautics_immersive_engines.block.IEBlocks;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.IEBlockEntities;
import net.alexthecreator.create_aeronautics_immersive_engines.config.IEConfig;
import net.alexthecreator.create_aeronautics_immersive_engines.config.RecipeEnabledCondition;
import net.alexthecreator.create_aeronautics_immersive_engines.fluid.IEFluidTypes;
import net.alexthecreator.create_aeronautics_immersive_engines.fluid.IEFluids;
import net.alexthecreator.create_aeronautics_immersive_engines.item.IECreativeModeTabs;
import net.alexthecreator.create_aeronautics_immersive_engines.item.IEItems;
import net.alexthecreator.create_aeronautics_immersive_engines.menu.IEMenuTypes;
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

// The value here must match the modId in META-INF/neoforge.mods.toml (filled from gradle.properties).
@Mod(CreateAeronauticsImmersiveEngines.MOD_ID)
public class CreateAeronauticsImmersiveEngines {
    public static final String MOD_ID = "create_aeronautics_immersive_engines";
    public static final Logger LOGGER = LogUtils.getLogger();

    public CreateAeronauticsImmersiveEngines(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(this::commonSetup);

        IECreativeModeTabs.register(modEventBus);
        IEItems.register(modEventBus);
        IEBlocks.register(modEventBus);
        IEBlockEntities.register(modEventBus);
        net.alexthecreator.create_aeronautics_immersive_engines.component.IEDataComponents.register(modEventBus);
        IEFluidTypes.register(modEventBus);
        IEFluids.register(modEventBus);
        IEMenuTypes.register(modEventBus);
        IESounds.register(modEventBus);
        net.alexthecreator.create_aeronautics_immersive_engines.advancement.IECriteriaTriggers.register(modEventBus);
        RecipeEnabledCondition.register(modEventBus);
        net.alexthecreator.create_aeronautics_immersive_engines.network.IENetwork.register(modEventBus);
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
