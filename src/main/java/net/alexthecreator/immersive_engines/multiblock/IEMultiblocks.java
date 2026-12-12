package net.alexthecreator.immersive_engines.multiblock;

import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.IEBlocks;
import net.alexthecreator.immersive_engines.block.custom.EngineCasingBlock;
import com.simibubi.create.AllBlocks;
import net.alexthecreator.immersive_engines.block.custom.EnginePortBlock;
import net.alexthecreator.immersive_engines.simulation.gearbox.GearboxKind;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/** All multiblock layouts of the mod. */
public final class IEMultiblocks {
    private IEMultiblocks() {
    }

    /**
     * Simple 4 Stroke I4 gasoline Engine — 3 wide, 3 high, 6 deep (23 blocks incl. controller).
     *
     * <pre>
     * Side view (right=0). The controller's front faces the player; the engine extends straight back from it.
     *
     *   up=2   .   H   H   H   H   .
     *   up=1   F   C   C   C   C   .
     *   up=0   K   B   B   B   B   M
     *  back=   0   1   2   3   4   5
     *
     * Top view of the floor level (up=0), front on the left:
     *
     *   right=-1 (left)    .   E   E   E   E   .
     *   right= 0           K   B   B   B   B   M
     *   right=+1 (right)   .   E   E   E   E   .
     *
     *   K = Engine Controller (any horizontal facing; defines orientation)
     *   B = Engine Casing (lower block; no port allowed)      C = Engine Cylinder      H = Engine Cylinder Head
     *   E = Engine Casing, or optionally an Engine Port (port slot; the port's outer face is its connection face)
     *   F = Engine Fuel Tank (on top of the controller)
     *   M = Engine Maintenance Hatch; its front must point away from the engine (rearwards), i.e. opposite
     *       to the controller's facing. Placing it while standing behind the engine does this automatically.
     * </pre>
     * Positions marked '.' are not part of the structure and may contain anything.
     */
    /**
     * The I4 layout. <b>To choose which positions accept an Engine Port, use {@code portSlot(...)} for them and
     * {@code casing(...)} (or another block) for the rest</b> — nothing else needs changing; the port-slot list used by
     * the drivetrain is derived from this.
     */
    private static final Layout I4_LAYOUT = new Layout()
            .block(0, 1, 0, IEBlocks.ENGINE_FUEL_TANK)
            // lower engine block under the cylinders: Engine Casing, no ports
            .casing(0, 0, 1, EngineCasingBlock.PIECE_LOWER)
            .casing(0, 0, 2, EngineCasingBlock.PIECE_LOWER)
            .casing(0, 0, 3, EngineCasingBlock.PIECE_LOWER)
            .casing(0, 0, 4, EngineCasingBlock.PIECE_LOWER)
            .block(0, 1, 1, IEBlocks.ENGINE_CYLINDER)
            .block(0, 1, 2, IEBlocks.ENGINE_CYLINDER)
            .block(0, 1, 3, IEBlocks.ENGINE_CYLINDER)
            .block(0, 1, 4, IEBlocks.ENGINE_CYLINDER)
            .block(0, 2, 1, IEBlocks.ENGINE_CYLINDER_HEAD)
            .block(0, 2, 2, IEBlocks.ENGINE_CYLINDER_HEAD)
            .block(0, 2, 3, IEBlocks.ENGINE_CYLINDER_HEAD)
            .block(0, 2, 4, IEBlocks.ENGINE_CYLINDER_HEAD)
            .member(new MultiblockMember(0, 0, 5, IEBlocks.ENGINE_MAINTENANCE_HATCH, MultiblockMember.RelativeFacing.BACK))
            // side skirt beside the cylinders: Engine Casing by default, an Engine Port may replace it
            .portSlot(-1, 0, 1, MultiblockMember.RelativeFacing.LEFT).portSlot(1, 0, 1, MultiblockMember.RelativeFacing.RIGHT)
            .portSlot(-1, 0, 2, MultiblockMember.RelativeFacing.LEFT).portSlot(1, 0, 2, MultiblockMember.RelativeFacing.RIGHT)
            .portSlot(-1, 0, 3, MultiblockMember.RelativeFacing.LEFT).portSlot(1, 0, 3, MultiblockMember.RelativeFacing.RIGHT)
            .portSlot(-1, 0, 4, MultiblockMember.RelativeFacing.LEFT).portSlot(1, 0, 4, MultiblockMember.RelativeFacing.RIGHT);

    public static final MultiblockDefinition SIMPLE_4_STROKE_I4_GASOLINE_ENGINE = new MultiblockDefinition(
            ResourceLocation.fromNamespaceAndPath(ImmersiveEngines.MOD_ID, "simple_4_stroke_i4_gasoline_engine"),
            IEBlocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE_CONTROLLER,
            I4_LAYOUT.members);

    /**
     * Mechanical Gearbox, 5 long × 3 high × 3 deep (45 blocks). Advanced Gearbox, 3 × 3 × 3 (27 blocks). Controller in
     * the middle of a long side face (local (0,0,0)), box behind it: right −h..h, up −1..1, back 0..2. Everything else
     * is Create's Andesite Casing, swapped for the hidden Gearbox Casing while formed (so changes are noticed at once) and
     * back on disassembly; the centres of the two end faces are Engine Ports (any mode), the shaft connections.
     * Built into every gearbox: a centrifugal clutch with freewheel between input and output (see {@code GearboxMath}).
     * All other members are Andesite Casing:
     * <pre>
     *   Top view of the middle layer (up=0), controller front at the bottom, h = 2 (mechanical):
     *   back=2   G G G G G
     *   back=1   I G G G O     I = input port (connects through its left face), O = output port (right face)
     *   back=0   G G K G G     K = controller
     *   right=  -2 . 0 . 2
     * </pre>
     */
    public static final MultiblockDefinition MECHANICAL_GEARBOX = gearbox("mechanical_gearbox",
            IEBlocks.MECHANICAL_GEARBOX_CONTROLLER, GearboxKind.MECHANICAL);
    public static final MultiblockDefinition ADVANCED_GEARBOX = gearbox("advanced_gearbox",
            IEBlocks.ADVANCED_GEARBOX_CONTROLLER, GearboxKind.ADVANCED);

    /**
     * Gigantic Propeller — a solid 3×3×3 cube: the controller in the centre of the BACK face (its back face is the
     * high-speed input), a Large Propeller Mount facing out in the centre of the FRONT face (2 blocks in front of the
     * controller; it carries the rotor hub) and 25 Gigantic Propeller Casings filling the rest. The rotor is drawn in front
     * of the cube's front face. The only definition with {@code allowsVertical}: the controller may face any
     * of the six directions (a lifting rotor faces up). The layout is symmetric about the facing axis, which a vertical
     * layout must be (rotating a ship about Y does not change an UP/DOWN facing).
     */
    public static final MultiblockDefinition GIGANTIC_PROPELLER = giganticPropeller();

    /**
     * Radiator (external cooling, Prerelease6; ports moved in Prerelease7) — a solid 3×3×3 cube: the Radiator Controller
     * in the centre of the front face (local (0,0,0)), the cube behind it (right −1..1, up −1..1, back 0..2), two Engine
     * Ports on the back face with fixed roles — {@link #RADIATOR_INPUT} (top centre, Hot Coolant in) and
     * {@link #RADIATOR_OUTPUT} (bottom centre, Coolant out) — and 24 Engine Casings (formed piece {@code PIECE_RADIATOR}:
     * a cell of the split radiator model).
     * <pre>
     *   Back face (back=2) seen from behind the cube, like slots 1–9 of a crafting grid (slot 2 = I, slot 8 = O):
     *   up=1     E I E     I = input port (Hot Coolant in)
     *   up=0     E E E
     *   up=-1    E O E     O = output port (Coolant out)
     * </pre>
     */
    public static final Vec3i RADIATOR_INPUT = new Vec3i(0, 1, 2);
    public static final Vec3i RADIATOR_OUTPUT = new Vec3i(0, -1, 2);
    public static final MultiblockDefinition RADIATOR = radiator();

    private static final List<MultiblockDefinition> ALL = List.of(SIMPLE_4_STROKE_I4_GASOLINE_ENGINE, MECHANICAL_GEARBOX, ADVANCED_GEARBOX,
            GIGANTIC_PROPELLER, RADIATOR);

    private static MultiblockDefinition radiator() {
        List<MultiblockMember> members = new ArrayList<>();
        for (int right = -1; right <= 1; right++) {
            for (int up = -1; up <= 1; up++) {
                for (int back = 0; back <= 2; back++) {
                    Vec3i offset = new Vec3i(right, up, back);
                    if (offset.equals(Vec3i.ZERO)) {
                        continue; // controller
                    }
                    if (offset.equals(RADIATOR_INPUT) || offset.equals(RADIATOR_OUTPUT)) {
                        members.add(new MultiblockMember(right, up, back, IEBlocks.ENGINE_PORT).withPiece(EnginePortBlock.PIECE_RADIATOR));
                    } else {
                        members.add(new MultiblockMember(right, up, back, IEBlocks.ENGINE_CASING)
                                .withPiece(net.alexthecreator.immersive_engines.block.custom.EngineCasingBlock.PIECE_RADIATOR));
                    }
                }
            }
        }
        return new MultiblockDefinition(ResourceLocation.fromNamespaceAndPath(ImmersiveEngines.MOD_ID, "radiator"),
                IEBlocks.RADIATOR_CONTROLLER, members);
    }

    /** Create's Andesite Casing, resolved lazily (Create registers it). A method, not a field: static init order. */
    private static Block andesiteCasing() {
        return AllBlocks.ANDESITE_CASING.get();
    }

    private static MultiblockDefinition gearbox(String id, Supplier<? extends Block> controller, GearboxKind kind) {
        int h = kind.halfLength();
        List<MultiblockMember> members = new ArrayList<>();
        for (int right = -h; right <= h; right++) {
            for (int up = -1; up <= 1; up++) {
                for (int back = 0; back <= 2; back++) {
                    if (right == 0 && up == 0 && back == 0) {
                        continue; // controller
                    }
                    Vec3i offset = new Vec3i(right, up, back);
                    if (offset.equals(gearboxInput(kind))) {
                        members.add(new MultiblockMember(right, up, back, IEBlocks.ENGINE_PORT).withPiece(EnginePortBlock.PIECE_GEARBOX_INPUT));
                    } else if (offset.equals(gearboxOutput(kind))) {
                        members.add(new MultiblockMember(right, up, back, IEBlocks.ENGINE_PORT).withPiece(EnginePortBlock.PIECE_GEARBOX_OUTPUT));
                    } else {
                        members.add(new MultiblockMember(right, up, back, IEMultiblocks::andesiteCasing).withFormedAs(IEBlocks.GEARBOX_CASING));
                    }
                }
            }
        }
        return new MultiblockDefinition(ResourceLocation.fromNamespaceAndPath(ImmersiveEngines.MOD_ID, id),
                controller, members);
    }

    private static MultiblockDefinition giganticPropeller() {
        List<MultiblockMember> members = new ArrayList<>();
        for (int back = 0; back >= -2; back--) { // negative back = towards the front
            for (int up = -1; up <= 1; up++) {
                for (int right = -1; right <= 1; right++) {
                    if (right == 0 && up == 0 && back == -2) {
                        // Centre of the front face: a Large Propeller Mount facing out, carrying the rotor hub.
                        members.add(new MultiblockMember(right, up, back, IEBlocks.LARGE_PROPELLER_MOUNT, MultiblockMember.RelativeFacing.FRONT));
                    } else if (right != 0 || up != 0 || back != 0) {
                        members.add(new MultiblockMember(right, up, back, IEBlocks.GIGANTIC_PROPELLER_CASING));
                    }
                }
            }
        }
        return new MultiblockDefinition(ResourceLocation.fromNamespaceAndPath(ImmersiveEngines.MOD_ID, "gigantic_propeller"),
                IEBlocks.GIGANTIC_PROPELLER_CONTROLLER, members, true);
    }

    /** Controller-local offset of a gearbox's input connection (centre of the left end face). */
    public static Vec3i gearboxInput(GearboxKind kind) {
        return new Vec3i(-kind.halfLength(), 0, 1);
    }

    /** Controller-local offset of a gearbox's output connection (centre of the right end face). */
    public static Vec3i gearboxOutput(GearboxKind kind) {
        return new Vec3i(kind.halfLength(), 0, 1);
    }

    /**
     * A position where an Engine Port may replace the default Engine Casing. {@code outward} is the port's connection
     * face (away from the engine), relative to the engine.
     */
    public record PortSlot(Vec3i offset, MultiblockMember.RelativeFacing outward) {
    }

    private static final Map<MultiblockDefinition, List<PortSlot>> PORT_SLOTS = Map.of(
            SIMPLE_4_STROKE_I4_GASOLINE_ENGINE, List.copyOf(I4_LAYOUT.portSlots));

    /** Small builder so members and port slots are declared in one place. */
    private static final class Layout {
        final List<MultiblockMember> members = new ArrayList<>();
        final List<PortSlot> portSlots = new ArrayList<>();

        Layout member(MultiblockMember member) {
            members.add(member);
            return this;
        }

        Layout block(int right, int up, int back, Supplier<? extends Block> block) {
            return member(new MultiblockMember(right, up, back, block));
        }

        /** Engine Casing that does NOT accept a port, with the given formed look. */
        Layout casing(int right, int up, int back, int piece) {
            return member(new MultiblockMember(right, up, back, IEBlocks.ENGINE_CASING).withPiece(piece));
        }

        /** Engine Casing (side look) that may be replaced by an Engine Port connecting through {@code outward}. */
        Layout portSlot(int right, int up, int back, MultiblockMember.RelativeFacing outward) {
            portSlots.add(new PortSlot(new Vec3i(right, up, back), outward));
            return member(MultiblockMember.oneOf(right, up, back, IEBlocks.ENGINE_CASING, IEBlocks.ENGINE_PORT)
                    .withPiece(EngineCasingBlock.PIECE_SIDE));
        }
    }

    public static List<MultiblockDefinition> all() {
        return ALL;
    }

    public static List<PortSlot> portSlots(MultiblockDefinition definition) {
        return PORT_SLOTS.getOrDefault(definition, List.of());
    }

    /** The port slot at a controller-local offset, if any. */
    public static Optional<PortSlot> portSlotAt(MultiblockDefinition definition, Vec3i offset) {
        return portSlots(definition).stream().filter(slot -> slot.offset().equals(offset)).findFirst();
    }

    public static Optional<MultiblockDefinition> forController(Block block) {
        return ALL.stream().filter(def -> def.controller().get() == block).findFirst();
    }
}
