package net.alexthecreator.immersive_engines.block.custom;

import net.alexthecreator.immersive_engines.multiblock.SlottedMultiblockPart;

/** Plain engine member (cylinder, cylinder head): a multiblock part whose formed look is its cell of the engine model. */
public class EngineMemberBlock extends MultiblockPartBlock implements SlottedMultiblockPart {
    public EngineMemberBlock(Properties properties) {
        super(properties);
    }
}
