package net.alexthecreator.create_aeronautics_immersive_engines.simulation.engine;

import net.alexthecreator.create_aeronautics_immersive_engines.block.IEBlocks;
import net.minecraft.world.level.block.Block;

import java.util.Optional;

/** Maps engine controller blocks to their engine runtime (Minecraft-side glue; the engine classes stay pure Java). */
public final class IEEngineTypes {
    private IEEngineTypes() {
    }

    public static Optional<EngineController> create(Block controllerBlock) {
        if (controllerBlock == IEBlocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE_CONTROLLER.get()) {
            return Optional.of(new SparkIgnitionEngineController(EngineDefinitions.GASOLINE_I4));
        }
        return Optional.empty();
    }
}
