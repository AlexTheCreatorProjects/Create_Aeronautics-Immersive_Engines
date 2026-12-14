package net.alexthecreator.immersive_engines.multiblock;

import net.alexthecreator.immersive_engines.block.custom.EnginePortBlock;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;

/**
 * One required position of a multiblock (Prerelease10.2: read from the structure file, see {@link MultiblockTemplate}).
 *
 * <p>The block must match <b>exactly</b>: same block and the same blockstate as in the structure file, rotated with
 * the structure (e.g. a hatch or a hopper must face the right way). Only runtime properties that say nothing about
 * how the block was placed are ignored ({@link #IGNORED}: the formed/piece/slot state this mod sets itself, the Engine
 * Port's mode, waterlogging and redstone power/enabled/lit flags). Blocks in {@link #alternatives} are accepted by
 * type alone (e.g. an Engine Port in a port slot of the I4, whose structure file holds an Engine Casing there).
 *
 * <p>Offsets are controller-local {@code (right, up, back)} (see {@link StructureOrientation}).
 */
public final class MultiblockMember {
    private final Vec3i offset;
    private final BlockState state;
    private final List<Supplier<? extends Block>> alternatives;
    private final int piece;
    @Nullable
    private final Supplier<? extends Block> formedAs;
    /** {@link #stateFor} per {@link Direction#ordinal()}; null where the state cannot face that way. */
    private final BlockState[] worldStates = new BlockState[6];

    /**
     * @param state        the blockstate in the structure file, rotated to a controller facing NORTH
     * @param alternatives other blocks accepted here by type alone
     * @param piece        formed-model variant written to {@link MultiblockFormation#PIECE} on formation (blocks with
     *                     that property), so one block type can look different in different positions
     * @param formedAs     if non-null, the block this position is <b>replaced with</b> while formed (and replaced back
     *                     with the structure file's block on release), for blocks of another mod without a formed
     *                     state — e.g. Create's Andesite Casing becomes a Gearbox Casing. Validation accepts either.
     */
    public MultiblockMember(Vec3i offset, BlockState state, List<Supplier<? extends Block>> alternatives, int piece,
                            @Nullable Supplier<? extends Block> formedAs) {
        if (piece < 0 || piece > MultiblockFormation.MAX_PIECE) {
            throw new IllegalArgumentException("piece out of range: " + piece);
        }
        this.offset = offset;
        this.state = state;
        this.alternatives = List.copyOf(alternatives);
        this.piece = piece;
        this.formedAs = formedAs;
        for (Direction facing : Direction.values()) {
            worldStates[facing.ordinal()] = transform(state, facing);
        }
    }

    public Vec3i offset() {
        return offset;
    }

    /** The block of the structure file at this position. */
    public Block block() {
        return state.getBlock();
    }

    /** The structure file's blockstate, for a controller facing NORTH. */
    public BlockState state() {
        return state;
    }

    public List<Supplier<? extends Block>> alternatives() {
        return alternatives;
    }

    public int piece() {
        return piece;
    }

    @Nullable
    public Supplier<? extends Block> formedAs() {
        return formedAs;
    }

    /**
     * The exact blockstate required here when the controller faces {@code facing}: the structure file's state rotated
     * with the structure (vanilla {@code BlockState#rotate} for horizontal facings; for UP/DOWN every direction and
     * axis property is turned through the vertical frame). Null if the state cannot point that way (e.g. a horizontal
     * facing in a vertical structure); such a position can never match.
     */
    @Nullable
    public BlockState stateFor(Direction facing) {
        return worldStates[facing.ordinal()];
    }

    // ---------------------------------------------------------------- matching

    /** Properties ignored by exact matching (runtime state, not placement). */
    private static final class Ignored {
        static final Set<Property<?>> PROPERTIES = Set.of(MultiblockFormation.FORMED, MultiblockFormation.PIECE, MultiblockFormation.SLOT,
                EnginePortBlock.MODE, BlockStateProperties.WATERLOGGED, BlockStateProperties.POWERED, BlockStateProperties.ENABLED,
                BlockStateProperties.LIT);
    }

    public static boolean isIgnored(Property<?> property) {
        return Ignored.PROPERTIES.contains(property);
    }

    public boolean accepts(Block candidate) {
        if (block() == candidate || (formedAs != null && formedAs.get() == candidate)) {
            return true;
        }
        for (Supplier<? extends Block> alternative : alternatives) {
            if (alternative.get() == candidate) {
                return true;
            }
        }
        return false;
    }

    public boolean matchesBlock(BlockState found) {
        return accepts(found.getBlock());
    }

    /** Whether {@code found} is acceptable here for a controller facing {@code facing} (see the class comment). */
    public boolean matches(BlockState found, Direction facing) {
        if (found.getBlock() == block()) {
            BlockState expected = stateFor(facing);
            return expected != null && sameState(expected, found);
        }
        return accepts(found.getBlock());
    }

    /** A direction property where {@code found} (the right block) differs from what is required. */
    public record FacingMismatch(Direction required, Direction actual) {
    }

    /**
     * For the right block in the wrong orientation: the first direction-valued property that differs, or null if the
     * difference is something else (or there is none).
     */
    @Nullable
    public FacingMismatch facingMismatch(BlockState found, Direction facing) {
        BlockState expected = stateFor(facing);
        if (expected == null || found.getBlock() != block()) {
            return null;
        }
        for (Property<?> property : expected.getProperties()) {
            if (property.getValueClass() == Direction.class && !isIgnored(property) && found.hasProperty(property)
                    && !Objects.equals(expected.getValue(property), found.getValue(property))) {
                return new FacingMismatch((Direction) expected.getValue(property), (Direction) found.getValue(property));
            }
        }
        return null;
    }

    private static boolean sameState(BlockState expected, BlockState found) {
        for (Property<?> property : expected.getProperties()) {
            if (!isIgnored(property) && !Objects.equals(expected.getValue(property), found.getValue(property))) {
                return false;
            }
        }
        return true;
    }

    // ---------------------------------------------------------------- orientation

    @Nullable
    static BlockState transform(BlockState north, Direction facing) {
        if (facing.getAxis().isHorizontal()) {
            return north.rotate(StructureOrientation.rotation(Direction.NORTH, facing));
        }
        BlockState result = north;
        for (Property<?> property : north.getProperties()) {
            Object value = north.getValue(property);
            Object turned;
            if (value instanceof Direction direction) {
                turned = StructureOrientation.transform(direction, Direction.NORTH, facing);
            } else if (value instanceof Direction.Axis axis) {
                turned = StructureOrientation.transform(Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE),
                        Direction.NORTH, facing).getAxis();
            } else {
                continue;
            }
            if (!property.getPossibleValues().contains(turned)) {
                return null;
            }
            result = with(result, property, turned);
        }
        return result;
    }

    private static <T extends Comparable<T>> BlockState with(BlockState state, Property<T> property, Object value) {
        return state.setValue(property, property.getValueClass().cast(value));
    }

    /** A direction expressed relative to the structure (the controller's front is FRONT). */
    public enum RelativeFacing {
        FRONT, BACK, LEFT, RIGHT, UP, DOWN;

        /** World direction for a controller facing {@code controllerFacing}. LEFT/RIGHT as seen by a player looking at the front. */
        public Direction resolve(Direction controllerFacing) {
            return switch (this) {
                case FRONT -> controllerFacing;
                case BACK -> controllerFacing.getOpposite();
                case RIGHT -> StructureOrientation.right(controllerFacing);
                case LEFT -> StructureOrientation.right(controllerFacing).getOpposite();
                case UP -> StructureOrientation.up(controllerFacing);
                case DOWN -> StructureOrientation.up(controllerFacing).getOpposite();
            };
        }

        /** Inverse of {@link #resolve}. */
        public static RelativeFacing of(Direction world, Direction controllerFacing) {
            for (RelativeFacing relative : values()) {
                if (relative.resolve(controllerFacing) == world) {
                    return relative;
                }
            }
            throw new IllegalStateException("unreachable: " + world);
        }
    }

    @Override
    public String toString() {
        return "MultiblockMember[" + offset + " " + state + "]";
    }
}
