package net.alexthecreator.create_aeronautics_immersive_engines.datagen;

import com.simibubi.create.AllBlocks;
import net.alexthecreator.create_aeronautics_immersive_engines.block.IEBlocks;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;

import java.util.Set;

public class ModBlockLootTableProvider extends BlockLootSubProvider {
    protected ModBlockLootTableProvider(HolderLookup.Provider registries) {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags(), registries);
    }

    @Override
    protected void generate() {
        // Every block currently drops itself. Blocks that later need special drops (e.g. a broken propeller)
        // should be handled explicitly here before this fallback.
        // Gearbox Casing is a formed Andesite Casing: it gives the casing back.
        dropOther(IEBlocks.GEARBOX_CASING.get(), AllBlocks.ANDESITE_CASING.get());
        for (Block block : getKnownBlocks()) {
            if (block == IEBlocks.GEARBOX_CASING.get()) {
                continue;
            }
            if (block.getLootTable() != BuiltInLootTables.EMPTY) { // e.g. the gasoline fluid block has no loot table
                dropSelf(block);
            }
        }
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        return IEBlocks.BLOCKS.getEntries().stream().map(Holder::value)::iterator;
    }
}
