package net.alexthecreator.create_aeronautics_immersive_engines.block.custom;

import com.mojang.serialization.MapCodec;
import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.network.NetworkTopology;
import net.alexthecreator.create_aeronautics_immersive_engines.network.PortLayouts;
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
import net.minecraft.world.phys.BlockHitResult;

/**
 * High-Speed Clutch: connects its two end faces along AXIS. ENGAGED (default) = one rigid part (1:1);
 * disengaged = two independent parts. Right-click toggles, sneak + right-click shows diagnostics.
 *
 * <p>Switching is safe at any speed: the state change invalidates the network; on engaging, both sides lock at the
 * angular-momentum-conserving common speed (see the network package), on disengaging each side keeps its speed.
 * There is no slip phase and no wear yet (Stage 7).
 */
public class HighSpeedClutchBlock extends HighSpeedAxisBlock {
    public static final MapCodec<HighSpeedClutchBlock> CODEC = simpleCodec(HighSpeedClutchBlock::new);
    public static final BooleanProperty ENGAGED = BooleanProperty.create("engaged");
    public static final String MSG_ENGAGED = "message." + CreateAeronauticsImmersiveEngines.MOD_ID + ".clutch.engaged";
    public static final String MSG_DISENGAGED = "message." + CreateAeronauticsImmersiveEngines.MOD_ID + ".clutch.disengaged";

    public HighSpeedClutchBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(ENGAGED, true));
    }

    @Override
    public MapCodec<? extends RotatedPillarBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ENGAGED);
    }

    @Override
    protected int groupCount(BlockState state) {
        return state.getValue(ENGAGED) ? 1 : 2;
    }

    @Override
    public NetworkTopology.Component drivetrainComponent(BlockState state, BlockPos pos) {
        boolean engaged = state.getValue(ENGAGED);
        return new NetworkTopology.Component(PortLayouts.axial(state.getValue(AXIS), 0, engaged ? 0 : 1), SAFE_RPM, null);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (player.isShiftKeyDown()) {
            showDiagnostics(state, level, pos, player);
        } else if (!level.isClientSide) {
            boolean engaged = !state.getValue(ENGAGED);
            level.setBlock(pos, state.setValue(ENGAGED, engaged), Block.UPDATE_ALL);
            player.displayClientMessage(Component.translatable(engaged ? MSG_ENGAGED : MSG_DISENGAGED), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
