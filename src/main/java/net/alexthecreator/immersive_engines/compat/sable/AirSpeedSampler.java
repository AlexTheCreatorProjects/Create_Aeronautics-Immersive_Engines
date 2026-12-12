package net.alexthecreator.immersive_engines.compat.sable;

import dev.ryanhcode.sable.Sable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Air speed of a block on a Sable sub-level (Prerelease7), for air-side cooling. Off a sub-level it is 0 (wind alone
 * does not count). Sampled at most once per {@value #INTERVAL_TICKS} ticks per block entity, because the lookup walks
 * the sub-level container.
 *
 * <p>Verified against sable-common 2.0.6: {@code ActiveSableCompanion.getContaining(Level, BlockPos)} and
 * {@code getVelocityRelativeToAir(Level, Vec3)} (sub-level velocity at the point minus registered wind, m/s).
 */
public final class AirSpeedSampler {
    public static final int INTERVAL_TICKS = 20;

    private long nextSampleTick = Long.MIN_VALUE;
    private double speedMs;

    /** Air speed in m/s, refreshed every {@value #INTERVAL_TICKS} ticks. */
    public double sample(Level level, BlockPos pos) {
        long now = level.getGameTime();
        if (now >= nextSampleTick) {
            nextSampleTick = now + INTERVAL_TICKS;
            speedMs = measure(level, pos);
        }
        return speedMs;
    }

    /** Last sampled value (m/s), without sampling. */
    public double last() {
        return speedMs;
    }

    private static double measure(Level level, BlockPos pos) {
        try {
            if (Sable.HELPER.getContaining(level, pos) == null) {
                return 0;
            }
            double v = Sable.HELPER.getVelocityRelativeToAir(level, Vec3.atCenterOf(pos)).length();
            return Double.isFinite(v) ? v : 0;
        } catch (RuntimeException e) {
            return 0; // e.g. physics handle not ready on the tick a sub-level is created
        }
    }
}
