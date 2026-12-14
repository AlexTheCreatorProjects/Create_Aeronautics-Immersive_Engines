package net.alexthecreator.immersive_engines.block.entity;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.alexthecreator.immersive_engines.block.custom.EnginePortBlock;
import net.alexthecreator.immersive_engines.block.custom.EnginePortKind;
import net.alexthecreator.immersive_engines.block.custom.EnginePortMode;
import net.alexthecreator.immersive_engines.multiblock.MultiblockFormation;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;

import java.util.List;
import java.util.Locale;

/**
 * Engine Port block entity: holds the port's {@link EnginePortKind} (what it is formed into). It also exists because Create's fluid pipes only connect to (and
 * pumps only push into) positions that have a block entity ({@code FluidPropagator.hasFluidCapability} in Create
 * 6.0.10); the port's fluid/energy handlers are still the block capabilities in {@link IECapabilities}.
 *
 * <p>A Create {@link SmartBlockEntity} (Create is required) with no behaviours, so that with Create: Power Grid
 * installed the block entity type creates {@code compat/powergrid/ElectricEnginePortBlockEntity} instead, which adds
 * Power Grid's electric and thermal behaviours (wire terminals for the 12 V starter circuit). It only ticks then.
 *
 * <p>Prerelease7: Create goggles show the port's mode and sub-mode (from the blockstate), or for a Radiator port its
 * role and the radiator's tank behind it.
 */
public class EnginePortBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
    /** Client model data: the port's kind, which picks its formed look (see {@code EnginePortBakedModel}). */
    public static final ModelProperty<EnginePortKind> KIND = new ModelProperty<>();

    private EnginePortKind kind = EnginePortKind.ENGINE;

    public EnginePortBlockEntity(BlockPos pos, BlockState state) {
        this(IEBlockEntities.ENGINE_PORT.get(), pos, state);
    }

    protected EnginePortBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }

    /** What the port is formed into (meaningful only while formed; {@link EnginePortKind#ENGINE} otherwise). */
    public EnginePortKind kind() {
        return kind;
    }

    /** Sets the kind on formation (server); saved, and synced so the client picks the matching formed look. */
    public void setKind(EnginePortKind kind) {
        if (this.kind != kind) {
            this.kind = kind;
            setChanged();
            sendData();
        }
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putString("Kind", kind.getSerializedName());
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        EnginePortKind next = EnginePortKind.byName(tag.getString("Kind"));
        boolean changed = next != kind;
        kind = next;
        if (changed && clientPacket && level != null && level.isClientSide) {
            requestModelDataUpdate();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 8);
        }
    }

    @Override
    public ModelData getModelData() {
        return ModelData.builder().with(KIND, kind).build();
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        BlockState state = getBlockState();
        GoggleLines.title(tooltip, state.getBlock().getName());
        if (!MultiblockFormation.isFormed(state)) {
            GoggleLines.line(tooltip, 1, Component.translatable(GoggleLines.KEY + "port.not_formed"), ChatFormatting.GRAY);
            return true;
        }
        if (kind.isGearbox()) {
            GoggleLines.line(tooltip, 1, Component.translatable(GoggleLines.KEY + "port.gearbox"), ChatFormatting.GRAY);
            return true;
        }
        if (kind == EnginePortKind.RADIATOR) {
            addRadiatorLines(tooltip, state);
            return true;
        }
        EnginePortMode mode = state.getValue(EnginePortBlock.MODE);
        String group = mode.group().name().toLowerCase(Locale.ROOT);
        GoggleLines.line(tooltip, 1, Component.translatable(GoggleLines.KEY + "port.mode",
                Component.translatable(GoggleLines.KEY + "port.group." + group)), ChatFormatting.GOLD);
        if (mode.group().hasSubModes()) {
            GoggleLines.line(tooltip, 2, Component.translatable(GoggleLines.KEY + "port.submode." + mode.getSerializedName()),
                    ChatFormatting.YELLOW);
        }
        return true;
    }

    private void addRadiatorLines(List<Component> tooltip, BlockState state) {
        if (level != null
                && MultiblockFormation.findOwner(level, worldPosition, state, null) instanceof MultiblockFormation.OwnerLookup.Found found
                && found.controller() instanceof RadiatorControllerBlockEntity radiator) {
            RadiatorControllerBlockEntity.PortRole role = radiator.portRole(worldPosition);
            if (role != RadiatorControllerBlockEntity.PortRole.NONE) {
                boolean input = role == RadiatorControllerBlockEntity.PortRole.INPUT;
                GoggleLines.line(tooltip, 1, Component.translatable(GoggleLines.KEY + (input ? "port.radiator_in" : "port.radiator_out")),
                        input ? ChatFormatting.GOLD : ChatFormatting.AQUA);
                radiator.addTankLine(tooltip, role);
                return;
            }
        }
        GoggleLines.line(tooltip, 1, Component.translatable(GoggleLines.KEY + "port.radiator"), ChatFormatting.GRAY);
    }
}
