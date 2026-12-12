package net.alexthecreator.immersive_engines.multiblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * World-side formation, validation and release of multiblocks. Server-side only.
 *
 * <p>Source of truth: the {@link #FORMED} blockstate property on the controller and on each member. Blockstates are
 * saved with the chunk and synchronized to clients by vanilla, so there is no separate formed flag to go stale and
 * the client never decides formation.
 *
 * <p>Chunk safety: positions in unloaded chunks are never read (that would force-load them) and never written.
 * An unloaded member makes a check {@code UNKNOWN}, which never unforms a structure.
 */
public final class MultiblockFormation {
    private MultiblockFormation() {
    }

    /** {@code none}, or the controller facing of the structure this block is formed into. See {@link FormedState}. */
    public static final EnumProperty<FormedState> FORMED = EnumProperty.create("formed", FormedState.class);
    public static final int MAX_PIECE = 3;
    /** Optional formed-model variant of a member block (see {@link MultiblockMember#piece}); 0 when not formed. */
    public static final IntegerProperty PIECE = IntegerProperty.create("piece", 0, MAX_PIECE);
    /** Highest {@link #SLOT} value; a definition may hold at most MAX_SLOT + 1 members of one slotted block type. */
    public static final int MAX_SLOT = 127; // 15 until Prerelease6 (Radiator: 24 Engine Casings), 31 until Prerelease7 (larger engines)
    /**
     * Which of the structure's positions for its block type a formed {@link SlottedMultiblockPart} fills (see
     * {@link MultiblockDefinition#slotOf}); selects its cell of a split engine model. 0 when not formed.
     */
    public static final IntegerProperty SLOT = IntegerProperty.create("slot", 0, MAX_SLOT);

    /** The controller's front: its HORIZONTAL_FACING, or its 6-way FACING (vertical-capable controllers), or null. */
    @Nullable
    public static Direction controllerFacing(BlockState state) {
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            return state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        }
        return state.hasProperty(BlockStateProperties.FACING) ? state.getValue(BlockStateProperties.FACING) : null;
    }

    public static boolean isFormed(BlockState state) {
        return state.hasProperty(FORMED) && state.getValue(FORMED).isFormed();
    }

    /**
     * Rotates the engine facing stored in {@link #FORMED} together with the block (structure templates, and Sable
     * ship disassembly, which re-places every block with {@code state.rotate(rotation)}). Call from {@code Block#rotate}.
     */
    public static BlockState rotateFormed(BlockState state, Rotation rotation) {
        if (!isFormed(state)) {
            return state;
        }
        return state.setValue(FORMED, FormedState.of(rotation.rotate(state.getValue(FORMED).facing())));
    }

    /** Mirrors the engine facing stored in {@link #FORMED}. Call from {@code Block#mirror} of blocks without FACING. */
    public static BlockState mirrorFormed(BlockState state, Mirror mirror) {
        if (!isFormed(state)) {
            return state;
        }
        return state.setValue(FORMED, FormedState.of(mirror.mirror(state.getValue(FORMED).facing())));
    }

    public sealed interface FormResult {
        record Formed() implements FormResult {
        }

        record AlreadyFormed() implements FormResult {
        }

        /** {@code found} is the state currently at {@code pos}. */
        record Mismatch(MultiblockMember expected, BlockPos pos, BlockState found) implements FormResult {
        }

        /** The right block is at {@code pos}, but it faces {@code actual} instead of {@code required}. */
        record WrongOrientation(MultiblockMember member, BlockPos pos, Direction required, Direction actual) implements FormResult {
        }

        record Unloaded(BlockPos pos) implements FormResult {
        }

        record MemberInUse(BlockPos pos, BlockPos otherController) implements FormResult {
        }
    }

    // ---------------------------------------------------------------- validation

    public static StructureValidator.Result validate(Level level, BlockPos origin, Direction facing, MultiblockDefinition def) {
        List<MultiblockMember> members = def.members();
        return StructureValidator.validate(def.offsets(), origin, facing, (index, pos) -> {
            if (!level.isLoaded(pos)) {
                return StructureValidator.PositionStatus.UNLOADED;
            }
            return members.get(index).matches(level.getBlockState(pos), facing)
                    ? StructureValidator.PositionStatus.MATCH
                    : StructureValidator.PositionStatus.MISMATCH;
        });
    }

    /** A member position that does not hold an acceptable block: {@code missing} = empty (air or replaceable). */
    public record Problem(BlockPos pos, boolean missing) {
    }

    /**
     * Every loaded member position of the structure the controller at {@code origin} would form that does not match
     * (for the in-world highlight; {@link #tryForm} reports only the first). Empty if the controller has no usable facing.
     */
    public static List<Problem> problems(Level level, BlockPos origin, MultiblockDefinition def) {
        Direction facing = controllerFacing(level.getBlockState(origin));
        List<Problem> problems = new java.util.ArrayList<>();
        if (facing == null || (!facing.getAxis().isHorizontal() && !def.allowsVertical())) {
            return problems;
        }
        for (MultiblockMember member : def.members()) {
            BlockPos pos = StructureOrientation.toWorld(origin, facing, member.offset());
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (!member.matches(state, facing)) {
                problems.add(new Problem(pos, state.isAir() || state.canBeReplaced()));
            }
        }
        return problems;
    }

    // ---------------------------------------------------------------- forming

    public static FormResult tryForm(Level level, BlockPos origin, MultiblockDefinition def) {
        BlockState controllerState = level.getBlockState(origin);
        if (isFormed(controllerState)) {
            return new FormResult.AlreadyFormed();
        }
        Direction facing = controllerFacing(controllerState);
        if (facing == null || (!facing.getAxis().isHorizontal() && !def.allowsVertical())) {
            throw new IllegalStateException(def.id() + ": controller " + controllerState + " has no usable facing");
        }

        StructureValidator.Result result = validate(level, origin, facing, def);
        switch (result.outcome()) {
            case INVALID -> {
                MultiblockMember member = def.members().get(result.memberIndex());
                BlockState found = level.getBlockState(result.pos());
                // Right part, wrong way round: say so explicitly instead of a generic mismatch.
                if (member.matchesBlock(found) && member.requiredFacing() != null) {
                    if (found.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
                        return new FormResult.WrongOrientation(member, result.pos(),
                                member.requiredFacing().resolve(facing), found.getValue(BlockStateProperties.HORIZONTAL_FACING));
                    }
                    if (found.hasProperty(BlockStateProperties.FACING)) {
                        return new FormResult.WrongOrientation(member, result.pos(),
                                member.requiredFacing().resolve(facing), found.getValue(BlockStateProperties.FACING));
                    }
                }
                return new FormResult.Mismatch(member, result.pos(), found);
            }
            case UNKNOWN -> {
                return new FormResult.Unloaded(result.pos());
            }
            case VALID -> {
            }
        }

        // Prevent two controllers sharing a part. A part that is FORMED but has no live owner is stale and may be claimed.
        for (MultiblockMember member : def.members()) {
            BlockPos pos = StructureOrientation.toWorld(origin, facing, member.offset());
            BlockState state = level.getBlockState(pos);
            if (isFormed(state)) {
                OwnerLookup owner = findOwner(level, pos, state, origin);
                if (owner instanceof OwnerLookup.Found found) {
                    return new FormResult.MemberInUse(pos, found.controllerPos());
                }
            }
        }

        for (int i = 0; i < def.members().size(); i++) {
            MultiblockMember member = def.members().get(i);
            BlockPos pos = StructureOrientation.toWorld(origin, facing, member.offset());
            if (member.formedAs() != null && !level.getBlockState(pos).is(member.formedAs().get())) {
                level.setBlock(pos, member.formedAs().get().defaultBlockState(), Block.UPDATE_ALL); // e.g. Andesite → Gearbox Casing
            }
            setFormed(level, pos, FormedState.of(facing), member.piece(), def.slotOf(i, level.getBlockState(pos).getBlock()));
        }
        setFormed(level, origin, FormedState.of(facing), 0, 0);
        refreshMembers(level, origin, facing, def);
        return new FormResult.Formed();
    }

    /**
     * Members are formed before the controller, so their neighbour updates ran while no formed owner existed yet: a
     * Create pipe next to a port then saw no fluid capability and stayed unconnected (Prerelease7 fix). Once the
     * controller is formed, refresh capability caches and neighbours (pipe rims via shape updates, flows via neighbour
     * updates) around every member that has a block entity (only those carry capabilities).
     */
    private static void refreshMembers(Level level, BlockPos origin, Direction facing, MultiblockDefinition def) {
        for (MultiblockMember member : def.members()) {
            BlockPos pos = StructureOrientation.toWorld(origin, facing, member.offset());
            BlockState state = level.getBlockState(pos);
            if (!state.hasBlockEntity()) {
                continue;
            }
            level.invalidateCapabilities(pos);
            state.updateNeighbourShapes(level, pos, Block.UPDATE_ALL);
            level.updateNeighborsAt(pos, state.getBlock());
        }
    }

    // ---------------------------------------------------------------- releasing

    /**
     * Clears FORMED on the controller (if still present) and on every loaded member that still holds the expected
     * block. Members in unloaded chunks are left untouched; they heal themselves later (see {@link MultiblockParts}).
     *
     * @param facing the facing the structure was formed with (pass the OLD facing if the controller is being removed)
     */
    public static void release(Level level, BlockPos origin, Direction facing, MultiblockDefinition def) {
        // Controller first: member changes below then find no formed owner, so they cannot trigger a re-check.
        if (level.getBlockState(origin).is(def.controller().get())) {
            setFormed(level, origin, FormedState.NONE, 0, 0);
        }
        for (MultiblockMember member : def.members()) {
            BlockPos pos = StructureOrientation.toWorld(origin, facing, member.offset());
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (member.formedAs() != null && state.is(member.formedAs().get())) {
                level.setBlock(pos, member.block().get().defaultBlockState(), Block.UPDATE_ALL); // swap back
            } else if (member.matchesBlock(state)) {
                setFormed(level, pos, FormedState.NONE, 0, 0);
            }
        }
    }

    private static void setFormed(Level level, BlockPos pos, FormedState formed, int piece, int slot) {
        BlockState state = level.getBlockState(pos);
        if (!state.hasProperty(FORMED)) {
            return;
        }
        BlockState next = state.setValue(FORMED, formed);
        if (next.hasProperty(PIECE)) {
            next = next.setValue(PIECE, piece);
        }
        if (next.hasProperty(SLOT)) {
            if (slot > MAX_SLOT) {
                throw new IllegalStateException("Multiblock layout has more than " + (MAX_SLOT + 1) + " members of " + state.getBlock());
            }
            next = next.setValue(SLOT, slot);
        }
        if (next != state) {
            level.setBlock(pos, next, Block.UPDATE_ALL);
        }
    }

    // ---------------------------------------------------------------- owner lookup

    public sealed interface OwnerLookup {
        record Found(BlockPos controllerPos, MultiblockController controller) implements OwnerLookup {
        }

        /** No loaded candidate owns the part, but some candidate controller position is unloaded. */
        record Unknown() implements OwnerLookup {
        }

        record None() implements OwnerLookup {
        }
    }

    /**
     * Finds the formed controller whose structure contains {@code partPos} as a member requiring {@code partState}'s block.
     * If the part itself is formed, only controllers facing its recorded formed direction are considered.
     * Bounded: for each definition, (members requiring this block) x 4 facings candidate positions are checked.
     *
     * @param ignoreController a controller position to skip (the one currently forming), or null
     */
    public static OwnerLookup findOwner(Level level, BlockPos partPos, BlockState partState, @Nullable BlockPos ignoreController) {
        Block partBlock = partState.getBlock();
        Direction formedFacing = partState.hasProperty(FORMED) ? partState.getValue(FORMED).facing() : null;
        boolean anyUnloaded = false;
        for (MultiblockDefinition def : IEMultiblocks.all()) {
            List<Integer> indices = def.memberIndicesFor(partBlock);
            if (indices.isEmpty()) {
                continue;
            }
            for (StructureOrientation.Candidate candidate : StructureOrientation.candidateOrigins(partPos, def.offsets(), indices, def.allowsVertical())) {
                BlockPos origin = candidate.origin();
                if (origin.equals(ignoreController) || (formedFacing != null && candidate.facing() != formedFacing)) {
                    continue;
                }
                if (!level.isLoaded(origin)) {
                    anyUnloaded = true;
                    continue;
                }
                BlockState state = level.getBlockState(origin);
                if (state.is(def.controller().get())
                        && isFormed(state)
                        && controllerFacing(state) == candidate.facing()
                        && level.getBlockEntity(origin) instanceof MultiblockController controller) {
                    return new OwnerLookup.Found(origin, controller);
                }
            }
        }
        return anyUnloaded ? new OwnerLookup.Unknown() : new OwnerLookup.None();
    }
}
