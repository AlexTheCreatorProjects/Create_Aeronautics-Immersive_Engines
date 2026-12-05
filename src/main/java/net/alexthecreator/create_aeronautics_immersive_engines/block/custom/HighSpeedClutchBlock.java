package net.alexthecreator.create_aeronautics_immersive_engines.block.custom;

import com.mojang.serialization.MapCodec;
import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.NetworkTopology;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.PortLayouts;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * High-Speed Clutch: connects its two end faces along AXIS. ENGAGED (default) = one rigid part (1:1);
 * disengaged = two independent parts.
 *
 * <p>Control {@link #MODE}: MANUAL (default) = right-click toggles. REDSTONE = no signal engaged, any signal
 * (power &gt; 0) disengaged; right-click only reports that redstone is in control. Sneak + right-click with an empty
 * hand switches the mode (switching to REDSTONE applies the current signal at once).
 *
 * <p>Switching is safe at any speed: the state change invalidates the network; on engaging, both sides lock at the
 * angular-momentum-conserving common speed (see the network package), on disengaging each side keeps its speed.
 * There is no slip phase and no wear yet (Stage 7).
 */
public class HighSpeedClutchBlock extends HighSpeedAxisBlock {
    public static final MapCodec<HighSpeedClutchBlock> CODEC = simpleCodec(HighSpeedClutchBlock::new);
    public static final BooleanProperty ENGAGED = BooleanProperty.create("engaged");
    public static final EnumProperty<ClutchControlMode> MODE = EnumProperty.create("mode", ClutchControlMode.class);
    private static final String MSG = "message." + CreateAeronauticsImmersiveEngines.MOD_ID + ".clutch.";
    public static final String MSG_ENGAGED = MSG + "engaged";
    public static final String MSG_DISENGAGED = MSG + "disengaged";
    public static final String MSG_MODE_MANUAL = MSG + "mode.manual";
    public static final String MSG_MODE_REDSTONE = MSG + "mode.redstone";
    public static final String MSG_REDSTONE_CONTROLLED = MSG + "redstone_controlled";

    public HighSpeedClutchBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(ENGAGED, true).setValue(MODE, ClutchControlMode.MANUAL));
    }

    @Override
    public MapCodec<? extends RotatedPillarBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ENGAGED, MODE);
    }

    @Override
    public NetworkTopology.Component drivetrainComponent(BlockState state, BlockPos pos) {
        boolean engaged = state.getValue(ENGAGED);
        return new NetworkTopology.Component(PortLayouts.axial(state.getValue(AXIS), 0, engaged ? 0 : 1), SAFE_RPM, null);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide) {
            if (player.isShiftKeyDown()) {
                ClutchControlMode mode = state.getValue(MODE).next();
                BlockState next = state.setValue(MODE, mode);
                if (mode == ClutchControlMode.REDSTONE) {
                    next = next.setValue(ENGAGED, !level.hasNeighborSignal(pos));
                }
                level.setBlock(pos, next, Block.UPDATE_ALL);
                player.displayClientMessage(Component.translatable(
                        mode == ClutchControlMode.REDSTONE ? MSG_MODE_REDSTONE : MSG_MODE_MANUAL), true);
            } else if (state.getValue(MODE) == ClutchControlMode.REDSTONE) {
                player.displayClientMessage(Component.translatable(MSG_REDSTONE_CONTROLLED), true);
            } else {
                boolean engaged = !state.getValue(ENGAGED);
                level.setBlock(pos, state.setValue(ENGAGED, engaged), Block.UPDATE_ALL);
                player.displayClientMessage(Component.translatable(engaged ? MSG_ENGAGED : MSG_DISENGAGED), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos,
                                   boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
        if (!level.isClientSide && state.getValue(MODE) == ClutchControlMode.REDSTONE) {
            boolean engaged = !level.hasNeighborSignal(pos);
            if (engaged != state.getValue(ENGAGED)) {
                level.setBlock(pos, state.setValue(ENGAGED, engaged), Block.UPDATE_ALL);
            }
        }
    }
}
