package net.alexthecreator.immersive_engines.block.custom;

import net.alexthecreator.immersive_engines.api.multiblock.PortSlot;
import net.alexthecreator.immersive_engines.block.entity.GearboxControllerBlockEntity;
import com.mojang.serialization.MapCodec;
import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.immersive_engines.multiblock.MultiblockFormation;
import net.alexthecreator.immersive_engines.simulation.drivetrain.HighSpeedNetworkManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;
import net.alexthecreator.immersive_engines.block.entity.EnginePortBlockEntity;
import net.alexthecreator.immersive_engines.block.entity.IEBlockEntities;
import net.alexthecreator.immersive_engines.compat.powergrid.PowerGridCompat;
import net.alexthecreator.immersive_engines.menu.PortModeMenu;
import net.alexthecreator.immersive_engines.multiblock.FormedShapes;
import net.alexthecreator.immersive_engines.multiblock.IEMultiblocks;
import net.alexthecreator.immersive_engines.multiblock.StructureOrientation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Engine Port: an optional replacement for an Engine Casing in a port slot of an engine, and the input/output of a
 * gearbox (see
 * {@link net.alexthecreator.immersive_engines.multiblock.IEMultiblocks#portSlots}).
 * Right-click opens the mode screen (one button per {@link EnginePortMode}), sneak + right-click (empty hand) steps to the
 * next sub-mode of its group — only
 * while it is assembled into an engine (on a gearbox the mode is irrelevant: it always connects). Its
 * function only works while the engine is formed; the drivetrain and redstone-control connection is the port's outer
 * face (away from the engine).
 *
 * <p>Redstone: the controller polls control ports each tick (no neighbour-update handling here, so no update loops) and
 * writes the output level of output ports into {@link #POWER} only when it changes, at most every 4 ticks
 * ({@link EngineControllerBlockEntity}). Output ports emit a weak signal on all sides while formed.
 */
public class EnginePortBlock extends FormedMemberBlock implements EntityBlock {
    public static final MapCodec<EnginePortBlock> CODEC = simpleCodec(EnginePortBlock::new);
    public static final EnumProperty<EnginePortMode> MODE = EnumProperty.create("mode", EnginePortMode.class);
    /** Redstone output level of an output-mode port (written by the controller; 0 for other modes). */
    public static final IntegerProperty POWER = BlockStateProperties.POWER;
    /**
     * Formed as a gearbox input or output. Only for Create's casing connectivity
     * ({@code CasingConnectedTextures}), which sees nothing but the blockstate: Andesite Casings join gearbox ports only.
     * The port's kind itself is in its block entity ({@link net.alexthecreator.immersive_engines.block.entity.EnginePortBlockEntity#kind()}); set together by the formation.
     */
    public static final BooleanProperty GEARBOX = BooleanProperty.create("gearbox");
    /** Structure piece numbers of the port kinds ({@link EnginePortKind} ordinals), used in the multiblock definitions. */
    public static final int PIECE_ENGINE = 0;
    public static final int PIECE_GEARBOX_INPUT = 1;
    public static final int PIECE_GEARBOX_OUTPUT = 2;
    public static final int PIECE_RADIATOR = 3;
    public static final String MSG_NOT_ASSEMBLED = "message." + ImmersiveEngines.MOD_ID + ".engine_port.not_assembled";

    /** Data-less block entity so Create pipes connect (see {@link net.alexthecreator.immersive_engines.block.entity.EnginePortBlockEntity}). */
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return IEBlockEntities.ENGINE_PORT.get().create(pos, state);
    }

    /** Ticks only with Create: Power Grid installed (its electric/thermal behaviours); otherwise the port never ticks. */
    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        if (!PowerGridCompat.isLoaded()) {
            return null;
        }
        return (lvl, pos, st, be) -> {
            if (be instanceof com.simibubi.create.foundation.blockEntity.SmartBlockEntity smart) {
                smart.tick();
            }
        };
    }

    /** What this port is formed into, or null when it is not formed (kind from its block entity, see {@link EnginePortKind}). */
    public static @Nullable EnginePortKind kind(BlockGetter level, BlockPos pos, BlockState state) {
        if (!MultiblockFormation.isFormed(state)) {
            return null;
        }
        return level.getBlockEntity(pos) instanceof EnginePortBlockEntity port
                ? port.kind() : EnginePortKind.ENGINE;
    }

    public static boolean isRadiatorPiece(BlockGetter level, BlockPos pos, BlockState state) {
        return kind(level, pos, state) == EnginePortKind.RADIATOR;
    }

    public static boolean isGearboxPiece(BlockGetter level, BlockPos pos, BlockState state) {
        EnginePortKind kind = kind(level, pos, state);
        return kind != null && kind.isGearbox();
    }

    /** Formed hitbox of its kind (formed_shapes/engine_port.json, keyed by the piece number). */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                                                                  CollisionContext context) {
        EnginePortKind kind = kind(level, pos, state);
        var shape = kind == null ? null : FormedShapes.shapeOrNull(state, kind.ordinal());
        return shape != null ? shape : super.getShape(state, level, pos, context);
    }
    public static final String MSG_MODE = "message." + ImmersiveEngines.MOD_ID + ".engine_port.mode";
    public static final String MODE_KEY = "message." + ImmersiveEngines.MOD_ID + ".engine_port.mode.";

    public EnginePortBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(MODE, EnginePortMode.POWER_OUTPUT).setValue(POWER, 0).setValue(GEARBOX, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(MODE, POWER, GEARBOX);
    }

    /** The formed engine this port belongs to, or null. */
    public static @Nullable EngineControllerBlockEntity owner(Level level, BlockPos pos, BlockState state) {
        if (!MultiblockFormation.isFormed(state)) {
            return null;
        }
        return MultiblockFormation.findOwner(level, pos, state, null) instanceof MultiblockFormation.OwnerLookup.Found found
                && found.controller() instanceof EngineControllerBlockEntity engine ? engine : null;
    }

    /** World direction of a formed engine port's outer (connection) face, or null if it has no formed engine. */
    public static @Nullable Direction outerFace(Level level, BlockPos pos, BlockState state) {
        EngineControllerBlockEntity engine = owner(level, pos, state);
        if (engine == null) {
            return null;
        }
        for (PortSlot slot
                : IEMultiblocks.portSlots(engine.definition())) {
            if (StructureOrientation.toWorld(engine.getBlockPos(), engine.facing(), slot.offset()).equals(pos)) {
                return slot.outward().resolve(engine.facing());
            }
        }
        return null;
    }

    /** The formed gearbox this port is the input or output of, or null. */
    public static @Nullable GearboxControllerBlockEntity gearboxOwner(Level level, BlockPos pos, BlockState state) {
        if (!MultiblockFormation.isFormed(state)) {
            return null;
        }
        return MultiblockFormation.findOwner(level, pos, state, null) instanceof MultiblockFormation.OwnerLookup.Found found
                && found.controller() instanceof GearboxControllerBlockEntity gearbox ? gearbox : null;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!MultiblockFormation.isFormed(state)) {
            return InteractionResult.PASS; // unassembled: a plain block, modes only matter once formed
        }
        if (isRadiatorPiece(level, pos, state) || isGearboxPiece(level, pos, state)) {
            return InteractionResult.PASS; // fixed role (goggles show it; a gearbox port always connects): nothing to do on click
        }
        if (!level.isClientSide) {
            if (owner(level, pos, state) == null) {
                player.displayClientMessage(Component.translatable(MSG_NOT_ASSEMBLED), true);
                return InteractionResult.SUCCESS;
            }
            if (player.isShiftKeyDown()) { // shortcut: next sub-mode of the current group
                applyMode(level, pos, player, state.getValue(MODE).nextInGroup());
            } else if (player instanceof ServerPlayer serverPlayer) { // the mode screen
                serverPlayer.openMenu(new SimpleMenuProvider(
                        (id, inventory, p) -> new PortModeMenu(id, inventory, pos),
                        Component.translatable("gui." + ImmersiveEngines.MOD_ID + ".port_mode.title")), buf -> buf.writeBlockPos(pos));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * Sets a port's mode (server; right-click screen and sneak shortcut): only for a port of an assembled engine and a
     * mode whose group is offered. Tells the player the new mode.
     *
     * @return whether the port is a configurable engine port
     */
    public static boolean applyMode(Level level, BlockPos pos, Player player, EnginePortMode mode) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof EnginePortBlock) || !MultiblockFormation.isFormed(state) || isRadiatorPiece(level, pos, state)
                || isGearboxPiece(level, pos, state) || owner(level, pos, state) == null || !mode.group().isAvailable()) {
            return false;
        }
        if (state.getValue(MODE) != mode) {
            level.setBlock(pos, state.setValue(MODE, mode).setValue(POWER, 0), Block.UPDATE_ALL);
        }
        player.displayClientMessage(Component.translatable(MSG_MODE, Component.translatable(MODE_KEY + mode.getSerializedName())), true);
        return true;
    }

    // ---------------------------------------------------------------- redstone output

    @Override
    protected boolean isSignalSource(BlockState state) {
        return state.getValue(MODE).isRedstoneOutput();
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return state.getValue(MODE).isRedstoneOutput() && MultiblockFormation.isFormed(state) ? state.getValue(POWER) : 0;
    }

    // ---------------------------------------------------------------- change handling

    /** Mode and output level never affect structure validity. */
    @Override
    protected boolean isStructuralChange(BlockState oldState, BlockState newState) {
        return !newState.is(this) || oldState.getValue(MultiblockFormation.FORMED) != newState.getValue(MultiblockFormation.FORMED);
    }

    /** True when only the redstone output level differs (frequent; must not invalidate caches). */
    private boolean onlyPowerChanged(BlockState a, BlockState b) {
        return a.is(this) && b.is(this) && a.setValue(POWER, 0) == b.setValue(POWER, 0);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (oldState != state && !onlyPowerChanged(oldState, state)) {
            onPortChanged(level, pos, state);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (newState != state && !onlyPowerChanged(state, newState)) {
            onPortChanged(level, pos, state);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    /** Mode, formed state or presence changed: refresh capability caches and the drivetrain at the port and engine. */
    private static void onPortChanged(Level level, BlockPos pos, BlockState state) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        serverLevel.invalidateCapabilities(pos);
        HighSpeedNetworkManager manager = HighSpeedNetworkManager.get(serverLevel);
        manager.invalidate(pos);
        if (MultiblockFormation.isFormed(state)
                && MultiblockFormation.findOwner(level, pos, state, null) instanceof MultiblockFormation.OwnerLookup.Found found) {
            manager.invalidate(found.controllerPos()); // engine or gearbox
        }
    }
}
