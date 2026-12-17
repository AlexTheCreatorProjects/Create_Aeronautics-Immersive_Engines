package net.alexthecreator.immersive_engines.datagen;

import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.fluid.IEFluids;
import net.alexthecreator.immersive_engines.util.IETags;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.FluidTagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CompletableFuture;

public class IEFluidTagProvider extends FluidTagsProvider {
    public IEFluidTagProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider, @Nullable ExistingFileHelper existingFileHelper) {
        super(output, lookupProvider, ImmersiveEngines.MOD_ID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        // Engines burn anything in these tags. Other mods' fuels come in through the common c: tags (optional entries, so
        // nothing is required; e.g. Create: Diesel Generators' gasoline, diesel and biodiesel, Prerelease11.3).
        tag(IETags.Fluids.GASOLINE).add(IEFluids.GASOLINE.get(), IEFluids.FLOWING_GASOLINE.get()).addOptionalTag(common("gasoline"));
        tag(IETags.Fluids.DIESEL).add(IEFluids.DIESEL.get(), IEFluids.FLOWING_DIESEL.get())
                .addOptionalTag(common("diesel")).addOptionalTag(common("biodiesel"));
        // ... and ours are offered to other mods the same way.
        tag(TagKey.create(Registries.FLUID, common("gasoline"))).add(IEFluids.GASOLINE.get(), IEFluids.FLOWING_GASOLINE.get());
        tag(TagKey.create(Registries.FLUID, common("diesel"))).add(IEFluids.DIESEL.get(), IEFluids.FLOWING_DIESEL.get());
        // Engine Fuel Tanks hold every engine fuel (Prerelease11); addons add their fuel tags here.
        tag(IETags.Fluids.ENGINE_FUEL).addTag(IETags.Fluids.GASOLINE).addTag(IETags.Fluids.DIESEL);
    }

    private static ResourceLocation common(String path) {
        return ResourceLocation.fromNamespaceAndPath("c", path);
    }
}
