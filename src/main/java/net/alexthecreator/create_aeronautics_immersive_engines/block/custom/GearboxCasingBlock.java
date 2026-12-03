package net.alexthecreator.create_aeronautics_immersive_engines.block.custom;

import com.mojang.serialization.MapCodec;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.GearboxControllerBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.MultiblockFormation;
import net.alexthecreator.create_aeronautics_immersive_engines.network.HighSpeedNetworkManager;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import org.jetbrains.annotations.Nullable;

/**
 * Gearbox Casing: every block of both gearbox multiblocks except the controller. When formed, the centre of each end
 * face becomes the gearbox's {@link #PIECE_INPUT input} or {@link #PIECE_OUTPUT output} shaft connection (its outer
 * face); see {@link net.alexthecreator.create_aeronautics_immersive_engines.network.LevelTopologyView}.
 */
public class GearboxCasingBlock extends MultiblockPartBlock {
    public static final MapCodec<GearboxCasingBlock> CODEC = simpleCodec(GearboxCasingBlock::new);
    public static final int PIECE_BODY = 0;
    public static final int PIECE_INPUT = 1;
    public static final int PIECE_OUTPUT = 2;

    public GearboxCasingBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(MultiblockFormation.PIECE, PIECE_BODY));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(MultiblockFormation.PIECE);
    }

    public static boolean isFormedShaftPiece(BlockState state) {
        return state.getBlock() instanceof GearboxCasingBlock && MultiblockFormation.isFormed(state)
                && state.getValue(MultiblockFormation.PIECE) != PIECE_BODY;
    }

    /** The formed gearbox this casing belongs to, or null. */
    public static @Nullable GearboxControllerBlockEntity owner(Level level, BlockPos pos, BlockState state) {
        if (!MultiblockFormation.isFormed(state)) {
            return null;
        }
        return MultiblockFormation.findOwner(level, pos, state, null) instanceof MultiblockFormation.OwnerLookup.Found found
                && found.controller() instanceof GearboxControllerBlockEntity gearbox ? gearbox : null;
    }

    /** Input/output connections appear and disappear with formation: refresh the drivetrain there. */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if ((isFormedShaftPiece(state) || isFormedShaftPiece(oldState)) && oldState != state) {
            HighSpeedNetworkManager.onBlockChanged(level, pos);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if ((isFormedShaftPiece(state) || isFormedShaftPiece(newState)) && newState != state) {
            HighSpeedNetworkManager.onBlockChanged(level, pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
