package net.alexthecreator.create_aeronautics_immersive_engines.datagen;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.block.ModBlocks;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CompletableFuture;

public class ModBlockTagProvider extends BlockTagsProvider {
    public ModBlockTagProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider, @Nullable ExistingFileHelper existingFileHelper) {
        super(output, lookupProvider, CreateAeronauticsImmersiveEngines.MOD_ID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        // All current blocks are machined metal parts with requiresCorrectToolForDrops():
        // mined with a pickaxe, iron tier or better.
        Block[] metalParts = ModBlocks.BLOCKS.getEntries().stream().map(Holder::value)
                .filter(block -> !(block instanceof LiquidBlock)).toArray(Block[]::new);
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(metalParts);
        tag(BlockTags.NEEDS_IRON_TOOL).add(metalParts);
    }
}
