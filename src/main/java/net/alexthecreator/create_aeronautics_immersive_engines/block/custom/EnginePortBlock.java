package net.alexthecreator.create_aeronautics_immersive_engines.block.custom;

import com.mojang.serialization.MapCodec;
import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.MultiblockFormation;
import net.alexthecreator.create_aeronautics_immersive_engines.network.HighSpeedNetworkManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Engine Port: an optional replacement for an Engine Casing in a port slot of an engine (see
 * {@link net.alexthecreator.create_aeronautics_immersive_engines.multiblock.ModMultiblocks#portSlots}).
 * Right-click cycles its {@link EnginePortMode}. Its function only works while the engine is formed; the drivetrain
 * connection uses the port's outer face (away from the engine).
 */
public class EnginePortBlock extends MultiblockPartBlock {
    public static final MapCodec<EnginePortBlock> CODEC = simpleCodec(EnginePortBlock::new);
    public static final EnumProperty<EnginePortMode> MODE = EnumProperty.create("mode", EnginePortMode.class);
    public static final String MSG_MODE = "message." + CreateAeronauticsImmersiveEngines.MOD_ID + ".engine_port.mode";
    public static final String MODE_KEY = "message." + CreateAeronauticsImmersiveEngines.MOD_ID + ".engine_port.mode.";

    public EnginePortBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(MODE, EnginePortMode.POWER_OUTPUT));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(MODE);
    }

    /** The formed engine this port belongs to, or null. */
    public static @Nullable EngineControllerBlockEntity owner(Level level, BlockPos pos, BlockState state) {
        if (!MultiblockFormation.isFormed(state)) {
            return null;
        }
        return MultiblockFormation.findOwner(level, pos, state, null) instanceof MultiblockFormation.OwnerLookup.Found found
                && found.controller() instanceof EngineControllerBlockEntity engine ? engine : null;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide) {
            EnginePortMode mode = state.getValue(MODE).next();
            level.setBlock(pos, state.setValue(MODE, mode), Block.UPDATE_ALL);
            player.displayClientMessage(Component.translatable(MSG_MODE, Component.translatable(MODE_KEY + mode.getSerializedName())), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (oldState != state) {
            onPortChanged(level, pos, state);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (newState != state) {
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
        EngineControllerBlockEntity owner = owner(level, pos, state);
        if (owner != null) {
            manager.invalidate(owner.getBlockPos());
        }
    }
}
