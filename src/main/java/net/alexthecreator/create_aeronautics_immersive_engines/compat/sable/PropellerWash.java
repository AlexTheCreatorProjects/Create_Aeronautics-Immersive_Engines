package net.alexthecreator.create_aeronautics_immersive_engines.compat.sable;

import com.simibubi.create.foundation.particle.AirParticleData;
import dev.ryanhcode.sable.Sable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Propeller wash (the slipstream behind a spinning propeller), modelled on Aeronautics' propeller bearing
 * ({@code PropellerActorBehaviour}: air particles over the disk, entities in the stream pushed along it). Common code,
 * called every tick on both sides:
 * <ul>
 *   <li>client: air particles (Create's {@link AirParticleData}) from random points of the rotor disk, flowing
 *       downstream, and the push on the locally controlled player;</li>
 *   <li>server: the push on every other entity (mobs, items, ...).</li>
 * </ul>
 * The stream is a cylinder of the rotor's radius starting at the disk and reaching {@link #range} blocks downstream.
 * On a Sable sub-level the disk, its axis and all particle positions are projected into the world, so the stream follows
 * the ship's rotation.
 *
 * <p><b>Cost:</b> one entity query of the stream's bounding box per spinning propeller per tick (as Aeronautics does),
 * nothing when stopped; at most {@value #MAX_PARTICLES_PER_TICK} particles per propeller per tick on the client.
 */
public final class PropellerWash {
    /** Below this airflow there is no visible or felt wash, m/s. */
    public static final double MIN_AIRFLOW_MS = 2.0;
    public static final double MAX_RANGE_BLOCKS = 24.0;
    static final int MAX_PARTICLES_PER_TICK = 6;
    /** Fraction of the remaining speed difference (entity vs. stream) taken per tick at the disk. */
    private static final double PUSH_GAIN = 0.08;

    private PropellerWash() {
    }

    /** Stream length downstream of the disk, blocks: grows with airflow, larger disks throw further. */
    public static double range(double airflowMs, double radius) {
        return Math.min(MAX_RANGE_BLOCKS, airflowMs * 0.3 + radius);
    }

    /**
     * @param center    rotor disk centre, in the block entity's (possibly sub-level plot) coordinates
     * @param axis      rotor axis (the block's facing)
     * @param airSign   +1 if the air leaves the disk along {@code axis}, −1 if against it
     * @param airflowMs air speed through the disk (the Sable airflow), m/s
     */
    public static void tick(Level level, BlockPos origin, Vec3 center, Direction axis, double airSign, double radius,
                            double airflowMs) {
        if (!(airflowMs >= MIN_AIRFLOW_MS) || airSign == 0) {
            return;
        }
        Vec3 localDir = Vec3.atLowerCornerOf(axis.getNormal()).scale(Math.signum(airSign));
        Vec3 worldCenter = Sable.HELPER.projectOutOfSubLevel(level, center);
        Vec3 worldDir = Sable.HELPER.projectOutOfSubLevel(level, center.add(localDir)).subtract(worldCenter).normalize();
        double range = range(airflowMs, radius);
        double streamSpeed = airflowMs / 20.0; // blocks per tick
        if (level.isClientSide) {
            spawnParticles(level, center, localDir, axis, radius, range, airflowMs, worldDir);
        }
        push(level, worldCenter, worldDir, radius, range, streamSpeed);
    }

    private static void spawnParticles(Level level, Vec3 center, Vec3 localDir, Direction axis, double radius, double range,
                                       double airflowMs, Vec3 worldDir) {
        RandomSource random = level.random;
        // More particles for a bigger disk and stronger flow; fractional counts spawn with that probability.
        double perTick = Math.min(MAX_PARTICLES_PER_TICK, (0.4 + radius * 0.25) * Math.min(1.0, airflowMs / 40.0));
        int count = (int) perTick + (random.nextDouble() < perTick - (int) perTick ? 1 : 0);
        if (count == 0) {
            return;
        }
        // Two unit vectors spanning the disk (local coordinates).
        Vec3 u = axis.getAxis() == Direction.Axis.Y ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 v = localDir.cross(u).normalize();
        // Create's AirParticle sits at lerp(start, start + offset, (age / lifetime)^drag), lifetime = |offset| / speed
        // (≤ 60 ticks). drag 0 put every particle at the far end of the stream on its first tick (Prerelease1 report:
        // particles 15–20 blocks away from the propeller); drag < 1 = leaves the disk fast, then slows down.
        float speed = (float) Mth.clamp(airflowMs / 20.0 * 0.3, 0.2, 1.5); // blocks per tick
        float drag = 0.75F;
        for (int i = 0; i < count; i++) {
            double r = radius * Math.sqrt(random.nextDouble()) * 0.95;
            double a = random.nextDouble() * Math.PI * 2;
            Vec3 local = center.add(u.scale(r * Math.cos(a))).add(v.scale(r * Math.sin(a)));
            Vec3 start = Sable.HELPER.projectOutOfSubLevel(level, local);
            double travel = range * (0.6 + 0.4 * random.nextDouble());
            Vec3 offset = worldDir.scale(travel);
            level.addParticle(new AirParticleData(drag, speed), start.x, start.y, start.z, offset.x, offset.y, offset.z);
        }
    }

    private static void push(Level level, Vec3 worldCenter, Vec3 worldDir, double radius, double range, double streamSpeed) {
        Vec3 end = worldCenter.add(worldDir.scale(range));
        AABB box = new AABB(worldCenter, end).inflate(radius);
        for (Entity entity : level.getEntities((Entity) null, box, PropellerWash::canBePushed)) {
            // Client: only the entity this client moves (its player); server: everything else.
            if (level.isClientSide != entity.isControlledByLocalInstance() || (!level.isClientSide && entity instanceof Player)) {
                continue;
            }
            Vec3 rel = entity.getBoundingBox().getCenter().subtract(worldCenter);
            double along = rel.dot(worldDir);
            if (along < 0 || along > range) {
                continue;
            }
            double radial = rel.subtract(worldDir.scale(along)).length();
            if (radial > radius) {
                continue;
            }
            double falloff = (1.0 - along / range) * (1.0 - 0.5 * radial / radius);
            double target = streamSpeed * falloff;
            Vec3 motion = entity.getDeltaMovement();
            double current = motion.dot(worldDir);
            if (current >= target) {
                continue;
            }
            entity.setDeltaMovement(motion.add(worldDir.scale((target - current) * PUSH_GAIN)));
            entity.hasImpulse = true;
            entity.fallDistance = 0;
        }
    }

    private static boolean canBePushed(Entity entity) {
        if (entity.isSpectator() || entity.noPhysics) {
            return false;
        }
        return !(entity instanceof Player player && player.getAbilities().flying);
    }
}
