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
 */
public record MultiblockDefinition(ResourceLocation id, Supplier<? extends Block> controller, List<MultiblockMember> members) {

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

    /** Indices of members that require {@code block}. */
    public List<Integer> memberIndicesFor(Block block) {
        List<Integer> result = new ArrayList<>();
        for (int i = 0; i < members.size(); i++) {
            if (members.get(i).block().get() == block) {
                result.add(i);
            }
        }
        return result;
    }
}
