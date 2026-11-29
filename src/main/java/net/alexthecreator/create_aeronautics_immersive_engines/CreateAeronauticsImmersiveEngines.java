package net.alexthecreator.create_aeronautics_immersive_engines;

import com.mojang.logging.LogUtils;
import net.alexthecreator.create_aeronautics_immersive_engines.block.ModBlocks;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.ModBlockEntities;
import net.alexthecreator.create_aeronautics_immersive_engines.fluid.ModFluidTypes;
import net.alexthecreator.create_aeronautics_immersive_engines.fluid.ModFluids;
import net.alexthecreator.create_aeronautics_immersive_engines.menu.ModMenuTypes;
import net.alexthecreator.create_aeronautics_immersive_engines.item.ModCreativeModeTabs;
import net.alexthecreator.create_aeronautics_immersive_engines.item.ModItems;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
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

        ModCreativeModeTabs.register(modEventBus);
        ModItems.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        ModFluidTypes.register(modEventBus);
        ModFluids.register(modEventBus);
        ModMenuTypes.register(modEventBus);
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
