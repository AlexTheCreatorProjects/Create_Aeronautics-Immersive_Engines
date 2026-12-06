package net.alexthecreator.create_aeronautics_immersive_engines.block.custom;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.Block;

/**
 * Gigantic Propeller Casing: the 26 blocks of the 3×3×3 housing around the Gigantic Propeller Controller. A plain
 * multiblock member; it stays an ordinary full cube while formed (the housing is solid, only the rotor in front of it
 * is drawn separately).
 */
public class GiganticPropellerCasingBlock extends MultiblockPartBlock {
    public static final MapCodec<GiganticPropellerCasingBlock> CODEC = simpleCodec(GiganticPropellerCasingBlock::new);

    public GiganticPropellerCasingBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected boolean usesFormedAppearance() {
        return false;
    }
}
