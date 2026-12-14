package net.alexthecreator.immersive_engines.block.custom;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.DirectionalBlock;

/**
 * Large Propeller Mount: what a High-Speed Large Propeller leaves behind when its blades break, and the hub carrier in
 * the centre of a Gigantic Propeller's front face (a Multiblock Part while that housing is formed).
 */
public class LargePropellerMountBlock extends FacingBlock {
    public static final MapCodec<LargePropellerMountBlock> CODEC = simpleCodec(LargePropellerMountBlock::new);

    public LargePropellerMountBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends DirectionalBlock> codec() {
        return CODEC;
    }
}
