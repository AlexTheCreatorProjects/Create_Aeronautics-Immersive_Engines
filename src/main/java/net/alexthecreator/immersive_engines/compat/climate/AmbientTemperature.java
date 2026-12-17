package net.alexthecreator.immersive_engines.compat.climate;

import com.mojang.logging.LogUtils;
import net.alexthecreator.immersive_engines.compat.coldsweat.ColdSweatCompat;
import net.alexthecreator.immersive_engines.compat.coldsweat.ColdSweatHooks;
import net.alexthecreator.immersive_engines.compat.powergrid.PowerGridClimate;
import net.alexthecreator.immersive_engines.compat.powergrid.PowerGridCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/**
 * The air temperature around a multiblock (Prerelease11.2), in °C. Sources, first available wins:
 * <ol>
 *   <li>Cold Sweat's world temperature (optional, {@link ColdSweatHooks#ambientC});</li>
 *   <li>Create: Power Grid's biome temperature (optional, {@link PowerGridClimate});</li>
 *   <li>{@value #DEFAULT_C} °C.</li>
 * </ol>
 * Integrations are looked up only through their own classes, so nothing optional loads without its mod. If a source
 * throws (an API change in a newer version), it is logged once and skipped from then on.
 */
public final class AmbientTemperature {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Without any climate mod. */
    public static final double DEFAULT_C = 15.0;
    /** How often a {@link Cache} asks again (lookups may be costly with Cold Sweat). */
    public static final int REFRESH_TICKS = 100;

    private static volatile boolean powerGridFailed;
    private static volatile boolean coldSweatFailed;

    private AmbientTemperature() {
    }

    /** Looks the temperature up now (prefer a {@link Cache} per block entity). */
    public static double at(@Nullable Level level, BlockPos pos) {
        if (level == null) {
            return DEFAULT_C;
        }
        if (ColdSweatCompat.isLoaded() && !coldSweatFailed) {
            try {
                double c = ColdSweatHooks.ambientC(level, pos);
                if (Double.isFinite(c)) {
                    return c;
                }
            } catch (RuntimeException | LinkageError e) {
                coldSweatFailed = true;
                LOGGER.warn("Cold Sweat world temperature unavailable, falling back", e);
            }
        }
        if (PowerGridCompat.isLoaded() && !powerGridFailed) {
            try {
                double c = PowerGridClimate.ambientC(level, pos);
                if (Double.isFinite(c)) {
                    return c;
                }
            } catch (RuntimeException | LinkageError e) {
                powerGridFailed = true;
                LOGGER.warn("Power Grid ambient temperature unavailable, using {} °C instead", DEFAULT_C, e);
            }
        }
        return DEFAULT_C;
    }

    /** One block entity's ambient temperature, refreshed every {@value #REFRESH_TICKS} ticks. */
    public static final class Cache {
        private double valueC = DEFAULT_C;
        private long nextRefresh = Long.MIN_VALUE;

        public double get(@Nullable Level level, BlockPos pos) {
            if (level != null && level.getGameTime() >= nextRefresh) {
                valueC = at(level, pos);
                nextRefresh = level.getGameTime() + REFRESH_TICKS;
            }
            return valueC;
        }
    }
}
