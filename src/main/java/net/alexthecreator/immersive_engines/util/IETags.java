package net.alexthecreator.immersive_engines.util;

import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;

public class IETags {
    public static class Blocks {


        private static TagKey<Block> createTag(String name) {
            return BlockTags.create(ResourceLocation.fromNamespaceAndPath(ImmersiveEngines.MOD_ID, name));
        }
    }

    public static class Items {


        private static TagKey<Item> createTag(String name) {
            return ItemTags.create(ResourceLocation.fromNamespaceAndPath(ImmersiveEngines.MOD_ID, name));
        }
    }

    public static class Fluids {
        /** Fluids accepted as gasoline by gasoline engines. Add other mods' gasoline here via data pack. */
        public static final TagKey<Fluid> GASOLINE = createTag("gasoline");

        private static TagKey<Fluid> createTag(String name) {
            return FluidTags.create(ResourceLocation.fromNamespaceAndPath(ImmersiveEngines.MOD_ID, name));
        }
    }
}
