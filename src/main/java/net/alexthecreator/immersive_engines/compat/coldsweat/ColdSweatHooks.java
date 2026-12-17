package net.alexthecreator.immersive_engines.compat.coldsweat;

import com.momosoftworks.coldsweat.api.event.core.registry.BlockTempRegisterEvent;
import com.momosoftworks.coldsweat.api.util.Temperature;
import com.momosoftworks.coldsweat.util.world.WorldHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;

/** Everything that touches Cold Sweat classes (loaded only when Cold Sweat is installed, see {@link ColdSweatCompat}). */
public final class ColdSweatHooks {
    private ColdSweatHooks() {
    }

    static void register() {
        // Cold Sweat posts BlockTempRegisterEvent on the game bus (TempModifierInit.buildBlockRegistries) on every reload.
        NeoForge.EVENT_BUS.addListener(BlockTempRegisterEvent.class, event -> event.register(new MultiblockHeatBlockTemp()));
    }

    /**
     * Cold Sweat's world temperature here in °C: {@code WorldHelper.getRoughTemperatureAt} (biome, altitude, season,
     * nearby heat sources; cached by Cold Sweat itself) in its internal units, converted with {@code Temperature.convert}.
     */
    public static double ambientC(Level level, BlockPos pos) {
        return Temperature.convert(WorldHelper.getRoughTemperatureAt(level, pos), Temperature.Units.MC, Temperature.Units.C, true);
    }
}
