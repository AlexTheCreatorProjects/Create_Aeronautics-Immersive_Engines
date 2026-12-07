package net.alexthecreator.create_aeronautics_immersive_engines.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visual.DynamicVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.engine_room.flywheel.lib.visual.AbstractBlockEntityVisual;
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.client.render.animation.EngineAnimationContext;
import net.alexthecreator.create_aeronautics_immersive_engines.client.render.animation.EngineFlywheelApi;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.MultiblockFormation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/**
 * CLIENT ONLY. Stage 9 prototype: the engine's moving parts ({@link EngineFlywheelApi}) as Flywheel 1.0.6 instances
 * instead of per-frame block-entity rendering. Same table, same models, same transform ({@link MovingPartTransform})
 * as the fallback {@link EngineAnimationRenderer}; only the drawing path differs.
 *
 * <p>Lifecycle (verified in Flywheel 1.0.6 sources): created when the controller's chunk section is compiled with a
 * visualization backend on; {@link #beginFrame} runs every frame (possibly off the main thread, never at the same time
 * as a level tick) and only touches this visual's own instances; deleted on unload/removal and recreated on resource
 * or renderer reload. The block state is read live each frame, so forming/unforming hides/shows the parts without
 * recreating the visual. Registered by {@link EngineVisuals} only when the client config enables it.
 */
public class EngineMovingPartsVisual extends AbstractBlockEntityVisual<EngineControllerBlockEntity> implements SimpleDynamicVisual {
    private final EngineFlywheelApi.EngineAnimations animations;
    private final List<EngineFlywheelApi.MovingPart> parts;
    private final TransformedInstance[] instances;
    private final PoseStack poseStack = new PoseStack();
    @Nullable
    private Direction litFacing;
    /** Per part: currently drawn (formed and the part's own visibility rule). */
    private final boolean[] shown;

    public EngineMovingPartsVisual(VisualizationContext ctx, EngineControllerBlockEntity controller, float partialTick) {
        super(ctx, controller, partialTick);
        animations = EngineFlywheelApi.animationsFor(controller.definition().id());
        parts = animations.parts();
        shown = new boolean[parts.size()];
        instances = new TransformedInstance[parts.size()];
        for (int i = 0; i < parts.size(); i++) {
            PartialModel model = PartialModel.of(parts.get(i).model().id());
            instances[i] = instancerProvider().instancer(InstanceTypes.TRANSFORMED, Models.partial(model)).createInstance();
            shown[i] = true;
        }
        animate(partialTick);
    }

    @Override
    public void beginFrame(DynamicVisual.Context ctx) {
        if (!doDistanceLimitThisFrame(ctx)) {
            animate(ctx.partialTick());
        }
    }

    private void animate(float partialTick) {
        BlockState state = blockEntity.getBlockState();
        boolean formed = MultiblockFormation.isFormed(state) && state.hasProperty(BlockStateProperties.HORIZONTAL_FACING);
        EngineAnimationContext ctx = formed ? EngineAnimationContext.of(blockEntity, partialTick, animations.visualSpeed()) : null;
        Direction facing = formed ? state.getValue(BlockStateProperties.HORIZONTAL_FACING) : null;
        if (formed && facing != litFacing) {
            relightParts(facing);
        }
        BlockPos origin = getVisualPosition();
        for (int i = 0; i < instances.length; i++) {
            boolean show = formed && parts.get(i).visible().test(ctx);
            if (show != shown[i]) {
                shown[i] = show;
                instances[i].setVisible(show);
            }
            if (!show) {
                continue;
            }
            poseStack.pushPose();
            poseStack.translate(origin.getX(), origin.getY(), origin.getZ());
            MovingPartTransform.apply(poseStack, facing, parts.get(i), ctx);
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
    }

    @Override
    public void updateLight(float partialTick) {
        BlockState state = blockEntity.getBlockState();
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            relightParts(state.getValue(BlockStateProperties.HORIZONTAL_FACING));
        }
    }

    /** Light updates must come from every section a part sits in, not only the controller's. */
    @Override
    public void setSectionCollector(SectionCollector sectionCollector) {
        lightSections = sectionCollector;
        LongSet sections = new LongOpenHashSet();
        sections.add(SectionPos.asLong(pos));
        if (blockState.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            Direction facing = blockState.getValue(BlockStateProperties.HORIZONTAL_FACING);
            for (EngineFlywheelApi.MovingPart part : parts) {
                sections.add(SectionPos.asLong(pos.offset(MovingPartTransform.slotOffset(facing, part))));
            }
        }
        sectionCollector.sections(sections);
    }

    @Override
    public void collectCrumblingInstances(Consumer<@Nullable Instance> consumer) {
        for (TransformedInstance instance : instances) {
            consumer.accept(instance);
        }
    }

    @Override
    protected void _delete() {
        for (TransformedInstance instance : instances) {
            instance.delete();
        }
    }
}
