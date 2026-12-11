package net.alexthecreator.immersive_engines.datagen;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import net.alexthecreator.immersive_engines.block.IEBlocks;
import net.alexthecreator.immersive_engines.config.RecipeEnabledCondition;
import net.alexthecreator.immersive_engines.item.IEItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.conditions.IConditionBuilder;

import java.util.concurrent.CompletableFuture;

/**
 * Recipes. FIRST-PASS balance (Stage 7), uses Create ingredients (Create is a required dependency). Every recipe is
 * wrapped in a {@link RecipeEnabledCondition} so it can be switched off in the common config.
 * Other blocks still have no recipe (pending design decision).
 */
public class IERecipeProvider extends RecipeProvider implements IConditionBuilder {
    public IERecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(RecipeOutput recipeOutput) {
        // Radiator Controller (Prerelease6, TEMPORARY): Engine Casing core, copper sheets (heat exchanger), iron bars (grille).
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, IEBlocks.RADIATOR_CONTROLLER.get())
                .pattern("SBS")
                .pattern("BCB")
                .pattern("SBS")
                .define('S', AllItems.COPPER_SHEET.get())
                .define('B', Items.IRON_BARS)
                .define('C', IEBlocks.ENGINE_CASING.get())
                .unlockedBy("has_engine_casing", has(IEBlocks.ENGINE_CASING.get()))
                .save(recipeOutput.withConditions(new RecipeEnabledCondition("radiator_controller")));

        // Engine upgrades (Prerelease5). TEMPORARY balance: user may retune.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, IEItems.INSULATION_UPGRADE.get())
                .pattern(" W ")
                .pattern("WSW")
                .pattern(" W ")
                .define('W', ItemTags.WOOL)
                .define('S', AllItems.IRON_SHEET.get())
                .unlockedBy("has_iron_sheet", has(AllItems.IRON_SHEET.get()))
                .save(recipeOutput.withConditions(new RecipeEnabledCondition("insulation_upgrade")));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, IEItems.AIR_COOLING_UPGRADE.get())
                .pattern("SPS")
                .pattern("SAS")
                .pattern("SSS")
                .define('S', AllItems.COPPER_SHEET.get())
                .define('P', AllItems.PROPELLER.get())
                .define('A', AllItems.ANDESITE_ALLOY.get())
                .unlockedBy("has_propeller", has(AllItems.PROPELLER.get()))
                .save(recipeOutput.withConditions(new RecipeEnabledCondition("air_cooling_upgrade")));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, IEItems.TURBOCHARGER_UPGRADE.get())
                .pattern(" M ")
                .pattern("SPS")
                .pattern(" S ")
                .define('M', AllItems.PRECISION_MECHANISM.get())
                .define('P', AllItems.PROPELLER.get())
                .define('S', AllItems.IRON_SHEET.get())
                .unlockedBy("has_precision_mechanism", has(AllItems.PRECISION_MECHANISM.get()))
                .save(recipeOutput.withConditions(new RecipeEnabledCondition("turbocharger_upgrade")));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, IEItems.ALTERNATOR_UPGRADE.get())
                .pattern(" E ")
                .pattern("CAC")
                .pattern(" R ")
                .define('E', AllItems.ELECTRON_TUBE.get())
                .define('C', Items.COPPER_INGOT)
                .define('A', AllItems.ANDESITE_ALLOY.get())
                .define('R', Items.REDSTONE)
                .unlockedBy("has_electron_tube", has(AllItems.ELECTRON_TUBE.get()))
                .save(recipeOutput.withConditions(new RecipeEnabledCondition("alternator_upgrade")));

        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, IEItems.DRIVETRAIN_ANALYZER.get())
                .pattern(" T ")
                .pattern("SRS")
                .pattern(" S ")
                .define('T', AllItems.ELECTRON_TUBE.get())
                .define('S', AllItems.IRON_SHEET.get())
                .define('R', Items.REDSTONE)
                .unlockedBy("has_electron_tube", has(AllItems.ELECTRON_TUBE.get()))
                .save(recipeOutput.withConditions(new RecipeEnabledCondition("drivetrain_analyzer")));

        // Mechanical: cogwheels and a Create gearbox.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, IEBlocks.MECHANICAL_GEARBOX_CONTROLLER.get())
                .pattern("LCL")
                .pattern("GBG")
                .pattern("LCL")
                .define('L', AllBlocks.LARGE_COGWHEEL.get())
                .define('C', AllBlocks.COGWHEEL.get())
                .define('G', AllBlocks.ANDESITE_CASING.get())
                .define('B', AllBlocks.GEARBOX.get())
                .unlockedBy("has_andesite_casing", has(AllBlocks.ANDESITE_CASING.get()))
                .save(recipeOutput.withConditions(new RecipeEnabledCondition("mechanical_gearbox")));

        // Advanced (CVT): its only penalty is this higher cost (precision mechanisms, electron tubes, brass casing).
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, IEBlocks.ADVANCED_GEARBOX_CONTROLLER.get())
                .pattern("PEP")
                .pattern("GBG")
                .pattern("PEP")
                .define('P', AllItems.PRECISION_MECHANISM.get())
                .define('E', AllItems.ELECTRON_TUBE.get())
                .define('G', AllBlocks.ANDESITE_CASING.get())
                .define('B', AllBlocks.BRASS_CASING.get())
                .unlockedBy("has_andesite_casing", has(AllBlocks.ANDESITE_CASING.get()))
                .save(recipeOutput.withConditions(new RecipeEnabledCondition("advanced_gearbox")));

        // Engine Oil: a bottle of oil pressed from dried kelp, thickened with coal. Used at the Maintenance Hatch.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, IEItems.ENGINE_OIL.get())
                .requires(Items.GLASS_BOTTLE)
                .requires(Items.DRIED_KELP, 2)
                .requires(ItemTags.COALS)
                .unlockedBy("has_engine_controller", has(IEBlocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE_CONTROLLER.get()))
                .save(recipeOutput.withConditions(new RecipeEnabledCondition("engine_oil")));

        // Engine Repair Kit: replacement parts (sheets, alloy, a cogwheel); restores 25 % condition.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, IEItems.ENGINE_REPAIR_KIT.get())
                .pattern("SNS")
                .pattern("ACA")
                .define('S', AllItems.IRON_SHEET.get())
                .define('N', Items.IRON_NUGGET)
                .define('A', AllItems.ANDESITE_ALLOY.get())
                .define('C', AllBlocks.COGWHEEL.get())
                .unlockedBy("has_engine_controller", has(IEBlocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE_CONTROLLER.get()))
                .save(recipeOutput.withConditions(new RecipeEnabledCondition("engine_repair_kit")));
    }
}
