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
import net.minecraft.core.registries.BuiltInRegistries;
import org.jetbrains.annotations.Nullable;

/**
 * Tag keys of the mod (blocks, items, fluids) in one place, so code and datagen use the same ids.
 */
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
        /** Fluids burned by diesel engines. Add other mods' diesel here via data pack. */
        public static final TagKey<Fluid> DIESEL = createTag("diesel");
        /** Turbofan fuel when any mod adds kerosene (#c:kerosene); empty = the turbofan burns diesel. */
        public static final TagKey<Fluid> KEROSENE = createTag("kerosene");
        /** Gigantic Marine Diesel fuel when any mod adds heavy oil (#c:heavy_oil); empty = diesel. */
        public static final TagKey<Fluid> HEAVY_OIL = createTag("heavy_oil");
        /** Intake air from other mods (e.g. #c:air): Air In ports take it and engines run stronger. */
        public static final TagKey<Fluid> INTAKE_AIR = createTag("intake_air");
        /** Exhaust gas from other mods: the first fluid here is what Exhaust Out ports give out. */
        public static final TagKey<Fluid> EXHAUST = createTag("exhaust");

        /** Whether any loaded fluid is in {@code tag} (tags are synced, so this works on both sides). */
        public static boolean hasAny(TagKey<Fluid> tag) {
            return BuiltInRegistries.FLUID.getTag(tag).map(set -> set.size() > 0).orElse(false);
        }

        /** First fluid in {@code tag} (a source fluid if there is one), or null. */
        public static @Nullable Fluid first(TagKey<Fluid> tag) {
            Fluid any = null;
            for (var holder : BuiltInRegistries.FLUID.getTagOrEmpty(tag)) {
                Fluid fluid = holder.value();
                if (fluid.isSource(fluid.defaultFluidState())) {
                    return fluid;
                }
                if (any == null) {
                    any = fluid;
                }
            }
            return any;
        }
        /**
         * Everything an Engine Fuel Tank holds: every engine fuel tag (#gasoline, #diesel; addons add
         * theirs). Each engine burns only its own fuel ({@code EngineType#fuel}).
         */
        public static final TagKey<Fluid> ENGINE_FUEL = createTag("engine_fuel");

        private static TagKey<Fluid> createTag(String name) {
            return FluidTags.create(ResourceLocation.fromNamespaceAndPath(ImmersiveEngines.MOD_ID, name));
        }
    }
}
