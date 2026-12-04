package net.alexthecreator.create_aeronautics_immersive_engines.block.custom;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllBlocks;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.MultiblockFormation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Gearbox Casing: what a Create Andesite Casing becomes while it is part of a formed gearbox (see
 * {@link net.alexthecreator.create_aeronautics_immersive_engines.multiblock.MultiblockMember#formedAs}). Unlike Create's
 * casing it has a formed state, so breaking or replacing it notifies the gearbox at once.
 *
 * <p>Hidden: no item (not in creative tabs or JEI); drops and pick-blocks Create's Andesite Casing, looks like it
 * (Create's connected textures, registered on the client) and stays an ordinary full cube while formed. It is turned
 * back into Andesite Casing when the gearbox is disassembled, and heals into one if its gearbox vanished (e.g. while
 * its chunk was unloaded).
 */
public class GearboxCasingBlock extends MultiblockPartBlock {
    public static final MapCodec<GearboxCasingBlock> CODEC = simpleCodec(GearboxCasingBlock::new);

    public GearboxCasingBlock(Properties properties) {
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

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return AllBlocks.ANDESITE_CASING.asStack();
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    /** Orphaned (no gearbox owns it) or never formed: become an Andesite Casing again. */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!MultiblockFormation.isFormed(state)
                || MultiblockFormation.findOwner(level, pos, state, null) instanceof MultiblockFormation.OwnerLookup.None) {
            level.setBlock(pos, AllBlocks.ANDESITE_CASING.getDefaultState(), Block.UPDATE_ALL);
        }
    }
}
