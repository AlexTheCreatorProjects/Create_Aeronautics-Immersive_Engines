package net.alexthecreator.create_aeronautics_immersive_engines.multiblock;

import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Objects;
import java.util.function.Predicate;

/**
 * Stage 10 prototype hook (default: does nothing). Lets the client hide the chunk geometry of formed multiblock blocks
 * so that a unified visual can draw them instead. Only the render shape changes: the blocks stay real blocks with their
 * collision, outline, breaking, drops and identity. The predicate is installed by client code only
 * ({@code client/render/UnifiedEngineBody}); on a dedicated server it stays {@code false}.
 *
 * <p>{@code BlockStateBase#getRenderShape} is not cached, so the predicate is read whenever a chunk section is compiled.
 */
public final class FormedRenderHook {
    private static volatile Predicate<BlockState> hideChunkModel = state -> false;

    private FormedRenderHook() {
    }

    public static void install(Predicate<BlockState> predicate) {
        hideChunkModel = Objects.requireNonNull(predicate);
    }

    /** Render shape for a multiblock block: {@code normal}, or INVISIBLE while a unified visual draws it. */
    public static RenderShape renderShape(BlockState state, RenderShape normal) {
        return normal == RenderShape.MODEL && hideChunkModel.test(state) ? RenderShape.INVISIBLE : normal;
    }
}
