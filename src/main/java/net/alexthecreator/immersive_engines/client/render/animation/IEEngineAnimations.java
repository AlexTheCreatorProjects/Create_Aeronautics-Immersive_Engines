package net.alexthecreator.immersive_engines.client.render.animation;

import net.alexthecreator.immersive_engines.multiblock.IEMultiblocks;
import net.minecraft.core.Direction;

/**
 * CLIENT ONLY. This mod's engine animations, declared through {@link EngineFlywheelApi}. Called once from the client
 * mod constructor (before models are baked). Add new moving parts here.
 */
public final class IEEngineAnimations {
    private IEEngineAnimations() {
    }

    public static void register() {
        // The diesel I4 (Prerelease11) uses the gasoline I4's formed model for now (TEMPORARY), so the same pulley.
        for (var engine : java.util.List.of(IEMultiblocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE, IEMultiblocks.SIMPLE_4_STROKE_I4_DIESEL_ENGINE)) {
            EngineFlywheelApi.engine(engine.id())
                    .visualSpeed(EngineFlywheelApi.DEFAULT_VISUAL_SPEED)
                    // TEMPORARY example: the crank pulley on the front cover turns with the crankshaft.
                    // Pivot must match the disc centre in IEBlockStateProvider (8, 4) and sit in front of the cover (z 3).
                    .part("block/formed/i4/moving/crank_pulley", 0, 0, 0)
                    .spinWithCrank(8, 4, 3, Direction.Axis.Z, 1.0F)
                    .add();
        }
        // Turbofan (Prerelease12.5): the fan in the intake duct (left end, layout right −1) turns with the spool, slowed down
        // for the eye. Pivot = centre of the 2×2 face (10, 16, 16 px in that cell), axis X (along the engine).
        EngineFlywheelApi.engine(IEMultiblocks.TURBOFAN.id())
                .visualSpeed(EngineFlywheelApi.DEFAULT_VISUAL_SPEED)
                .part("block/formed/turbofan/moving/fan", -1, 0, 0)
                .spinWithCrank(10, 16, 16, Direction.Axis.X, 0.15F)
                .add();
    }
}
