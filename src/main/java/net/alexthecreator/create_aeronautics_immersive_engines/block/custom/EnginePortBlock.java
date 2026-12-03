package net.alexthecreator.create_aeronautics_immersive_engines.block.custom;

import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.GearboxControllerBlockEntity;
import com.mojang.serialization.MapCodec;
import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.MultiblockFormation;
import net.alexthecreator.create_aeronautics_immersive_engines.network.HighSpeedNetworkManager;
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
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Engine Port: an optional replacement for an Engine Casing in a port slot of an engine, and the input/output of a
 * gearbox (see
 * {@link net.alexthecreator.create_aeronautics_immersive_engines.multiblock.IEMultiblocks#portSlots}).
 * Right-click cycles its {@link EnginePortMode} group, sneak + right-click (empty hand) the redstone sub-mode. Its
 * function only works while the engine is formed; the drivetrain and redstone-control connection is the port's outer
 * face (away from the engine).
 *
 * <p>Redstone: the controller polls control ports each tick (no neighbour-update handling here, so no update loops) and
 * writes the output level of output ports into {@link #POWER} only when it changes, at most every 4 ticks
 * ({@link EngineControllerBlockEntity}). Output ports emit a weak signal on all sides while formed.
 */
public class EnginePortBlock extends MultiblockPartBlock {
    public static final MapCodec<EnginePortBlock> CODEC = simpleCodec(EnginePortBlock::new);
    public static final EnumProperty<EnginePortMode> MODE = EnumProperty.create("mode", EnginePortMode.class);
    /** Redstone output level of an output-mode port (written by the controller; 0 for other modes). */
    public static final IntegerProperty POWER = BlockStateProperties.POWER;
    /** Formed look: {@link #PIECE_ENGINE} (engine side skirt) or {@link #PIECE_GEARBOX} (plain port on a gearbox end face). */
    public static final int PIECE_ENGINE = 0;
    public static final int PIECE_GEARBOX = 1;
    public static final String MSG_MODE = "message." + CreateAeronauticsImmersiveEngines.MOD_ID + ".engine_port.mode";
    public static final String MODE_KEY = "message." + CreateAeronauticsImmersiveEngines.MOD_ID + ".engine_port.mode.";

    public EnginePortBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(MODE, EnginePortMode.POWER_OUTPUT).setValue(POWER, 0)
                .setValue(MultiblockFormation.PIECE, PIECE_ENGINE));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(MODE, POWER, MultiblockFormation.PIECE);
    }

    /** The formed engine this port belongs to, or null. */
    public static @Nullable EngineControllerBlockEntity owner(Level level, BlockPos pos, BlockState state) {
        if (!MultiblockFormation.isFormed(state)) {
            return null;
        }
        return MultiblockFormation.findOwner(level, pos, state, null) instanceof MultiblockFormation.OwnerLookup.Found found
                && found.controller() instanceof EngineControllerBlockEntity engine ? engine : null;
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
        if (!level.isClientSide) {
            EnginePortMode current = state.getValue(MODE);
            EnginePortMode mode = player.isShiftKeyDown() ? current.nextInGroup() : current.next();
            if (mode != current) {
                level.setBlock(pos, state.setValue(MODE, mode).setValue(POWER, 0), Block.UPDATE_ALL);
            }
            player.displayClientMessage(Component.translatable(MSG_MODE, Component.translatable(MODE_KEY + mode.getSerializedName())), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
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
