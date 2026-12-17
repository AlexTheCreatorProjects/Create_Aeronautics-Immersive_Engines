package net.alexthecreator.immersive_engines.gametest;

import net.alexthecreator.immersive_engines.util.IETags;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;

/**
 * Fuels for GameTests (Prerelease11.4: the mod has none of its own). The first source fluid in the engine fuel tags,
 * which come from other mods through the common c: tags — in the dev runtime Create: Diesel Generators. The GameTests
 * that burn fuel therefore need such a mod installed (all four {@code gameTest*} setups include it).
 */
final class TestFuels {
    private TestFuels() {
    }

    static Fluid gasoline() {
        return firstSource(IETags.Fluids.GASOLINE);
    }

    static Fluid diesel() {
        return firstSource(IETags.Fluids.DIESEL);
    }

    private static Fluid firstSource(TagKey<Fluid> tag) {
        return BuiltInRegistries.FLUID.getTag(tag).stream()
                .flatMap(set -> set.stream())
                .map(Holder::value)
                .filter(fluid -> fluid.isSource(fluid.defaultFluidState()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("no fuel in #" + tag.location()
                        + " — the GameTests need a mod with c: fuels (e.g. Create: Diesel Generators)"));
    }
}
