package net.alexthecreator.immersive_engines.compat.powergrid;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.patryk3211.powergrid.electricity.base.ThermalBehaviour;

/**
 * Power Grid's biome-dependent ambient temperature (Prerelease11.2). Loaded only when Power Grid is installed (see
 * {@link net.alexthecreator.immersive_engines.compat.climate.AmbientTemperature}). Verified in Power Grid 0.6.2:
 * {@code public static float ThermalBehaviour.getAmbientTemperature(Level, BlockPos)} = 13.65 × biome base temperature
 * + 7.1, in °C — the same value its own electric parts cool towards.
 */
public final class PowerGridClimate {
    private PowerGridClimate() {
    }

    public static double ambientC(Level level, BlockPos pos) {
        return ThermalBehaviour.getAmbientTemperature(level, pos);
    }
}
