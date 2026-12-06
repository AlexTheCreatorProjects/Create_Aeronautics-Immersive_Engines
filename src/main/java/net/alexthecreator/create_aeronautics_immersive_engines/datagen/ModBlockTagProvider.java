package net.alexthecreator.create_aeronautics_immersive_engines.datagen;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.block.IEBlocks;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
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

    private static final TagKey<Block> SABLE_HEAVY = sable("heavy");
    private static final TagKey<Block> SABLE_SUPER_HEAVY = sable("super_heavy");
    private static final TagKey<Block> SABLE_LIGHT = sable("light");

    private static TagKey<Block> sable(String path) {
        return TagKey.create(net.minecraft.core.registries.Registries.BLOCK, net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("sable", path));
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        // All current blocks are machined metal parts with requiresCorrectToolForDrops():
        // mined with a pickaxe, iron tier or better.
        Block[] metalParts = IEBlocks.BLOCKS.getEntries().stream().map(Holder::value)
                .filter(block -> !(block instanceof LiquidBlock) && block != IEBlocks.GEARBOX_CASING.get()).toArray(Block[]::new);
        // Gearbox Casing behaves like Create's Andesite Casing: axe or pickaxe, any tier.
        tag(BlockTags.MINEABLE_WITH_AXE).add(IEBlocks.GEARBOX_CASING.get());
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(IEBlocks.GEARBOX_CASING.get());
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(metalParts);
        tag(BlockTags.NEEDS_IRON_TOOL).add(metalParts);

        // Ship mass (Sable / Create Aeronautics): Sable's own mass tags, 1 kpg = one default block (untagged blocks
        // weigh 1). Solid machined steel and cast-iron parts are heavy (2 kpg), the gigantic hub with its reduction gear
        // super heavy (4 kpg), the thin high-speed shaft light (0.5 kpg). Sheet-metal tank, clutches, propeller and
        // Gearbox Casing (an Andesite Casing) keep the default. Sable reads these tags only when it is installed.
        tag(SABLE_HEAVY).add(IEBlocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE_CONTROLLER.get(), IEBlocks.ENGINE_CASING.get(),
                IEBlocks.ENGINE_PORT.get(), IEBlocks.ENGINE_CYLINDER.get(), IEBlocks.ENGINE_CYLINDER_HEAD.get(),
                IEBlocks.ENGINE_MAINTENANCE_HATCH.get(), IEBlocks.MECHANICAL_GEARBOX_CONTROLLER.get(),
                IEBlocks.ADVANCED_GEARBOX_CONTROLLER.get(), IEBlocks.HIGH_SPEED_CONVERTER.get(),
                IEBlocks.LARGE_PROPELLER_MOUNT.get(), IEBlocks.GIGANTIC_PROPELLER_CASING.get());
        tag(SABLE_SUPER_HEAVY).add(IEBlocks.GIGANTIC_PROPELLER_CONTROLLER.get());
        tag(SABLE_LIGHT).add(IEBlocks.HIGH_SPEED_SHAFT.get());
    }
}
