package net.alexthecreator.create_aeronautics_immersive_engines.datagen;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import net.alexthecreator.create_aeronautics_immersive_engines.block.IEBlocks;
import net.alexthecreator.create_aeronautics_immersive_engines.config.RecipeEnabledCondition;
import net.alexthecreator.create_aeronautics_immersive_engines.item.IEItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.conditions.IConditionBuilder;

import java.util.concurrent.CompletableFuture;

/**
 * Recipes. FIRST-PASS balance (Stage 7), uses Create ingredients (Create is a required dependency). Every recipe is
 * wrapped in a {@link RecipeEnabledCondition} so it can be switched off in the common config.
 * Other blocks still have no recipe (pending design decision).
 */
public class ModRecipeProvider extends RecipeProvider implements IConditionBuilder {
    public ModRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(RecipeOutput recipeOutput) {
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, IEItems.DRIVETRAIN_ANALYZER.get())
                .pattern(" T ")
                .pattern("SRS")
                .pattern(" S ")
                .define('T', AllItems.ELECTRON_TUBE.get())
                .define('S', AllItems.IRON_SHEET.get())
                .define('R', Items.REDSTONE)
                .unlockedBy("has_electron_tube", has(AllItems.ELECTRON_TUBE.get()))
                .save(recipeOutput.withConditions(new RecipeEnabledCondition("drivetrain_analyzer")));

        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, IEBlocks.GEARBOX_CASING.get(), 4)
                .pattern("S S")
                .pattern(" C ")
                .pattern("S S")
                .define('S', AllItems.IRON_SHEET.get())
                .define('C', AllBlocks.ANDESITE_CASING.get())
                .unlockedBy("has_andesite_casing", has(AllBlocks.ANDESITE_CASING.get()))
                .save(recipeOutput.withConditions(new RecipeEnabledCondition("gearbox_casing")));

        // Mechanical: cogwheels and a Create gearbox.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, IEBlocks.MECHANICAL_GEARBOX_CONTROLLER.get())
                .pattern("LCL")
                .pattern("GBG")
                .pattern("LCL")
                .define('L', AllBlocks.LARGE_COGWHEEL.get())
                .define('C', AllBlocks.COGWHEEL.get())
                .define('G', IEBlocks.GEARBOX_CASING.get())
                .define('B', AllBlocks.GEARBOX.get())
                .unlockedBy("has_gearbox_casing", has(IEBlocks.GEARBOX_CASING.get()))
                .save(recipeOutput.withConditions(new RecipeEnabledCondition("mechanical_gearbox")));

        // Advanced (CVT): its only penalty is this higher cost (precision mechanisms, electron tubes, brass casing).
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, IEBlocks.ADVANCED_GEARBOX_CONTROLLER.get())
                .pattern("PEP")
                .pattern("GBG")
                .pattern("PEP")
                .define('P', AllItems.PRECISION_MECHANISM.get())
                .define('E', AllItems.ELECTRON_TUBE.get())
                .define('G', IEBlocks.GEARBOX_CASING.get())
                .define('B', AllBlocks.BRASS_CASING.get())
                .unlockedBy("has_gearbox_casing", has(IEBlocks.GEARBOX_CASING.get()))
                .save(recipeOutput.withConditions(new RecipeEnabledCondition("advanced_gearbox")));
    }
}
