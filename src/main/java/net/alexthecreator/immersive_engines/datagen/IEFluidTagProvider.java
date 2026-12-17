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
        // Engines burn anything in these tags. The mod has no fuels of its own (Prerelease11.4): they come from other mods
        // through the common c: tags (optional entries, nothing is required), e.g. Create: Diesel Generators' gasoline,
        // diesel and biodiesel. Modpacks can add more by data pack.
        tag(IETags.Fluids.GASOLINE).addOptionalTag(common("gasoline"));
        tag(IETags.Fluids.DIESEL).addOptionalTag(common("diesel")).addOptionalTag(common("biodiesel"));
        // Engine Fuel Tanks hold every engine fuel (Prerelease11); addons add their fuel tags here.
        tag(IETags.Fluids.ENGINE_FUEL).addTag(IETags.Fluids.GASOLINE).addTag(IETags.Fluids.DIESEL);
    }

    private static ResourceLocation common(String path) {
        return ResourceLocation.fromNamespaceAndPath("c", path);
    }
}
