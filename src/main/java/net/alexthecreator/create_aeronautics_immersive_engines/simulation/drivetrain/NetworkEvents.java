package net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Game-bus hooks of the high-speed network (server levels only). */
@EventBusSubscriber(modid = CreateAeronauticsImmersiveEngines.MOD_ID)
public final class NetworkEvents {
    private NetworkEvents() {
    }

    /** After all block entities of the level ticked: simulate the drivetrains they touched. */
    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) {
            HighSpeedNetworkManager manager = HighSpeedNetworkManager.getIfPresent(level);
            if (manager != null) {
                manager.tick();
            }
        }
    }

    @SubscribeEvent
    public static void onChunkUnload(ChunkEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            HighSpeedNetworkManager manager = HighSpeedNetworkManager.getIfPresent(level);
            if (manager != null) {
                manager.onChunkUnload(event.getChunk().getPos());
            }
        }
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            HighSpeedNetworkManager.remove(level);
        }
    }
}
