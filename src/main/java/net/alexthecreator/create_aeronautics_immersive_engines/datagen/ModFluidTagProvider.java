package net.alexthecreator.create_aeronautics_immersive_engines.datagen;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.fluid.ModFluids;
import net.alexthecreator.create_aeronautics_immersive_engines.util.ModTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.FluidTagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CompletableFuture;

public class ModFluidTagProvider extends FluidTagsProvider {
    public ModFluidTagProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider, @Nullable ExistingFileHelper existingFileHelper) {
        super(output, lookupProvider, CreateAeronauticsImmersiveEngines.MOD_ID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        // Engines burn anything in this tag. Modpacks can add other mods' gasoline via a data pack.
        tag(ModTags.Fluids.GASOLINE).add(ModFluids.GASOLINE.get(), ModFluids.FLOWING_GASOLINE.get());
    }
}
