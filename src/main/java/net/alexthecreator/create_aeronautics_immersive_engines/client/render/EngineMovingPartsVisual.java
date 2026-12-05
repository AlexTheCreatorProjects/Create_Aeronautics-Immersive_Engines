package net.alexthecreator.create_aeronautics_immersive_engines.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visual.DynamicVisual;
import dev.engine_room.flywheel.api.visual.TickableVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.engine_room.flywheel.lib.visual.AbstractBlockEntityVisual;
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual;
import dev.engine_room.flywheel.lib.visual.SimpleTickableVisual;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.config.IEClientConfig;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.MultiblockFormation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.List;
import java.util.function.Consumer;

/**
 * CLIENT ONLY. Stage 9: the engine's moving parts ({@link EngineMovingParts}) as Flywheel 1.0.6 instances
 * instead of per-frame block-entity rendering. Same table, same models, same transform ({@link MovingPartTransform})
 * as the fallback {@link EngineAnimationRenderer}; only the drawing path differs.
 *
 * <p>Lifecycle (verified in Flywheel 1.0.6 sources): created when the controller's chunk section is compiled with a
 * visualization backend on; {@link #beginFrame} runs every frame (possibly off the main thread, never at the same time
 * as a level tick) and only touches this visual's own instances; deleted on unload/removal and recreated on resource
 * or renderer reload. The block state is read live each frame, so forming/unforming hides/shows the parts without
 * recreating the visual. Registered by {@link EngineVisuals} only when the client config enables it.
 *
 * <p>Stage 10 prototype (config {@code render.unifiedEnginePrototype}, off by default): additionally draws the static
 * body ({@link UnifiedEngineBody}) and shakes body and moving parts together ({@link EngineVibration}).
 */
public class EngineMovingPartsVisual extends AbstractBlockEntityVisual<EngineControllerBlockEntity>
        implements SimpleDynamicVisual, SimpleTickableVisual {
    private final List<EngineMovingParts.MovingPart> parts;
    private final TransformedInstance[] instances;
    @Nullable
    private final UnifiedEngineBody body;
    private final PoseStack poseStack = new PoseStack();
    private final Vector3f shake = new Vector3f();
    @Nullable
    private Direction litFacing;
    private boolean visible = true;

    public EngineMovingPartsVisual(VisualizationContext ctx, EngineControllerBlockEntity controller, float partialTick) {
        super(ctx, controller, partialTick);
        parts = EngineMovingParts.partsFor(controller.definition().id());
        instances = new TransformedInstance[parts.size()];
        for (int i = 0; i < parts.size(); i++) {
            PartialModel model = PartialModel.of(parts.get(i).model().id());
            instances[i] = instancerProvider().instancer(InstanceTypes.TRANSFORMED, Models.partial(model)).createInstance();
        }
        body = IEClientConfig.unifiedEnginePrototype()
                ? new UnifiedEngineBody(level, pos, controller.definition(), instancerProvider(), (p, inst) -> relight(p, inst))
                : null;
        if (body != null) {
            body.tick(formedFacing());
        }
        animate(partialTick);
    }

    @Nullable
    private Direction formedFacing() {
        BlockState state = blockEntity.getBlockState();
        return MultiblockFormation.isFormed(state) && state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                ? state.getValue(BlockStateProperties.HORIZONTAL_FACING) : null;
    }

    @Override
    public void tick(TickableVisual.Context context) {
        if (body != null) {
            body.tick(formedFacing());
        }
    }

    @Override
    public void beginFrame(DynamicVisual.Context ctx) {
        if (!doDistanceLimitThisFrame(ctx)) {
            animate(ctx.partialTick());
        }
    }

    private void animate(float partialTick) {
        Direction facing = formedFacing();
        boolean formed = facing != null;
        if (formed != visible) {
            visible = formed;
            for (TransformedInstance instance : instances) {
                instance.setVisible(formed);
            }
        }
        if (!formed) {
            return;
        }
        if (facing != litFacing) {
            relightParts(facing);
        }
        double crankAngle = blockEntity.getCrankAngle(partialTick);
        BlockPos origin = getVisualPosition();
        if (body != null) {
            EngineVibration.offset(blockEntity.getClientState(), blockEntity.getClientLoad(), crankAngle, shake);
            body.place(poseStack, origin, facing, shake.x, shake.y, shake.z);
        } else {
            shake.zero();
        }
        for (int i = 0; i < instances.length; i++) {
            poseStack.pushPose();
            poseStack.translate(origin.getX() + shake.x, origin.getY() + shake.y, origin.getZ() + shake.z);
            MovingPartTransform.apply(poseStack, facing, parts.get(i), crankAngle);
            instances[i].setTransform(poseStack).setChanged();
            poseStack.popPose();
        }
    }

    /** Per-part flat light from the part's own slot (formed blocks do not block light), like the fallback renderer. */
    private void relightParts(Direction facing) {
        litFacing = facing;
        for (int i = 0; i < instances.length; i++) {
            relight(pos.offset(MovingPartTransform.slotOffset(facing, parts.get(i))), instances[i]);
        }
        if (body != null) {
            body.relight(facing);
        }
    }

    @Override
    public void updateLight(float partialTick) {
        BlockState state = blockEntity.getBlockState();
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            relightParts(state.getValue(BlockStateProperties.HORIZONTAL_FACING));
        }
    }

    /** Light updates must come from every section a part (and, with the prototype, a body piece) sits in. */
    @Override
    public void setSectionCollector(SectionCollector sectionCollector) {
        lightSections = sectionCollector;
        LongSet sections = new LongOpenHashSet();
        sections.add(SectionPos.asLong(pos));
        if (blockState.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            Direction facing = blockState.getValue(BlockStateProperties.HORIZONTAL_FACING);
            for (EngineMovingParts.MovingPart part : parts) {
                sections.add(SectionPos.asLong(pos.offset(MovingPartTransform.slotOffset(facing, part))));
            }
            if (body != null) {
                for (BlockPos piece : body.worldPositions(facing)) {
                    sections.add(SectionPos.asLong(piece));
                }
            }
        }
        sectionCollector.sections(sections);
    }

    @Override
    public void collectCrumblingInstances(Consumer<@Nullable Instance> consumer) {
        for (TransformedInstance instance : instances) {
            consumer.accept(instance);
        }
        if (body != null) {
            body.collectCrumbling(consumer);
        }
    }

    @Override
    protected void _delete() {
        for (TransformedInstance instance : instances) {
            instance.delete();
        }
        if (body != null) {
            body.delete();
        }
    }
}
