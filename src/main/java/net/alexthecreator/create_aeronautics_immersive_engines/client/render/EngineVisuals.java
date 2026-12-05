package net.alexthecreator.create_aeronautics_immersive_engines.client.render;

import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.IEBlockEntities;
import net.alexthecreator.create_aeronautics_immersive_engines.config.IEClientConfig;

/**
 * CLIENT ONLY. Registers the Flywheel visual for the engine controller's moving parts (Stage 9 prototype), the same
 * way {@code compat/create/client/CreateClientCompat} registers the converter visual. Flywheel ships with Create, a
 * required dependency, so its classes are always present on the client; this class is never loaded on a server.
 *
 * <p>When visualization is unavailable (Flywheel backend "off", or a level Flywheel does not support) Flywheel does not
 * take the block entity and {@link EngineAnimationRenderer} draws the parts as before. With
 * {@code render.flywheelMovingParts = false} the visualizer is not registered at all (restart needed).
 */
public final class EngineVisuals {
    private EngineVisuals() {
    }

    /** Call on the main thread during client setup ({@code FMLClientSetupEvent#enqueueWork}). */
    public static void register() {
        if (!IEClientConfig.flywheelMovingParts()) {
            return;
        }
        SimpleBlockEntityVisualizer.builder(IEBlockEntities.ENGINE_CONTROLLER.get())
                .factory(EngineMovingPartsVisual::new)
                .skipVanillaRender(be -> true)
                .apply();
        UnifiedEngineBody.installHook(); // Stage 10 prototype; hides nothing unless render.unifiedEnginePrototype = true
    }
}
