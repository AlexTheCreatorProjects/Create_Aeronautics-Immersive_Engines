package net.alexthecreator.immersive_engines.datagen;

import com.simibubi.create.AllBlocks;
import net.alexthecreator.immersive_engines.block.IEBlocks;
import net.alexthecreator.immersive_engines.component.IEDataComponents;
import net.minecraft.world.level.storage.loot.functions.CopyComponentsFunction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;

import java.util.Set;

public class IEBlockLootTableProvider extends BlockLootSubProvider {
    protected IEBlockLootTableProvider(HolderLookup.Provider registries) {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags(), registries);
    }

    @Override
    protected void generate() {
        // Every block currently drops itself. Blocks that later need special drops (e.g. a broken propeller)
        // should be handled explicitly here before this fallback.
        // Gearbox Casing is a formed Andesite Casing: it gives the casing back.
        dropOther(IEBlocks.GEARBOX_CASING.get(), AllBlocks.ANDESITE_CASING.get());
        // The engine controller keeps its engine (condition, oil, telemetry) on the item.
        add(IEBlocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE_CONTROLLER.get(), block -> createSingleItemTable(block).apply(
                CopyComponentsFunction.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY)
                        .include(IEDataComponents.ENGINE_STATE.get())));
        for (Block block : getKnownBlocks()) {
            // Alternator (Power Grid only): hand-written conditional loot table in src/main/resources, so it is not an
            // unknown-item error without Power Grid.
            if (block == IEBlocks.GEARBOX_CASING.get() || block == IEBlocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE_CONTROLLER.get()
                    || (IEBlocks.ALTERNATOR != null && block == IEBlocks.ALTERNATOR.get())) {
                continue;
            }
            if (block.getLootTable() != BuiltInLootTables.EMPTY) { // e.g. the gasoline fluid block has no loot table
                dropSelf(block);
            }
        }
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        // The Alternator (Power Grid only) has a hand-written conditional loot table in src/main/resources.
        return IEBlocks.BLOCKS.getEntries().stream().map(Holder::value)
                .filter(block -> IEBlocks.ALTERNATOR == null || block != IEBlocks.ALTERNATOR.get())::iterator;
    }
}
