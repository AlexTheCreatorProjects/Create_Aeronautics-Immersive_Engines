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

/**
 * Fluid tag datagen: the engine fuel, coolant, intake air and exhaust tags, filled from other mods' common {@code c:} tags (all optional).
 */
public class IEFluidTagProvider extends FluidTagsProvider {
    public IEFluidTagProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider, @Nullable ExistingFileHelper existingFileHelper) {
        super(output, lookupProvider, ImmersiveEngines.MOD_ID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        // Engines burn anything in these tags. The mod has no fuels of its own: they come from other mods
        // through the common c: tags (optional entries, nothing is required), e.g. Create: Diesel Generators' gasoline,
        // diesel and biodiesel. Modpacks can add more by data pack.
        tag(IETags.Fluids.GASOLINE).addOptionalTag(common("gasoline"));
        tag(IETags.Fluids.DIESEL).addOptionalTag(common("diesel")).addOptionalTag(common("biodiesel"));
        // used only when some mod adds them (EngineType#activeFuel), else those engines burn diesel
        tag(IETags.Fluids.KEROSENE).addOptionalTag(common("kerosene"));
        tag(IETags.Fluids.HEAVY_OIL).addOptionalTag(common("heavy_oil"));
        // optional air intake and exhaust (Create: The Factory Must Grow has both; ids not checked against
        // its jar, all entries optional, so a wrong id only means nothing is matched)
        tag(IETags.Fluids.INTAKE_AIR).addOptionalTag(common("air"))
                .addOptional(ResourceLocation.fromNamespaceAndPath("tfmg", "air"));
        tag(IETags.Fluids.EXHAUST).addOptionalTag(common("exhaust")).addOptionalTag(common("carbon_dioxide"))
                .addOptional(ResourceLocation.fromNamespaceAndPath("tfmg", "carbon_dioxide"));
        // Engine Fuel Tanks hold every engine fuel; addons add their fuel tags here.
        tag(IETags.Fluids.ENGINE_FUEL).addTag(IETags.Fluids.GASOLINE).addTag(IETags.Fluids.DIESEL)
                .addTag(IETags.Fluids.KEROSENE).addTag(IETags.Fluids.HEAVY_OIL);
    }

    private static ResourceLocation common(String path) {
        return ResourceLocation.fromNamespaceAndPath("c", path);
    }
}
