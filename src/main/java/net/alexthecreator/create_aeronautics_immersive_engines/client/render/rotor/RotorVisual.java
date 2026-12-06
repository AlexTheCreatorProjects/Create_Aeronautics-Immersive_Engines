package net.alexthecreator.create_aeronautics_immersive_engines.client.render.rotor;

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
import net.alexthecreator.create_aeronautics_immersive_engines.compat.sable.PropellerRotorHost;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * CLIENT ONLY. Spinning propeller rotor as Flywheel 1.0.6 instances (one per hub and blade segment, see
 * {@link RotorModels}). Purely visual: it reads the synced rotor kind, facing and blade angle and never affects
 * thrust. The rotor is rebuilt when its kind changes (rotor mounted/removed, housing formed/broken).
 *
 * <p>Flywheel culls each instance against its model's bounding sphere transformed by the instance pose (checked in
 * {@code flywheel:instance/cull/transformed.glsl}), so blade segments far from the block are culled correctly.
 * Light: one flat light value from the block at the rotor centre for the whole rotor.
 */
public class RotorVisual<T extends BlockEntity & PropellerRotorHost> extends AbstractBlockEntityVisual<T> implements SimpleDynamicVisual {
    private final PoseStack poseStack = new PoseStack();
    private final List<TransformedInstance> instances = new ArrayList<>();
    @Nullable
    private String kind;
    @Nullable
    private RotorModels.RotorLayout layout;
    @Nullable
    private Direction facing;

    public RotorVisual(VisualizationContext ctx, T blockEntity, float partialTick) {
        super(ctx, blockEntity, partialTick);
        animate(partialTick);
    }

    @Override
    public void beginFrame(DynamicVisual.Context ctx) {
        if (!doDistanceLimitThisFrame(ctx)) {
            animate(ctx.partialTick());
        }
    }

    private void animate(float partialTick) {
        String currentKind = blockEntity.rotorKind();
        Direction currentFacing = blockEntity.rotorFacing();
        if (!Objects.equals(currentKind, kind) || currentFacing != facing) {
            rebuild(currentKind, currentFacing);
        }
        if (layout == null) {
            return;
        }
        float angle = blockEntity.rotorAngle(partialTick);
        BlockPos origin = getVisualPosition();
        for (int i = 0; i < instances.size(); i++) {
            poseStack.pushPose();
            poseStack.translate(origin.getX(), origin.getY(), origin.getZ());
            RotorTransform.apply(poseStack, facing, layout, angle, i);
            instances.get(i).setTransform(poseStack).setChanged();
            poseStack.popPose();
        }
    }

    private void rebuild(@Nullable String newKind, Direction newFacing) {
        deleteInstances();
        kind = newKind;
        facing = newFacing;
        layout = RotorModels.layout(newKind);
        if (layout == null) {
            return;
        }
        PartialModel hub = PartialModel.of(layout.hub().id());
        PartialModel blade = PartialModel.of(layout.bladeSegment().id());
        instances.add(instancerProvider().instancer(InstanceTypes.TRANSFORMED, Models.partial(hub)).createInstance());
        int segments = layout.blades() * layout.segments();
        for (int i = 0; i < segments; i++) {
            instances.add(instancerProvider().instancer(InstanceTypes.TRANSFORMED, Models.partial(blade)).createInstance());
        }
        relightRotor();
    }

    private void relightRotor() {
        if (layout == null || facing == null) {
            return;
        }
        BlockPos lightPos = RotorTransform.lightPos(pos, facing, layout);
        for (TransformedInstance instance : instances) {
            relight(lightPos, instance);
        }
    }

    @Override
    public void updateLight(float partialTick) {
        relightRotor();
    }

    /** Light updates must also come from the section holding the rotor centre. */
    @Override
    public void setSectionCollector(SectionCollector sectionCollector) {
        lightSections = sectionCollector;
        LongSet sections = new LongOpenHashSet();
        sections.add(SectionPos.asLong(pos));
        RotorModels.RotorLayout possible = RotorModels.layout(blockEntity.rotorKind());
        if (possible != null) {
            sections.add(SectionPos.asLong(RotorTransform.lightPos(pos, blockEntity.rotorFacing(), possible)));
        }
        // The gigantic rotor may appear later (rotor mounted): its centre is at most 3 blocks in front.
        sections.add(SectionPos.asLong(pos.relative(blockEntity.rotorFacing(), 3)));
        sectionCollector.sections(sections);
    }

    @Override
    public void collectCrumblingInstances(Consumer<@Nullable Instance> consumer) {
        if (!instances.isEmpty()) {
            consumer.accept(instances.get(0)); // the hub
        }
    }

    private void deleteInstances() {
        for (TransformedInstance instance : instances) {
            instance.delete();
        }
        instances.clear();
    }

    @Override
    protected void _delete() {
        deleteInstances();
    }
}
