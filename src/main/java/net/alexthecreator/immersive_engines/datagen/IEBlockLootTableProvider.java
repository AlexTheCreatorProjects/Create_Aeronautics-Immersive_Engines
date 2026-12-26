package net.alexthecreator.immersive_engines.datagen;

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
import java.util.List;
import net.alexthecreator.immersive_engines.api.engine.EngineTypes;

/**
 * Block loot table datagen: what each block drops (controllers and propellers keep their stored data on the dropped item).
 */
public class IEBlockLootTableProvider extends BlockLootSubProvider {
    protected IEBlockLootTableProvider(HolderLookup.Provider registries) {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags(), registries);
    }

    /** The mod's own engine controllers (every engine type with a controller of this mod). */
    private static List<Block> engineControllers() {
        return EngineTypes.all().stream().map(type -> (Block) type.controller().get())
                .filter(block -> IEBlocks.BLOCKS.getEntries().stream().anyMatch(entry -> entry.get() == block)).toList();
    }

    @Override
    protected void generate() {
        // Every block currently drops itself. Blocks that later need special drops (e.g. a broken propeller)
        // should be handled explicitly here before this fallback.
        // The engine controller keeps its engine (condition, oil, telemetry) on the item.
        for (Block controller : engineControllers()) {
            add(controller, block -> createSingleItemTable(block).apply(
                    CopyComponentsFunction.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY)
                            .include(IEDataComponents.ENGINE_STATE.get())));
        }
        // The large propeller keeps its blade fatigue on the item.
        add(IEBlocks.HIGH_SPEED_LARGE_PROPELLER.get(), block -> createSingleItemTable(block).apply(
                CopyComponentsFunction.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY)
                        .include(IEDataComponents.BLADE_FATIGUE.get())));
        for (Block block : getKnownBlocks()) {
            // Alternator (Power Grid only): hand-written conditional loot table in src/main/resources, so it is not an
            // unknown-item error without Power Grid.
            if (engineControllers().contains(block)
                    || block == IEBlocks.HIGH_SPEED_LARGE_PROPELLER.get()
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
