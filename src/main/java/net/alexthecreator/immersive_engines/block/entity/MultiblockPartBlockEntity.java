package net.alexthecreator.immersive_engines.block.entity;

import net.alexthecreator.immersive_engines.block.custom.MultiblockPartBlock;
import net.alexthecreator.immersive_engines.multiblock.IEMultiblocks;
import net.alexthecreator.immersive_engines.multiblock.MultiblockController;
import net.alexthecreator.immersive_engines.multiblock.MultiblockDefinition;
import net.alexthecreator.immersive_engines.multiblock.MultiblockMember;
import net.alexthecreator.immersive_engines.multiblock.StructureOrientation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.jetbrains.annotations.Nullable;

/**
 * The small block entity of a {@link MultiblockPartBlock} (Prerelease10.3): which multiblock it belongs to and its
 * controller-local offset {@code (right, up, back)}. The structure facing is the part's blockstate {@code facing}, so
 * rotations (structure templates, Sable ship disassembly) stay correct although block-entity data is never rotated.
 * From these three the part knows its controller and its original block (the structure file's state).
 *
 * <p>Synced to clients (chunk data + update packet) for rendering: {@link #getModelData()} tells the part model which
 * cell of the split model (or which original block model) to draw.
 */
public class MultiblockPartBlockEntity extends BlockEntity {
    /** Client model data: what this part draws. */
    public static final ModelProperty<PartInfo> PART = new ModelProperty<>();

    /** Multiblock id, offset, and the original block state in world orientation (null if unknown). */
    public record PartInfo(ResourceLocation multiblock, Vec3i offset, @Nullable BlockState original) {
    }

    @Nullable
    private ResourceLocation multiblock;
    private Vec3i offset = Vec3i.ZERO;

    public MultiblockPartBlockEntity(BlockPos pos, BlockState state) {
        super(IEBlockEntities.MULTIBLOCK_PART.get(), pos, state);
    }

    /** Set once, right after the part replaced its original block. */
    public void setup(ResourceLocation multiblock, Vec3i offset) {
        this.multiblock = multiblock;
        this.offset = offset;
        setChanged();
    }

    @Nullable
    public ResourceLocation multiblockId() {
        return multiblock;
    }

    public Vec3i offset() {
        return offset;
    }

    @Nullable
    public MultiblockDefinition definition() {
        return multiblock == null ? null : IEMultiblocks.byId(multiblock).orElse(null);
    }

    public Direction facing() {
        return getBlockState().getValue(MultiblockPartBlock.FACING);
    }

    @Nullable
    public MultiblockMember member() {
        MultiblockDefinition def = definition();
        return def == null ? null : def.memberAt(offset);
    }

    /** The structure file's block at this position, in world orientation; null if unknown (no data yet). */
    @Nullable
    public BlockState originalState() {
        MultiblockMember member = member();
        return member == null ? null : member.stateFor(facing());
    }

    public BlockPos controllerPos() {
        return StructureOrientation.originFor(worldPosition, facing(), offset);
    }

    /** The formed controller owning this part (it must face the same way and own this definition), or null. */
    @Nullable
    public MultiblockController controller() {
        MultiblockDefinition def = definition();
        if (level == null || def == null) {
            return null;
        }
        BlockPos origin = controllerPos();
        if (!level.isLoaded(origin)) {
            return null;
        }
        BlockState state = level.getBlockState(origin);
        if (!state.is(def.controller().get()) || !net.alexthecreator.immersive_engines.multiblock.MultiblockFormation.isFormed(state)
                || net.alexthecreator.immersive_engines.multiblock.MultiblockFormation.controllerFacing(state) != facing()) {
            return null;
        }
        return level.getBlockEntity(origin) instanceof MultiblockController controller ? controller : null;
    }

    // ---------------------------------------------------------------- persistence + sync

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (multiblock != null) {
            tag.putString("Multiblock", multiblock.toString());
        }
        tag.putIntArray("Offset", new int[]{offset.getX(), offset.getY(), offset.getZ()});
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        multiblock = tag.contains("Multiblock") ? ResourceLocation.tryParse(tag.getString("Multiblock")) : null;
        int[] o = tag.getIntArray("Offset");
        offset = o.length == 3 ? new Vec3i(o[0], o[1], o[2]) : Vec3i.ZERO;
        if (level != null && level.isClientSide) {
            requestModelDataUpdate();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 8); // re-mesh with the new data
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        saveAdditional(tag, registries);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public ModelData getModelData() {
        if (multiblock == null) {
            return ModelData.EMPTY;
        }
        return ModelData.builder().with(PART, new PartInfo(multiblock, offset, originalState())).build();
    }
}
