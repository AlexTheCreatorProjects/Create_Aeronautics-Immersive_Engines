package net.alexthecreator.create_aeronautics_immersive_engines.engine;

import net.alexthecreator.create_aeronautics_immersive_engines.block.ModBlocks;
import net.minecraft.world.level.block.Block;

import java.util.Optional;

/** Maps engine controller blocks to their engine runtime (Minecraft-side glue; the engine classes stay pure Java). */
public final class ModEngineTypes {
    private ModEngineTypes() {
    }

    public static Optional<EngineController> create(Block controllerBlock) {
        if (controllerBlock == ModBlocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE_CONTROLLER.get()) {
            return Optional.of(new SparkIgnitionEngineController(EngineDefinitions.GASOLINE_I4));
        }
        return Optional.empty();
    }
}
