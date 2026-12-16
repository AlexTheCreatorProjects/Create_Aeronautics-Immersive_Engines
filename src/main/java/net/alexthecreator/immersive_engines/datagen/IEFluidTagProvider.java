package net.alexthecreator.immersive_engines.datagen;

import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.fluid.IEFluids;
import net.alexthecreator.immersive_engines.util.IETags;
import net.minecraft.core.HolderLookup;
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
        // Engines burn anything in this tag. Modpacks can add other mods' gasoline via a data pack.
        tag(IETags.Fluids.GASOLINE).add(IEFluids.GASOLINE.get(), IEFluids.FLOWING_GASOLINE.get());
        tag(IETags.Fluids.DIESEL).add(IEFluids.DIESEL.get(), IEFluids.FLOWING_DIESEL.get());
        // Engine Fuel Tanks hold every engine fuel (Prerelease11); addons add their fuel tags here.
        tag(IETags.Fluids.ENGINE_FUEL).addTag(IETags.Fluids.GASOLINE).addTag(IETags.Fluids.DIESEL);
    }
}
