package net.alexthecreator.immersive_engines.compat.coldsweat;

import com.momosoftworks.coldsweat.api.temperature.block_temp.BlockTemp;
import com.momosoftworks.coldsweat.util.math.CSMath;
import net.alexthecreator.immersive_engines.block.custom.EngineControllerBlock;
import net.alexthecreator.immersive_engines.block.custom.EnginePortBlock;
import net.alexthecreator.immersive_engines.block.custom.MultiblockPartBlock;
import net.alexthecreator.immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.immersive_engines.block.entity.MultiblockPartBlockEntity;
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
 * A formed engine as a Cold Sweat heat source (Prerelease11.2; the whole engine since 11.3). Cold Sweat units: 1 = 25 °C
 * of felt temperature.
 * <ul>
 *   <li>Every block of a formed engine (controller, Multiblock Parts, Engine Ports) radiates, but for one entity only
 *       the engine block nearest to it does, so a big engine does not count many times over: the heat follows the
 *       distance to the engine's surface, not to its controller.</li>
 *   <li>Strength: {@value #MC_PER_KELVIN} per K the engine is above the air temperature, at most {@value #MAX_EFFECT}
 *       per engine (≈ 25 °C felt right at a hot engine at full load), {@value #MAX_TOTAL} for all engines together.</li>
 *   <li>Reach: full within ½ block, fading linearly to nothing at 3–7 blocks (hotter reaches further).</li>
 *   <li>Cold Sweat's own world-temperature probes (its dummy entities) are ignored, so the engine does not warm its own
 *       ambient temperature and heat itself up further.</li>
 * </ul>
 * Cold Sweat sums one BlockTemp's blocks and clamps the total to [min effect, max effect] (verified in 2.4.5,
 * {@code BlockTempModifier}); its own distance fade is off ({@code fade = false}) because this class fades itself.
 */
public class EngineBlockTemp extends BlockTemp {
    public static final double MC_PER_KELVIN = 0.4 / 25;
    public static final double MAX_EFFECT = 1.0;
    public static final double MAX_TOTAL = 2.0;
    public static final double MAX_RANGE = 7;
    private static final String COLD_SWEAT_DUMMY_PREFIX = "com.momosoftworks.coldsweat.util.entity.Dummy";

    public EngineBlockTemp() {
        // minEffect, maxEffect, minTemperature, maxTemperature, range, fade, logarithmic
        super(0, MAX_TOTAL, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, MAX_RANGE, false, false);
    }

    @Override
    public boolean hasBlock(Block block) {
        return block instanceof EngineControllerBlock || block instanceof MultiblockPartBlock || block instanceof EnginePortBlock;
    }

    @Override
    public double getTemperature(Level level, LivingEntity entity, BlockState state, BlockPos pos, double distance) {
        if (entity == null || entity.getClass().getName().startsWith(COLD_SWEAT_DUMMY_PREFIX)) {
            return 0;
        }
        EngineControllerBlockEntity engine = engineAt(level, pos, state);
        if (engine == null || !engine.isFormed()) {
            return 0;
        }
        double excessK = engine.engineTemperatureC() - engine.ambientC();
        if (excessK <= 0 || !isNearestEngineBlock(engine, pos, entity.position())) {
            return 0;
        }
        double effect = Math.min(MAX_EFFECT, excessK * MC_PER_KELVIN);
        double range = 3 + Math.min(MAX_RANGE - 3, excessK / 20);
        return CSMath.blend(effect, 0, distance, 0.5, range);
    }

    /** The formed engine this block belongs to, or null. */
    static @Nullable EngineControllerBlockEntity engineAt(Level level, BlockPos pos, BlockState state) {
        if (state.getBlock() instanceof EngineControllerBlock) {
            return level.getBlockEntity(pos) instanceof EngineControllerBlockEntity engine ? engine : null;
        }
        if (state.getBlock() instanceof EnginePortBlock) {
            return EnginePortBlock.owner(level, pos, state);
        }
        if (level.getBlockEntity(pos) instanceof MultiblockPartBlockEntity part) {
            return part.controller() instanceof EngineControllerBlockEntity engine ? engine : null;
        }
        return null;
    }

    /** Whether {@code pos} is the engine block closest to {@code at} (ties: the lowest position wins). */
    static boolean isNearestEngineBlock(EngineControllerBlockEntity engine, BlockPos pos, Vec3 at) {
        BlockPos origin = engine.getBlockPos();
        BlockPos best = origin;
        double bestSq = Vec3.atCenterOf(origin).distanceToSqr(at);
        for (MultiblockMember member : engine.definition().members()) {
            BlockPos p = StructureOrientation.toWorld(origin, engine.facing(), member.offset());
            double d = Vec3.atCenterOf(p).distanceToSqr(at);
            if (d < bestSq - 1e-9 || (Math.abs(d - bestSq) <= 1e-9 && p.asLong() < best.asLong())) {
                best = p;
                bestSq = d;
            }
        }
        return best.equals(pos);
    }
}
