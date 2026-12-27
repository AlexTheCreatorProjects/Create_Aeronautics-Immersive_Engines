package net.alexthecreator.immersive_engines.multiblock;

import net.alexthecreator.immersive_engines.api.multiblock.RelativeFacing;
import net.alexthecreator.immersive_engines.block.IEBlocks;
import net.alexthecreator.immersive_engines.block.custom.EnginePortBlock;
import net.alexthecreator.immersive_engines.block.custom.EnginePortKind;
import net.alexthecreator.immersive_engines.block.custom.FormedMemberBlock;
import net.alexthecreator.immersive_engines.block.custom.MultiblockPartBlock;
import net.alexthecreator.immersive_engines.block.entity.EnginePortBlockEntity;
import net.alexthecreator.immersive_engines.block.entity.MultiblockPartBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Clearable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import com.simibubi.create.AllBlocks;

/**
 * World-side formation, validation and disassembly of multiblocks. Server-side only.
 *
 * <p><b>Immersive Engineering style:</b> forming turns every member into a
 * {@link MultiblockPartBlock} (block entity: multiblock + offset; blockstate: structure facing), except members that
 * keep their own function ({@link FormedMemberBlock}, i.e. the Engine Port), which only get {@link #FORMED}. The
 * controller keeps its block and gets {@link #FORMED}. Disassembly turns every part back into the exact block of the
 * structure file ({@link MultiblockMember#stateFor}); the controller takes over and gives back what the original
 * blocks held ({@link MultiblockController#absorbMember} / {@link MultiblockController#restoreMember}).
 *
 * <p>Chunk safety: positions in unloaded chunks are never read (that would force-load them) and never written.
 * An unloaded member makes a check {@code UNKNOWN}, which never unforms a structure; a part left behind in an
 * unloaded chunk turns itself back later ({@link #healOrphanedPart}).
 */
public final class MultiblockFormation {
    private MultiblockFormation() {
    }

    /** {@code none}, or the controller facing of the structure this block is formed into. See {@link FormedState}. */
    public static final EnumProperty<FormedState> FORMED = EnumProperty.create("formed", FormedState.class);
    /** Highest structure piece number ({@link MultiblockMember#piece}: an Engine Port's {@link EnginePortKind}). */
    public static final int MAX_PIECE = EnginePortKind.values().length - 1;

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

    /** Whether a member block is replaced by a Multiblock Part when formed (everything but {@link FormedMemberBlock}s). */
    public static boolean becomesPart(BlockState state) {
        return !(state.getBlock() instanceof FormedMemberBlock);
    }

    public sealed interface FormResult {
        record Formed() implements FormResult {
        }

        record AlreadyFormed() implements FormResult {
        }

        /** {@code found} is the state currently at {@code pos}. */
        record Mismatch(MultiblockMember expected, BlockPos pos, BlockState found) implements FormResult {
        }

        /** The right block is at {@code pos}, but it faces {@code actual} instead of {@code required} ({@code relative} to the structure). */
        record WrongOrientation(MultiblockMember member, BlockPos pos, Direction required, Direction actual,
                                RelativeFacing relative) implements FormResult {
        }

        record Unloaded(BlockPos pos) implements FormResult {
        }

        record MemberInUse(BlockPos pos, BlockPos otherController) implements FormResult {
        }
    }

    // ---------------------------------------------------------------- validation

    /**
     * Checks a <b>formed</b> structure: every converted position must still be this structure's part (same multiblock,
     * offset and facing), every {@link FormedMemberBlock} must still match and be formed.
     */
    public static StructureValidator.Result validate(Level level, BlockPos origin, Direction facing, MultiblockDefinition def) {
        List<MultiblockMember> members = def.members();
        return StructureValidator.validate(def.offsets(), origin, facing, (index, pos) -> {
            if (!level.isLoaded(pos)) {
                return StructureValidator.PositionStatus.UNLOADED;
            }
            return isFormedMember(level, pos, level.getBlockState(pos), def, members.get(index), facing)
                    ? StructureValidator.PositionStatus.MATCH
                    : StructureValidator.PositionStatus.MISMATCH;
        });
    }

    /** Checks the loose blocks of an unformed structure against the structure file. */
    public static StructureValidator.Result validateForForming(Level level, BlockPos origin, Direction facing, MultiblockDefinition def) {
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

    private static boolean isFormedMember(Level level, BlockPos pos, BlockState state, MultiblockDefinition def,
                                          MultiblockMember member, Direction facing) {
        if (state.getBlock() instanceof MultiblockPartBlock) {
            return isPartOf(level, pos, state, def, member, facing);
        }
        return !becomesPart(state) && member.matches(state, facing) && isFormed(state);
    }

    /** Whether the block at {@code pos} is the part of {@code def} at {@code member}'s offset, facing {@code facing}. */
    public static boolean isPartOf(Level level, BlockPos pos, BlockState state, MultiblockDefinition def, MultiblockMember member,
                                   Direction facing) {
        return state.getBlock() instanceof MultiblockPartBlock
                && state.getValue(MultiblockPartBlock.FACING) == facing
                && level.getBlockEntity(pos) instanceof MultiblockPartBlockEntity part
                && def.id().equals(part.multiblockId())
                && member.offset().equals(part.offset());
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
        List<Problem> problems = new ArrayList<>();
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

        // Parts left behind without a formed owner (e.g. unloaded during a disassembly) turn back first: claimable.
        for (MultiblockMember member : def.members()) {
            BlockPos pos = StructureOrientation.toWorld(origin, facing, member.offset());
            if (level.isLoaded(pos) && level.getBlockState(pos).getBlock() instanceof MultiblockPartBlock) {
                healOrphanedPart(level, pos);
            }
        }

        StructureValidator.Result result = validateForForming(level, origin, facing, def);
        switch (result.outcome()) {
            case INVALID -> {
                MultiblockMember member = def.members().get(result.memberIndex());
                BlockState found = level.getBlockState(result.pos());
                // A part of another formed structure: say whose.
                if (found.getBlock() instanceof MultiblockPartBlock
                        && level.getBlockEntity(result.pos()) instanceof MultiblockPartBlockEntity part) {
                    return new FormResult.MemberInUse(result.pos(), part.controllerPos());
                }
                // Right part, wrong way round: say so explicitly instead of a generic mismatch.
                MultiblockMember.FacingMismatch wrongWay = member.facingMismatch(found, facing);
                if (wrongWay != null) {
                    return new FormResult.WrongOrientation(member, result.pos(), wrongWay.required(), wrongWay.actual(),
                            RelativeFacing.of(wrongWay.required(), facing));
                }
                return new FormResult.Mismatch(member, result.pos(), found);
            }
            case UNKNOWN -> {
                return new FormResult.Unloaded(result.pos());
            }
            case VALID -> {
            }
        }

        // Prevent two controllers sharing a formed member (Engine Port). One that is FORMED without a live owner is stale.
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

        MultiblockController controller = level.getBlockEntity(origin) instanceof MultiblockController c ? c : null;
        BlockState partState = IEBlocks.MULTIBLOCK_PART.get().defaultBlockState().setValue(MultiblockPartBlock.FACING, facing);
        for (MultiblockMember member : def.members()) {
            BlockPos pos = StructureOrientation.toWorld(origin, facing, member.offset());
            BlockState state = level.getBlockState(pos);
            if (!becomesPart(state)) {
                setFormed(level, pos, FormedState.of(facing), member.piece());
                continue;
            }
            BlockEntity original = level.getBlockEntity(pos);
            if (controller != null) {
                controller.absorbMember(member.offset(), state, original);
            }
            Clearable.tryClear(original); // contents now belong to the controller; never spill them
            level.setBlock(pos, partState.setValue(MultiblockPartBlock.ANDESITE,
                    state.is(AllBlocks.ANDESITE_CASING.get())), Block.UPDATE_ALL);
            if (level.getBlockEntity(pos) instanceof MultiblockPartBlockEntity part) {
                part.setup(def.id(), member.offset());
            }
        }
        setFormed(level, origin, FormedState.of(facing), 0);
        refreshMembers(level, origin, facing, def);
        return new FormResult.Formed();
    }

    /**
     * Members are formed before the controller, so their neighbour updates ran while no formed owner existed yet: a
     * Create pipe next to a port then saw no fluid capability and stayed unconnected. Once the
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

    // ---------------------------------------------------------------- disassembly

    /**
     * Disassembles: clears FORMED on the controller (if still present), turns every loaded part of this structure
     * back into its structure-file block and un-forms the formed members. Positions that no longer hold this
     * structure's part (e.g. the block a player just broke) are left alone; unloaded ones heal later.
     *
     * @param facing the facing the structure was formed with (pass the OLD facing if the controller is being removed)
     */
    public static void release(Level level, BlockPos origin, Direction facing, MultiblockDefinition def) {
        // The block entity is still readable while the controller block is being removed (Block#onRemove, before super).
        MultiblockController controller = level.getBlockEntity(origin) instanceof MultiblockController c ? c : null;
        // Controller first: part changes below then find no formed owner, so they cannot trigger a re-check.
        if (level.getBlockState(origin).is(def.controller().get())) {
            setFormed(level, origin, FormedState.NONE, 0);
        }
        for (MultiblockMember member : def.members()) {
            BlockPos pos = StructureOrientation.toWorld(origin, facing, member.offset());
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (isPartOf(level, pos, state, def, member, facing)) {
                BlockState original = originalOrDefault(member, facing);
                level.setBlock(pos, original, Block.UPDATE_ALL);
                if (controller != null) {
                    controller.restoreMember(member.offset(), original, level.getBlockEntity(pos));
                }
            } else if (!becomesPart(state) && member.matchesBlock(state)) {
                setFormed(level, pos, FormedState.NONE, 0);
            }
        }
        if (controller != null) {
            controller.afterRelease();
        }
    }

    private static BlockState originalOrDefault(MultiblockMember member, Direction facing) {
        BlockState original = member.stateFor(facing);
        return original != null ? original : member.block().defaultBlockState();
    }

    /**
     * Random tick of a part: if no formed controller owns it any more (its controller is loaded), it turns back into
     * its structure-file block. Parts without data or with an unloaded controller are left alone.
     */
    public static void healOrphanedPart(Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof MultiblockPartBlockEntity part)) {
            return;
        }
        MultiblockMember member = part.member();
        if (member == null || !level.isLoaded(part.controllerPos()) || part.controller() != null) {
            return;
        }
        level.setBlock(pos, originalOrDefault(member, part.facing()), Block.UPDATE_ALL);
    }

    private static void setFormed(Level level, BlockPos pos, FormedState formed, int piece) {
        BlockState state = level.getBlockState(pos);
        if (!state.hasProperty(FORMED)) {
            return;
        }
        if (level.getBlockEntity(pos) instanceof EnginePortBlockEntity port) {
            // before the state change, whose cache invalidation (capabilities, drivetrain) must already see the kind
            port.setKind(formed.isFormed() ? EnginePortKind.fromPiece(piece) : EnginePortKind.ENGINE);
        }
        BlockState next = state.setValue(FORMED, formed);
        if (next.hasProperty(EnginePortBlock.GEARBOX)) {
            next = next.setValue(EnginePortBlock.GEARBOX, formed.isFormed() && EnginePortKind.fromPiece(piece).isGearbox());
        }
        if (next != state) {
            level.setBlock(pos, next, Block.UPDATE_ALL);
        }
    }

    // ---------------------------------------------------------------- owner lookup (formed members: Engine Ports)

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
     * Finds the formed controller whose structure contains {@code partPos} as a member accepting {@code partState}'s
     * block. Used for {@link FormedMemberBlock}s (Multiblock Parts know their controller directly). If the block is
     * formed, only controllers facing its recorded formed direction are considered. Bounded: for each definition,
     * (members accepting this block) x 4 (6 for vertical) candidate positions are checked.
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
