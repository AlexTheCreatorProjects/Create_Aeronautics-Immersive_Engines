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
import net.neoforged.neoforge.common.conditions.IConditionBuilder;

import java.util.concurrent.CompletableFuture;

/**
 * Recipes. FIRST-PASS balance, uses Create ingredients (Create is a required dependency). Every recipe is
 * wrapped in a {@link RecipeEnabledCondition} so it can be switched off in the common config.
 * Every block and item has a recipe here, except the Alternator (Power Grid only, hand-written
 * {@code data/immersive_engines/recipe/alternator.json}) and Coolant (Create mixing, {@code recipe/mixing/coolant.json}).
 */
public class IERecipeProvider extends RecipeProvider implements IConditionBuilder {
    public IERecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(RecipeOutput recipeOutput) {
        // Radiator Controller (TEMPORARY): Engine Casing core, copper sheets (heat exchanger), iron bars (grille).
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, IEBlocks.RADIATOR_CONTROLLER.get())
                .pattern("SBS")
                .pattern("BCB")
                .pattern("SBS")
                .define('S', AllItems.COPPER_SHEET.get())
                .define('B', Items.IRON_BARS)
                .define('C', IEBlocks.ENGINE_CASING.get())
                .unlockedBy("has_engine_casing", has(IEBlocks.ENGINE_CASING.get()))
                .save(recipeOutput.withConditions(new RecipeEnabledCondition("radiator_controller")));

        // Engine upgrades. TEMPORARY balance: user may retune.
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

        // More Recipes
        // ---- engine parts. Engine Casing comes in fours: the Gigantic Marine Diesel alone needs over 200.
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, IEBlocks.ENGINE_CASING.get(), 4)
                .pattern("SAS")
                .pattern("A A")
                .pattern("SAS")
                .define('S', AllItems.IRON_SHEET.get())
                .define('A', AllItems.ANDESITE_ALLOY.get())
                .unlockedBy("has_iron_sheet", has(AllItems.IRON_SHEET.get()))
                .save(enabled(recipeOutput, "engine_casing"));
        // Engine Port: a casing with a shaft, a pipe and a redstone contact (all of its modes in one block).
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, IEBlocks.ENGINE_PORT.get())
                .requires(IEBlocks.ENGINE_CASING.get())
                .requires(AllBlocks.SHAFT.get())
                .requires(AllBlocks.FLUID_PIPE.get())
                .requires(Items.REDSTONE)
                .unlockedBy("has_engine_casing", has(IEBlocks.ENGINE_CASING.get()))
                .save(enabled(recipeOutput, "engine_port"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, IEBlocks.ENGINE_CYLINDER.get(), 2)
                .pattern("S S")
                .pattern("SIS")
                .pattern("S S")
                .define('S', AllItems.IRON_SHEET.get())
                .define('I', Items.IRON_INGOT)
                .unlockedBy("has_engine_casing", has(IEBlocks.ENGINE_CASING.get()))
                .save(enabled(recipeOutput, "engine_cylinder"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, IEBlocks.ENGINE_CYLINDER_HEAD.get(), 2)
                .pattern("SSS")
                .pattern("NCN")
                .define('S', AllItems.IRON_SHEET.get())
                .define('N', Items.IRON_NUGGET)
                .define('C', Items.COPPER_INGOT)
                .unlockedBy("has_engine_casing", has(IEBlocks.ENGINE_CASING.get()))
                .save(enabled(recipeOutput, "engine_cylinder_head"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, IEBlocks.ENGINE_MAINTENANCE_HATCH.get())
                .requires(IEBlocks.ENGINE_CASING.get())
                .requires(Items.IRON_TRAPDOOR)
                .unlockedBy("has_engine_casing", has(IEBlocks.ENGINE_CASING.get()))
                .save(enabled(recipeOutput, "engine_maintenance_hatch"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, IEBlocks.ENGINE_FUEL_TANK.get())
                .requires(IEBlocks.ENGINE_CASING.get())
                .requires(AllBlocks.FLUID_TANK.get())
                .unlockedBy("has_engine_casing", has(IEBlocks.ENGINE_CASING.get()))
                .save(enabled(recipeOutput, "engine_fuel_tank"));

        // ---- engine controllers: a casing, precision mechanism and electron tube (the engine's "brain"), plus what
        // makes the engine type: a spark (gasoline), an injection pump (diesel), coils (electric), a fan (turbofan).
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, IEBlocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE_CONTROLLER.get())
                .pattern("SMS")
                .pattern("ECE")
                .pattern("SFS")
                .define('S', AllItems.IRON_SHEET.get())
                .define('M', AllItems.PRECISION_MECHANISM.get())
                .define('E', AllItems.ELECTRON_TUBE.get())
                .define('C', IEBlocks.ENGINE_CASING.get())
                .define('F', Items.FLINT_AND_STEEL)
                .unlockedBy("has_engine_casing", has(IEBlocks.ENGINE_CASING.get()))
                .save(enabled(recipeOutput, "simple_4_stroke_i4_gasoline_engine_controller"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, IEBlocks.SIMPLE_4_STROKE_I4_DIESEL_ENGINE_CONTROLLER.get())
                .pattern("SMS")
                .pattern("ECE")
                .pattern("SPS")
                .define('S', AllItems.IRON_SHEET.get())
                .define('M', AllItems.PRECISION_MECHANISM.get())
                .define('E', AllItems.ELECTRON_TUBE.get())
                .define('C', IEBlocks.ENGINE_CASING.get())
                .define('P', AllBlocks.MECHANICAL_PUMP.get())
                .unlockedBy("has_engine_casing", has(IEBlocks.ENGINE_CASING.get()))
                .save(enabled(recipeOutput, "simple_4_stroke_i4_diesel_engine_controller"));
        // Gigantic Marine Diesel: built around a diesel I4 controller.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, IEBlocks.GIGANTIC_MARINE_DIESEL_CONTROLLER.get())
                .pattern("BMB")
                .pattern("IDI")
                .pattern("BPB")
                .define('B', AllBlocks.BRASS_CASING.get())
                .define('M', AllItems.PRECISION_MECHANISM.get())
                .define('I', AllBlocks.INDUSTRIAL_IRON_BLOCK.get())
                .define('D', IEBlocks.SIMPLE_4_STROKE_I4_DIESEL_ENGINE_CONTROLLER.get())
                .define('P', AllBlocks.MECHANICAL_PUMP.get())
                .unlockedBy("has_diesel_controller", has(IEBlocks.SIMPLE_4_STROKE_I4_DIESEL_ENGINE_CONTROLLER.get()))
                .save(enabled(recipeOutput, "gigantic_marine_diesel_controller"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, IEBlocks.ELECTRIC_ENGINE_CONTROLLER.get())
                .pattern("KEK")
                .pattern("RCR")
                .pattern("KMK")
                .define('K', AllItems.COPPER_SHEET.get())
                .define('E', AllItems.ELECTRON_TUBE.get())
                .define('R', Items.REDSTONE_BLOCK)
                .define('C', IEBlocks.ENGINE_CASING.get())
                .define('M', AllItems.PRECISION_MECHANISM.get())
                .unlockedBy("has_engine_casing", has(IEBlocks.ENGINE_CASING.get()))
                .save(enabled(recipeOutput, "electric_engine_controller"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, IEBlocks.TURBOFAN_CONTROLLER.get())
                .pattern("BFB")
                .pattern("MCM")
                .pattern("BPB")
                .define('B', AllItems.BRASS_SHEET.get())
                .define('F', AllBlocks.ENCASED_FAN.get())
                .define('M', AllItems.PRECISION_MECHANISM.get())
                .define('C', IEBlocks.ENGINE_CASING.get())
                .define('P', AllItems.PROPELLER.get())
                .unlockedBy("has_engine_casing", has(IEBlocks.ENGINE_CASING.get()))
                .save(enabled(recipeOutput, "turbofan_controller"));

        // ---- high-speed drivetrain
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, IEBlocks.HIGH_SPEED_SHAFT.get(), 4)
                .pattern("S")
                .pattern("H")
                .pattern("S")
                .define('S', AllItems.IRON_SHEET.get())
                .define('H', AllBlocks.SHAFT.get())
                .unlockedBy("has_shaft", has(AllBlocks.SHAFT.get()))
                .save(enabled(recipeOutput, "high_speed_shaft"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, IEBlocks.HIGH_SPEED_GEARBOX.get())
                .pattern(" H ")
                .pattern("HGH")
                .pattern(" H ")
                .define('H', IEBlocks.HIGH_SPEED_SHAFT.get())
                .define('G', AllBlocks.GEARBOX.get())
                .unlockedBy("has_high_speed_shaft", has(IEBlocks.HIGH_SPEED_SHAFT.get()))
                .save(enabled(recipeOutput, "high_speed_gearbox"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, IEBlocks.HIGH_SPEED_CLUTCH.get())
                .requires(IEBlocks.HIGH_SPEED_SHAFT.get())
                .requires(AllBlocks.CLUTCH.get())
                .requires(AllItems.IRON_SHEET.get())
                .unlockedBy("has_high_speed_shaft", has(IEBlocks.HIGH_SPEED_SHAFT.get()))
                .save(enabled(recipeOutput, "high_speed_clutch"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, IEBlocks.HIGH_SPEED_AUTOMATIC_CLUTCH.get())
                .requires(IEBlocks.HIGH_SPEED_CLUTCH.get())
                .requires(AllItems.ELECTRON_TUBE.get())
                .requires(Items.COMPARATOR)
                .unlockedBy("has_high_speed_clutch", has(IEBlocks.HIGH_SPEED_CLUTCH.get()))
                .save(enabled(recipeOutput, "high_speed_automatic_clutch"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, IEBlocks.HIGH_SPEED_CONVERTER.get())
                .pattern("ISI")
                .pattern("LCL")
                .pattern("IHI")
                .define('I', AllItems.IRON_SHEET.get())
                .define('S', AllBlocks.SHAFT.get())
                .define('L', AllBlocks.LARGE_COGWHEEL.get())
                .define('C', AllBlocks.ANDESITE_CASING.get())
                .define('H', IEBlocks.HIGH_SPEED_SHAFT.get())
                .unlockedBy("has_high_speed_shaft", has(IEBlocks.HIGH_SPEED_SHAFT.get()))
                .save(enabled(recipeOutput, "high_speed_converter"));

        // ---- propellers
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, IEBlocks.HIGH_SPEED_LARGE_PROPELLER.get())
                .pattern("WSW")
                .pattern("SMS")
                .pattern("WSW")
                .define('W', ItemTags.LOGS)
                .define('S', AllItems.IRON_SHEET.get())
                .define('M', IEBlocks.LARGE_PROPELLER_MOUNT.get())
                .unlockedBy("has_high_speed_shaft", has(IEBlocks.HIGH_SPEED_SHAFT.get()))
                .save(enabled(recipeOutput, "high_speed_large_propeller"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, IEBlocks.LARGE_PROPELLER_MOUNT.get())
                .pattern(" S ")
                .pattern("SHS")
                .pattern(" S ")
                .define('S', AllItems.IRON_SHEET.get())
                .define('H', IEBlocks.HIGH_SPEED_SHAFT.get())
                .unlockedBy("has_high_speed_shaft", has(IEBlocks.HIGH_SPEED_SHAFT.get()))
                .save(enabled(recipeOutput, "large_propeller_mount"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, IEBlocks.GIGANTIC_PROPELLER_CASING.get(), 4)
                .pattern("BIB")
                .pattern("I I")
                .pattern("BIB")
                .define('B', AllItems.BRASS_SHEET.get())
                .define('I', AllBlocks.INDUSTRIAL_IRON_BLOCK.get())
                .unlockedBy("has_brass_sheet", has(AllItems.BRASS_SHEET.get()))
                .save(enabled(recipeOutput, "gigantic_propeller_casing"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, IEBlocks.GIGANTIC_PROPELLER_CONTROLLER.get())
                .pattern("BMB")
                .pattern("HCH")
                .pattern("BEB")
                .define('B', AllBlocks.BRASS_CASING.get())
                .define('M', AllItems.PRECISION_MECHANISM.get())
                .define('H', IEBlocks.HIGH_SPEED_SHAFT.get())
                .define('C', IEBlocks.GIGANTIC_PROPELLER_CASING.get())
                .define('E', AllItems.ELECTRON_TUBE.get())
                .unlockedBy("has_gigantic_propeller_casing", has(IEBlocks.GIGANTIC_PROPELLER_CASING.get()))
                .save(enabled(recipeOutput, "gigantic_propeller_controller"));
        // Rotors: four large propellers on a brass hub; the 16-block rotor from two 8-block rotors.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, IEItems.GIGANTIC_ROTOR_8.get())
                .pattern(" P ")
                .pattern("PBP")
                .pattern(" P ")
                .define('P', IEBlocks.HIGH_SPEED_LARGE_PROPELLER.get())
                .define('B', AllBlocks.BRASS_CASING.get())
                .unlockedBy("has_large_propeller", has(IEBlocks.HIGH_SPEED_LARGE_PROPELLER.get()))
                .save(enabled(recipeOutput, "gigantic_rotor_8"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, IEItems.GIGANTIC_ROTOR_16.get())
                .pattern(" R ")
                .pattern("MIM")
                .pattern(" R ")
                .define('R', IEItems.GIGANTIC_ROTOR_8.get())
                .define('M', AllItems.PRECISION_MECHANISM.get())
                .define('I', AllBlocks.INDUSTRIAL_IRON_BLOCK.get())
                .unlockedBy("has_gigantic_rotor_8", has(IEItems.GIGANTIC_ROTOR_8.get()))
                .save(enabled(recipeOutput, "gigantic_rotor_16"));
    }

    /** The output with the recipe's config switch ({@code key} must be listed in {@code IEConfig.RECIPE_KEYS}). */
    private RecipeOutput enabled(RecipeOutput output, String key) {
        return output.withConditions(new RecipeEnabledCondition(key));
    }
}
