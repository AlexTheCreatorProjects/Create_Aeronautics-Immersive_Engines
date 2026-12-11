package net.alexthecreator.immersive_engines.block.custom;

import net.alexthecreator.immersive_engines.multiblock.SlottedMultiblockPart;
import com.mojang.serialization.MapCodec;
import net.alexthecreator.immersive_engines.multiblock.MultiblockFormation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/**
 * Engine Casing: the generic structural engine part. Engines use it in several slots that look different when formed
 * (for the I4: {@link #PIECE_SIDE} beside the cylinders — those slots also accept an Engine Port — and
 * {@link #PIECE_LOWER} under the cylinders, which do not). The slot's look comes from {@link MultiblockFormation#PIECE},
 * set by the multiblock definition on formation.
 */
public class EngineCasingBlock extends MultiblockPartBlock implements SlottedMultiblockPart {
    public static final MapCodec<EngineCasingBlock> CODEC = simpleCodec(EngineCasingBlock::new);
    /** Formed look: side skirt (port slots). */
    public static final int PIECE_SIDE = 0;
    /** Formed look: lower engine block under the cylinders (where the crankcase used to be). */
    public static final int PIECE_LOWER = 1;
    /** Formed look: a cell of the Radiator (external cooling multiblock, Prerelease6). */
    public static final int PIECE_RADIATOR = 2;

    public EngineCasingBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(MultiblockFormation.PIECE, PIECE_SIDE));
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
}
