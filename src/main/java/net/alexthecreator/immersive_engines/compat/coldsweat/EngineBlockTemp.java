package net.alexthecreator.immersive_engines.compat.coldsweat;

import com.momosoftworks.coldsweat.api.temperature.block_temp.BlockTemp;
import com.momosoftworks.coldsweat.util.math.CSMath;
import net.alexthecreator.immersive_engines.block.custom.EngineControllerBlock;
import net.alexthecreator.immersive_engines.block.entity.EngineControllerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A formed engine as a Cold Sweat heat source (Prerelease11.2): the controller block radiates according to how much
 * hotter the engine is than the air around it. Cold Sweat units: 1 = 25 °C of felt temperature.
 * <ul>
 *   <li>Strength: {@value #MC_PER_KELVIN} per K above ambient, at most {@value #MAX_EFFECT} (≈ 25 °C felt right at
 *       a hot engine at full load; a warm idling engine ≈ 5–10 °C).</li>
 *   <li>Reach: full at ½ block, fading linearly to nothing at 3–7 blocks (hotter reaches further).</li>
 *   <li>Cold Sweat's own world-temperature probes (its dummy entities) are ignored, so the engine does not warm its own
 *       ambient temperature and heat itself up further.</li>
 * </ul>
 */
public class EngineBlockTemp extends BlockTemp {
    public static final double MC_PER_KELVIN = 0.4 / 25;
    public static final double MAX_EFFECT = 1.0;
    private static final String COLD_SWEAT_DUMMY_PREFIX = "com.momosoftworks.coldsweat.util.entity.Dummy";

    public EngineBlockTemp() {
        super(new Block[0]);
    }

    @Override
    public boolean hasBlock(Block block) {
        return block instanceof EngineControllerBlock;
    }

    @Override
    public double getTemperature(Level level, LivingEntity entity, BlockState state, BlockPos pos, double distance) {
        if (entity != null && entity.getClass().getName().startsWith(COLD_SWEAT_DUMMY_PREFIX)) {
            return 0;
        }
        if (!(level.getBlockEntity(pos) instanceof EngineControllerBlockEntity engine) || !engine.isFormed()) {
            return 0;
        }
        double excessK = engine.engineTemperatureC() - engine.ambientC();
        if (excessK <= 0) {
            return 0;
        }
        double effect = Math.min(MAX_EFFECT, excessK * MC_PER_KELVIN);
        double range = 3 + Math.min(4, excessK / 20);
        return CSMath.blend(effect, 0, distance, 0.5, range);
    }
}
