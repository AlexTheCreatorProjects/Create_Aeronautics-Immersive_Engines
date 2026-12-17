package net.alexthecreator.immersive_engines.compat.coldsweat;

import com.momosoftworks.coldsweat.api.temperature.block_temp.BlockTemp;
import com.momosoftworks.coldsweat.util.math.CSMath;
import net.alexthecreator.immersive_engines.block.custom.EngineControllerBlock;
import net.alexthecreator.immersive_engines.block.custom.EnginePortBlock;
import net.alexthecreator.immersive_engines.block.custom.MultiblockPartBlock;
import net.alexthecreator.immersive_engines.block.custom.RadiatorControllerBlock;
import net.alexthecreator.immersive_engines.block.entity.MultiblockPartBlockEntity;
import net.alexthecreator.immersive_engines.multiblock.HeatEmitter;
import net.alexthecreator.immersive_engines.multiblock.MultiblockFormation;
import net.alexthecreator.immersive_engines.multiblock.MultiblockMember;
import net.alexthecreator.immersive_engines.multiblock.StructureOrientation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Warm multiblocks as a Cold Sweat heat source (Prerelease11.2 engines, 11.3 the whole engine, 11.4 any
 * {@link HeatEmitter}: engines and radiators). Cold Sweat units: 1 = 25 °C of felt temperature.
 * <ul>
 *   <li>Every block of a formed emitter (controller, Multiblock Parts, ports) radiates, but for one entity only the
 *       structure block nearest to it does, so a big structure does not count many times over: the heat follows the
 *       distance to its surface.</li>
 *   <li>Strength: {@value #MC_PER_KELVIN} per K the surface is above the air ({@link HeatEmitter#surfaceExcessK}), at
 *       most {@value #MAX_EFFECT} per structure (≈ 25 °C felt right at it), {@value #MAX_TOTAL} for all together.</li>
 *   <li>Reach: full within ½ block, fading linearly to nothing at 3–7 blocks (hotter reaches further).</li>
 *   <li>Cold Sweat's own world-temperature probes (its dummy entities) are ignored, so a structure does not warm its own
 *       ambient temperature and heat itself up further.</li>
 * </ul>
 * Cold Sweat sums one BlockTemp's blocks and clamps the total to [min effect, max effect] (verified in 2.4.5,
 * {@code BlockTempModifier}); its own distance fade is off ({@code fade = false}) because this class fades itself.
 */
public class MultiblockHeatBlockTemp extends BlockTemp {
    public static final double MC_PER_KELVIN = 0.4 / 25;
    public static final double MAX_EFFECT = 1.0;
    public static final double MAX_TOTAL = 2.0;
    public static final double MAX_RANGE = 7;
    private static final String COLD_SWEAT_DUMMY_PREFIX = "com.momosoftworks.coldsweat.util.entity.Dummy";

    public MultiblockHeatBlockTemp() {
        // minEffect, maxEffect, minTemperature, maxTemperature, range, fade, logarithmic
        super(0, MAX_TOTAL, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, MAX_RANGE, false, false);
    }

    @Override
    public boolean hasBlock(Block block) {
        return block instanceof EngineControllerBlock || block instanceof RadiatorControllerBlock
                || block instanceof MultiblockPartBlock || block instanceof EnginePortBlock;
    }

    @Override
    public double getTemperature(Level level, LivingEntity entity, BlockState state, BlockPos pos, double distance) {
        if (entity == null || entity.getClass().getName().startsWith(COLD_SWEAT_DUMMY_PREFIX)) {
            return 0;
        }
        HeatEmitter emitter = emitterAt(level, pos, state);
        if (emitter == null || !emitter.isFormed()) {
            return 0;
        }
        double excessK = emitter.surfaceExcessK();
        if (excessK <= 0 || !isNearestBlock(emitter, pos, entity.position())) {
            return 0;
        }
        double effect = Math.min(MAX_EFFECT, excessK * MC_PER_KELVIN);
        double range = 3 + Math.min(MAX_RANGE - 3, excessK / 20);
        return CSMath.blend(effect, 0, distance, 0.5, range);
    }

    /** The formed structure this block belongs to, if it gives off heat. */
    static @Nullable HeatEmitter emitterAt(Level level, BlockPos pos, BlockState state) {
        if (state.getBlock() instanceof EngineControllerBlock || state.getBlock() instanceof RadiatorControllerBlock) {
            return level.getBlockEntity(pos) instanceof HeatEmitter emitter ? emitter : null;
        }
        if (state.getBlock() instanceof EnginePortBlock) {
            return MultiblockFormation.findOwner(level, pos, state, null) instanceof MultiblockFormation.OwnerLookup.Found found
                    && found.controller() instanceof HeatEmitter emitter ? emitter : null;
        }
        if (level.getBlockEntity(pos) instanceof MultiblockPartBlockEntity part) {
            return part.controller() instanceof HeatEmitter emitter ? emitter : null;
        }
        return null;
    }

    /** Whether {@code pos} is the structure block closest to {@code at} (ties: the lowest position wins). */
    static boolean isNearestBlock(HeatEmitter emitter, BlockPos pos, Vec3 at) {
        BlockPos origin = emitter.getBlockPos();
        BlockPos best = origin;
        double bestSq = Vec3.atCenterOf(origin).distanceToSqr(at);
        for (MultiblockMember member : emitter.heatShape().members()) {
            BlockPos p = StructureOrientation.toWorld(origin, emitter.facing(), member.offset());
            double d = Vec3.atCenterOf(p).distanceToSqr(at);
            if (d < bestSq - 1e-9 || (Math.abs(d - bestSq) <= 1e-9 && p.asLong() < best.asLong())) {
                best = p;
                bestSq = d;
            }
        }
        return best.equals(pos);
    }
}
