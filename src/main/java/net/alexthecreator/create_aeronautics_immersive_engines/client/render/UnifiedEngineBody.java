package net.alexthecreator.create_aeronautics_immersive_engines.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.engine_room.flywheel.api.backend.BackendManager;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.instance.InstancerProvider;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.lib.instance.FlatLit;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.model.baked.BakedModelBuilder;
import dev.engine_room.flywheel.lib.util.RendererReloadCache;
import net.alexthecreator.create_aeronautics_immersive_engines.block.IEBlocks;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.EnginePortBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.config.IEClientConfig;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.FormedRenderHook;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.IEMultiblocks;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.MultiblockDefinition;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.MultiblockFormation;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.MultiblockMember;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.StructureOrientation;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * CLIENT ONLY. <b>Stage 10 prototype, off by default</b> ({@code render.unifiedEnginePrototype}). Draws the formed I4's
 * static body from the controller's Flywheel visual instead of chunk geometry, so the whole engine can move as one
 * (vibration). The member blocks stay real blocks; only their render shape becomes INVISIBLE (via
 * {@link FormedRenderHook}) while this is active.
 *
 * <p>Each member slot shows exactly the baked blockstate model the chunk renderer would have used (same piece, same
 * rotation), read from the client level every tick. A slot is drawn only while its block is loaded, formed and hidden,
 * so an unformed, replaced or unloaded block never leaves a ghost piece.
 *
 * <p>Known regressions (why this is a prototype): breaking cracks are only drawn for the controller (vanilla draws
 * cracks only for {@code RenderShape.MODEL}; Flywheel only for the block entity's own position); light is flat per
 * block instead of smooth light/AO; if the controller's chunk is unloaded on the client but a member's is not, that
 * member is invisible.
 */
final class UnifiedEngineBody {
    /** Hide chunk geometry only with the prototype on and a live Flywheel backend (otherwise nobody would draw it). */
    static boolean isHidden(BlockState state) {
        return IEClientConfig.unifiedEnginePrototype() && BackendManager.isBackendOn() && isUnifiedI4Piece(state);
    }

    static void installHook() {
        FormedRenderHook.install(UnifiedEngineBody::isHidden);
    }

    /** Formed blocks that belong to an I4 (not the Engine Ports formed into a gearbox). */
    static boolean isUnifiedI4Piece(BlockState state) {
        if (!MultiblockFormation.isFormed(state)) {
            return false;
        }
        if (state.is(IEBlocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE_CONTROLLER.get())) {
            return true;
        }
        if (state.is(IEBlocks.ENGINE_PORT.get()) && EnginePortBlock.isGearboxPiece(state)) {
            return false;
        }
        for (MultiblockMember member : IEMultiblocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE.members()) {
            if (member.accepts(state.getBlock())) {
                return true;
            }
        }
        return false;
    }

    private static final RendererReloadCache<BlockState, Model> MODELS = new RendererReloadCache<>(state ->
            new BakedModelBuilder(Minecraft.getInstance().getBlockRenderer().getBlockModel(state)).build());

    private final Level level;
    private final BlockPos controllerPos;
    private final InstancerProvider instancers;
    /** The visual's own relight, so platform light redirects (Sable sub-levels) apply. */
    private final BiConsumer<BlockPos, FlatLit> relighter;
    /** Controller-relative slot offsets (index 0 = the controller itself). */
    private final List<Vec3i> slots = new ArrayList<>();
    private final BlockState[] shownStates;
    private final TransformedInstance[] instances;

    UnifiedEngineBody(Level level, BlockPos controllerPos, MultiblockDefinition definition, InstancerProvider instancers,
                      BiConsumer<BlockPos, FlatLit> relighter) {
        this.relighter = relighter;
        this.level = level;
        this.controllerPos = controllerPos;
        this.instancers = instancers;
        slots.add(Vec3i.ZERO);
        slots.addAll(definition.offsets());
        shownStates = new BlockState[slots.size()];
        instances = new TransformedInstance[slots.size()];
    }

    List<BlockPos> worldPositions(Direction facing) {
        List<BlockPos> positions = new ArrayList<>(slots.size());
        for (Vec3i slot : slots) {
            positions.add(StructureOrientation.toWorld(controllerPos, facing, slot));
        }
        return positions;
    }

    /** Once per tick: (re)create, swap or remove each slot's instance from the client block state. */
    void tick(@Nullable Direction facing) {
        for (int i = 0; i < slots.size(); i++) {
            BlockState state = null;
            BlockPos pos = facing == null ? null : StructureOrientation.toWorld(controllerPos, facing, slots.get(i));
            if (pos != null && level.isLoaded(pos)) {
                BlockState current = level.getBlockState(pos);
                if (isHidden(current)) {
                    state = current;
                }
            }
            if (state == shownStates[i]) {
                continue;
            }
            if (instances[i] != null) {
                instances[i].delete();
                instances[i] = null;
            }
            shownStates[i] = state;
            if (state != null) {
                instances[i] = instancers.instancer(InstanceTypes.TRANSFORMED, MODELS.get(state)).createInstance();
                relighter.accept(pos, instances[i]);
            }
        }
    }

    /** Every frame: place each piece at its slot, shifted by the engine's vibration offset (blocks). */
    void place(PoseStack poseStack, BlockPos visualPos, Direction facing, float dx, float dy, float dz) {
        for (int i = 0; i < slots.size(); i++) {
            if (instances[i] == null) {
                continue;
            }
            BlockPos rel = StructureOrientation.toWorld(BlockPos.ZERO, facing, slots.get(i));
            poseStack.pushPose();
            poseStack.translate(visualPos.getX() + rel.getX() + dx, visualPos.getY() + rel.getY() + dy,
                    visualPos.getZ() + rel.getZ() + dz);
            instances[i].setTransform(poseStack).setChanged();
            poseStack.popPose();
        }
    }

    void relight(Direction facing) {
        for (int i = 0; i < slots.size(); i++) {
            if (instances[i] != null) {
                relighter.accept(StructureOrientation.toWorld(controllerPos, facing, slots.get(i)), instances[i]);
            }
        }
    }

    void collectCrumbling(Consumer<@Nullable Instance> consumer) {
        consumer.accept(instances[0]); // the controller: Flywheel only asks for the block entity's own position
    }

    void delete() {
        for (int i = 0; i < instances.length; i++) {
            if (instances[i] != null) {
                instances[i].delete();
                instances[i] = null;
            }
            shownStates[i] = null;
        }
    }
}
