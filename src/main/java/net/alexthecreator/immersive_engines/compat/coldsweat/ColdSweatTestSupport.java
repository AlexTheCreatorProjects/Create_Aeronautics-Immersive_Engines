package net.alexthecreator.immersive_engines.compat.coldsweat;

import net.alexthecreator.immersive_engines.block.entity.EngineControllerBlockEntity;
import net.minecraft.world.entity.LivingEntity;

/** GameTest helpers that touch Cold Sweat classes; call only when {@link ColdSweatCompat#isLoaded()}. */
public final class ColdSweatTestSupport {
    private ColdSweatTestSupport() {
    }

    public static double ambientC(EngineControllerBlockEntity engine) {
        return ColdSweatHooks.ambientC(engine.getLevel(), engine.getBlockPos());
    }

    /** The heat the engine's controller gives {@code entity} at {@code distance}, Cold Sweat units. */
    public static double heat(EngineControllerBlockEntity engine, LivingEntity entity, double distance) {
        EngineBlockTemp temp = new EngineBlockTemp();
        if (!temp.hasBlock(engine.getBlockState().getBlock())) {
            return Double.NaN;
        }
        return temp.getTemperature(engine.getLevel(), entity, engine.getBlockState(), engine.getBlockPos(), distance);
    }
}
