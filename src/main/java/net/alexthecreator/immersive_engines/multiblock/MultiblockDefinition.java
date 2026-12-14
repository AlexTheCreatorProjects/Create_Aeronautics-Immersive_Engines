package net.alexthecreator.immersive_engines.multiblock;

import com.google.common.base.Suppliers;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * A multiblock: its controller, and its members read from its structure file ({@link MultiblockTemplate},
 * Prerelease10.2) plus the few roles only code knows (alternatives, formed pieces, formed replacements), declared with
 * {@link #builder}. The structure file is read on first use of {@link #members()} (after registration), from the mod
 * jar. Validation/formation mechanics live in {@link StructureValidator} and {@link MultiblockFormation}.
 */
public final class MultiblockDefinition {
    private final ResourceLocation id;
    private final Supplier<? extends Block> controller;
    private final boolean allowsVertical;
    private final Supplier<List<MultiblockMember>> members;
    private final Supplier<List<Vec3i>> offsets;

    private MultiblockDefinition(ResourceLocation id, Supplier<? extends Block> controller, boolean allowsVertical,
                                 Supplier<List<MultiblockMember>> members) {
        this.id = id;
        this.controller = controller;
        this.allowsVertical = allowsVertical;
        this.members = Suppliers.memoize(members::get);
        this.offsets = Suppliers.memoize(() -> members().stream().map(MultiblockMember::offset).toList());
    }

    public ResourceLocation id() {
        return id;
    }

    public Supplier<? extends Block> controller() {
        return controller;
    }

    /**
     * The controller may also face UP/DOWN (its block uses the 6-way {@code facing} property); only the gigantic
     * propeller sets this. Default false: horizontal controllers only.
     */
    public boolean allowsVertical() {
        return allowsVertical;
    }

    /** Every member except the controller, in structure-file order. */
    public List<MultiblockMember> members() {
        return members.get();
    }

    public List<Vec3i> offsets() {
        return offsets.get();
    }

    /** The member at a controller-local offset, or null. */
    @Nullable
    public MultiblockMember memberAt(Vec3i offset) {
        for (MultiblockMember member : members()) {
            if (member.offset().equals(offset)) {
                return member;
            }
        }
        return null;
    }

    /**
     * Slot of member {@code memberIndex} when it holds {@code block}: its position in {@link #memberIndicesFor}
     * (0 = first member, in structure-file order, that accepts this block type).
     */
    public int slotOf(int memberIndex, Block block) {
        return Math.max(0, memberIndicesFor(block).indexOf(memberIndex));
    }

    /** Inverse of {@link #slotOf}: the member a block of this type in {@code slot} fills, or null. */
    public MultiblockMember memberForSlot(Block block, int slot) {
        List<Integer> indices = memberIndicesFor(block);
        return slot >= 0 && slot < indices.size() ? members().get(indices.get(slot)) : null;
    }

    /** Indices of members that accept {@code block}. */
    public List<Integer> memberIndicesFor(Block block) {
        List<Integer> result = new ArrayList<>();
        List<MultiblockMember> all = members();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).accepts(block)) {
                result.add(i);
            }
        }
        return result;
    }

    @Override
    public String toString() {
        return "MultiblockDefinition[" + id + "]";
    }

    // ---------------------------------------------------------------- builder

    /** A definition whose structure file is {@code data/<id namespace>/structure/multiblock/<id path>.nbt}. */
    public static Builder builder(ResourceLocation id, Supplier<? extends Block> controller) {
        return new Builder(id, controller);
    }

    public static final class Builder {
        private final ResourceLocation id;
        private final Supplier<? extends Block> controller;
        private boolean vertical;
        private final Map<Vec3i, List<Supplier<? extends Block>>> alternatives = new HashMap<>();
        private final Map<Vec3i, Integer> pieceAt = new HashMap<>();
        private final List<Map.Entry<Supplier<? extends Block>, Integer>> pieceFor = new ArrayList<>();
        private final List<Map.Entry<Supplier<? extends Block>, Supplier<? extends Block>>> formedAs = new ArrayList<>();

        private Builder(ResourceLocation id, Supplier<? extends Block> controller) {
            this.id = id;
            this.controller = controller;
        }

        /** See {@link MultiblockDefinition#allowsVertical()}. */
        public Builder vertical() {
            vertical = true;
            return this;
        }

        /** {@code block} is also accepted (by type) at {@code offset}. */
        public Builder alternative(Vec3i offset, Supplier<? extends Block> block) {
            alternatives.computeIfAbsent(offset, o -> new ArrayList<>()).add(block);
            return this;
        }

        /** Formed piece of whatever block forms at {@code offset} (wins over {@link #piece(Supplier, int)}). */
        public Builder piece(Vec3i offset, int piece) {
            pieceAt.put(offset, piece);
            return this;
        }

        /** Formed piece of every member whose structure-file block is {@code block}. */
        public Builder piece(Supplier<? extends Block> block, int piece) {
            pieceFor.add(Map.entry(block, piece));
            return this;
        }

        /** Every {@code block} of the structure file is swapped for {@code formedBlock} while formed. */
        public Builder formedAs(Supplier<? extends Block> block, Supplier<? extends Block> formedBlock) {
            formedAs.add(Map.entry(block, formedBlock));
            return this;
        }

        public MultiblockDefinition build() {
            ResourceLocation template = ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "multiblock/" + id.getPath());
            return new MultiblockDefinition(id, controller, vertical, () -> members(template));
        }

        private List<MultiblockMember> members(ResourceLocation template) {
            List<MultiblockMember> result = new ArrayList<>();
            Set<Vec3i> seen = new HashSet<>();
            for (MultiblockTemplate.Entry entry : MultiblockTemplate.load(template, controller.get())) {
                Block block = entry.state().getBlock();
                int piece = pieceAt.getOrDefault(entry.offset(), 0);
                if (!pieceAt.containsKey(entry.offset())) {
                    for (Map.Entry<Supplier<? extends Block>, Integer> e : pieceFor) {
                        if (e.getKey().get() == block) {
                            piece = e.getValue();
                        }
                    }
                }
                Supplier<? extends Block> swap = null;
                for (Map.Entry<Supplier<? extends Block>, Supplier<? extends Block>> e : formedAs) {
                    if (e.getKey().get() == block) {
                        swap = e.getValue();
                    }
                }
                seen.add(entry.offset());
                result.add(new MultiblockMember(entry.offset(), entry.state(),
                        alternatives.getOrDefault(entry.offset(), List.of()), piece, swap));
            }
            // Roles declared in code must point at real positions of the file (catches an edited structure file).
            for (Vec3i offset : alternatives.keySet()) {
                require(seen, offset, template);
            }
            for (Vec3i offset : pieceAt.keySet()) {
                require(seen, offset, template);
            }
            return List.copyOf(result);
        }

        private static void require(Set<Vec3i> seen, Vec3i offset, ResourceLocation template) {
            if (!seen.contains(offset)) {
                throw new IllegalStateException(template + ": code declares a role at " + offset + ", but the structure file has no block there");
            }
        }
    }
}
