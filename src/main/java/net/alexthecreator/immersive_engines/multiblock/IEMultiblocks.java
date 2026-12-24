package net.alexthecreator.immersive_engines.multiblock;

import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.IEBlocks;
import net.alexthecreator.immersive_engines.block.custom.EnginePortBlock;
import net.alexthecreator.immersive_engines.simulation.gearbox.GearboxKind;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * All multiblocks of the mod. Since Prerelease10.2 their shapes live in structure files
 * ({@code data/immersive_engines/structure/multiblock/<id>.nbt}, see {@link MultiblockTemplate}); this class only
 * adds what a structure file cannot say: which positions also accept an Engine Port, formed pieces and roles.
 */
public final class IEMultiblocks {
    private IEMultiblocks() {
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ImmersiveEngines.MOD_ID, path);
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
     * <b>To choose which positions accept an Engine Port, edit {@link #I4_PORT_SLOTS}</b> (the structure file holds an
     * Engine Casing there); the drivetrain's port-slot list is derived from it.
     */
    public static final List<PortSlot> I4_PORT_SLOTS = List.of(
            new PortSlot(new Vec3i(-1, 0, 1), MultiblockMember.RelativeFacing.LEFT), new PortSlot(new Vec3i(1, 0, 1), MultiblockMember.RelativeFacing.RIGHT),
            new PortSlot(new Vec3i(-1, 0, 2), MultiblockMember.RelativeFacing.LEFT), new PortSlot(new Vec3i(1, 0, 2), MultiblockMember.RelativeFacing.RIGHT),
            new PortSlot(new Vec3i(-1, 0, 3), MultiblockMember.RelativeFacing.LEFT), new PortSlot(new Vec3i(1, 0, 3), MultiblockMember.RelativeFacing.RIGHT),
            new PortSlot(new Vec3i(-1, 0, 4), MultiblockMember.RelativeFacing.LEFT), new PortSlot(new Vec3i(1, 0, 4), MultiblockMember.RelativeFacing.RIGHT));

    public static final MultiblockDefinition SIMPLE_4_STROKE_I4_GASOLINE_ENGINE = i4("simple_4_stroke_i4_gasoline_engine",
            IEBlocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE_CONTROLLER);
    /**
     * Simple 4 Stroke I4 Diesel Engine (Prerelease11): for now the same layout and port slots as the gasoline I4 with
     * its own controller (structure file {@code simple_4_stroke_i4_diesel_engine.nbt}; re-export it to change the layout).
     */
    public static final MultiblockDefinition SIMPLE_4_STROKE_I4_DIESEL_ENGINE = i4("simple_4_stroke_i4_diesel_engine",
            IEBlocks.SIMPLE_4_STROKE_I4_DIESEL_ENGINE_CONTROLLER);

    /**
     * Gigantic Marine Diesel (Prerelease12), structure file {@code gigantic_marine_diesel.nbt}: 4 wide × 7 high × 11 long
     * plus the four fuel tanks, the scaffolding walkway on the front side and (12.7.3) a staircase up to it (copycat steps
     * on industrial iron, back −2, right −1..−5; their hitbox: formed_shapes/multiblock). The controller sits in the middle of the
     * front face, one block above the floor (local (0,0,0)); the body is right −5..5, up −1..5, back 0..3. Engine Ports
     * may replace the casing anywhere around the bottom layer (up = −1), see {@link #MARINE_PORT_SLOTS}.
     */
    public static final List<PortSlot> MARINE_PORT_SLOTS = marinePortSlots();

    public static final MultiblockDefinition GIGANTIC_MARINE_DIESEL = withPortSlots("gigantic_marine_diesel",
            IEBlocks.GIGANTIC_MARINE_DIESEL_CONTROLLER, MARINE_PORT_SLOTS);

    /**
     * Electric Engine (Prerelease12.5), structure file {@code electric_engine.nbt}: a 3×3×3 motor, controller in the
     * middle of the front face (local (0,0,0)), body right −1..1, up −1..1, back 0..2. Engine Ports may replace the
     * casings in the centres of the two end faces (energy in on one, shaft out on the other; any mode on either).
     * A Maintenance Hatch sits in the centre of the back face (Prerelease12.7).
     */
    public static final List<PortSlot> ELECTRIC_PORT_SLOTS = List.of(
            new PortSlot(new Vec3i(-1, 0, 1), MultiblockMember.RelativeFacing.LEFT),
            new PortSlot(new Vec3i(1, 0, 1), MultiblockMember.RelativeFacing.RIGHT));
    public static final MultiblockDefinition ELECTRIC_ENGINE = withPortSlots("electric_engine", IEBlocks.ELECTRIC_ENGINE_CONTROLLER,
            ELECTRIC_PORT_SLOTS);

    /**
     * Turbofan (Prerelease12.5), structure file {@code turbofan.nbt}: 3 long × 2 × 2, controller at the bottom of the
     * middle segment's front face (local (0,0,0)), body right −1..1, up 0..1, back 0..1. The intake is the left end
     * (right = −1), the exhaust the right end (right = +1); on a ship it pushes towards the intake.
     * A Maintenance Hatch above the controller (Prerelease12.7). One Engine Fuel Tank inside. Engine Ports may replace the two casings in the middle of the back face (fuel, energy
     * for the starter, redstone control).
     */
    public static final List<PortSlot> TURBOFAN_PORT_SLOTS = List.of(
            new PortSlot(new Vec3i(0, 0, 1), MultiblockMember.RelativeFacing.BACK),
            new PortSlot(new Vec3i(0, 1, 1), MultiblockMember.RelativeFacing.BACK));
    public static final MultiblockDefinition TURBOFAN = withPortSlots("turbofan", IEBlocks.TURBOFAN_CONTROLLER, TURBOFAN_PORT_SLOTS);

    private static List<PortSlot> marinePortSlots() {
        List<PortSlot> slots = new java.util.ArrayList<>();
        for (int right = -5; right <= 3; right++) { // front face, not behind the fuel tanks (right 4..5)
            slots.add(new PortSlot(new Vec3i(right, -1, 0), MultiblockMember.RelativeFacing.FRONT));
        }
        for (int right = -5; right <= 5; right++) { // back face
            slots.add(new PortSlot(new Vec3i(right, -1, 3), MultiblockMember.RelativeFacing.BACK));
        }
        for (int back = 1; back <= 2; back++) { // both ends
            slots.add(new PortSlot(new Vec3i(-5, -1, back), MultiblockMember.RelativeFacing.LEFT));
            slots.add(new PortSlot(new Vec3i(5, -1, back), MultiblockMember.RelativeFacing.RIGHT));
        }
        return List.copyOf(slots);
    }

    /** Engine with Engine Port slots in solid walls (Prerelease12.5: ports look like full casing blocks with a stub). */
    private static MultiblockDefinition withPortSlots(String id, Supplier<? extends Block> controller, List<PortSlot> slots) {
        MultiblockDefinition.Builder builder = MultiblockDefinition.builder(id(id), controller);
        for (PortSlot slot : slots) {
            builder.alternative(slot.offset(), IEBlocks.ENGINE_PORT);
            // the port look runs left-right: turned for ports on the front and back faces
            boolean cross = slot.outward() == MultiblockMember.RelativeFacing.FRONT || slot.outward() == MultiblockMember.RelativeFacing.BACK;
            builder.piece(slot.offset(), (cross ? net.alexthecreator.immersive_engines.block.custom.EnginePortKind.ENGINE_FULL_CROSS
                    : net.alexthecreator.immersive_engines.block.custom.EnginePortKind.ENGINE_FULL).ordinal());
        }
        return builder.build();
    }

    private static MultiblockDefinition i4(String id, Supplier<? extends Block> controller) {
        MultiblockDefinition.Builder builder = MultiblockDefinition.builder(id(id), controller);
        for (PortSlot slot : I4_PORT_SLOTS) {
            builder.alternative(slot.offset(), IEBlocks.ENGINE_PORT); // side skirt: an Engine Port may replace the casing
        }
        return builder.build();
    }

    /**
     * Mechanical Gearbox, 5 long × 3 high × 3 deep (45 blocks). Advanced Gearbox, 3 × 3 × 3 (27 blocks). Controller in
     * the middle of a long side face (local (0,0,0)), box behind it: right −h..h, up −1..1, back 0..2. Everything else
     * is Create's Andesite Casing (a Multiblock Part while formed, like every member since Prerelease10.3); the
     * centres of the two end faces are Engine Ports (any mode), the shaft connections.
     * Built into every gearbox: a centrifugal clutch with freewheel between input and output (see {@code GearboxMath}).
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
    public static final MultiblockDefinition GIGANTIC_PROPELLER = MultiblockDefinition.builder(id("gigantic_propeller"),
            IEBlocks.GIGANTIC_PROPELLER_CONTROLLER).vertical().build();

    /**
     * Radiator (external cooling, Prerelease6; ports moved in Prerelease7) — a solid 3×3×3 cube: the Radiator Controller
     * in the centre of the front face (local (0,0,0)), the cube behind it (right −1..1, up −1..1, back 0..2), two Engine
     * Ports on the back face with fixed roles — {@link #RADIATOR_INPUT} (top centre, Hot Coolant in) and
     * {@link #RADIATOR_OUTPUT} (bottom centre, Coolant out) — and 24 Engine Casings (Multiblock Parts while formed, each drawing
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
    public static final MultiblockDefinition RADIATOR = MultiblockDefinition.builder(id("radiator"), IEBlocks.RADIATOR_CONTROLLER)
            .piece(IEBlocks.ENGINE_PORT, EnginePortBlock.PIECE_RADIATOR)
            .build();

    /** Built-in non-engine multiblocks; engines (also addon ones) are added by {@code EngineTypes.register}. */
    private static final List<MultiblockDefinition> ALL = new java.util.concurrent.CopyOnWriteArrayList<>(List.of(
            MECHANICAL_GEARBOX, ADVANCED_GEARBOX, GIGANTIC_PROPELLER, RADIATOR));

    private static MultiblockDefinition gearbox(String id, Supplier<? extends Block> controller, GearboxKind kind) {
        return MultiblockDefinition.builder(id(id), controller)
                .piece(gearboxInput(kind), EnginePortBlock.PIECE_GEARBOX_INPUT)
                .piece(gearboxOutput(kind), EnginePortBlock.PIECE_GEARBOX_OUTPUT)
                .build();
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

    private static final Map<MultiblockDefinition, List<PortSlot>> PORT_SLOTS = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * Adds a multiblock (Prerelease11; engines through {@code EngineTypes.register}). Call from a mod constructor.
     *
     * @throws IllegalArgumentException if another multiblock has the same id
     */
    public static synchronized void register(MultiblockDefinition definition, List<PortSlot> portSlots) {
        if (byId(definition.id()).isPresent()) {
            throw new IllegalArgumentException("Multiblock registered twice: " + definition.id());
        }
        ALL.add(definition);
        if (!portSlots.isEmpty()) {
            PORT_SLOTS.put(definition, List.copyOf(portSlots));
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

    public static Optional<MultiblockDefinition> byId(ResourceLocation id) {
        return ALL.stream().filter(def -> def.id().equals(id)).findFirst();
    }

    public static Optional<MultiblockDefinition> forController(Block block) {
        return ALL.stream().filter(def -> def.controller().get() == block).findFirst();
    }
}
