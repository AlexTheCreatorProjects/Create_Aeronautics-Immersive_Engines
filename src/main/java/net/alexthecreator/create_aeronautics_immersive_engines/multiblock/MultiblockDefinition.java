package net.alexthecreator.create_aeronautics_immersive_engines.multiblock;

import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Data-only description of a multiblock: its controller block and required members.
 * Validation/formation mechanics live in {@link StructureValidator} and {@link MultiblockFormation}.
 *
 * @param allowsVertical the controller may also face UP/DOWN (its block uses the 6-way {@code facing} property);
 *                       only the gigantic propeller sets this. Default false: horizontal controllers only.
 */
public record MultiblockDefinition(ResourceLocation id, Supplier<? extends Block> controller, List<MultiblockMember> members,
                                   boolean allowsVertical) {

    public MultiblockDefinition(ResourceLocation id, Supplier<? extends Block> controller, List<MultiblockMember> members) {
        this(id, controller, members, false);
    }

    public MultiblockDefinition {
        members = List.copyOf(members);
        for (MultiblockMember member : members) {
            if (member.offset().equals(Vec3i.ZERO)) {
                throw new IllegalArgumentException(id + ": (0,0,0) is reserved for the controller");
            }
        }
        if (members.stream().map(MultiblockMember::offset).distinct().count() != members.size()) {
            throw new IllegalArgumentException(id + ": duplicate member offsets");
        }
    }

    public List<Vec3i> offsets() {
        return members.stream().map(MultiblockMember::offset).toList();
    }

    /**
     * Slot of member {@code memberIndex} when it holds {@code block}: its position in {@link #memberIndicesFor}
     * (0 = first member, in declaration order, that accepts this block type). Stable as long as the layout's member
     * order does not change.
     */
    public int slotOf(int memberIndex, Block block) {
        return Math.max(0, memberIndicesFor(block).indexOf(memberIndex));
    }

    /** Inverse of {@link #slotOf}: the member a block of this type in {@code slot} fills, or null. */
    public MultiblockMember memberForSlot(Block block, int slot) {
        List<Integer> indices = memberIndicesFor(block);
        return slot >= 0 && slot < indices.size() ? members.get(indices.get(slot)) : null;
    }

    /** Indices of members that accept {@code block}. */
    public List<Integer> memberIndicesFor(Block block) {
        List<Integer> result = new ArrayList<>();
        for (int i = 0; i < members.size(); i++) {
            if (members.get(i).accepts(block)) {
                result.add(i);
            }
        }
        return result;
    }
}
