package net.alexthecreator.immersive_engines.config;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.Map;

/**
 * Common config ({@code config/immersive_engines-common.toml}). COMMON because recipe conditions are
 * evaluated when data packs load, before any per-world SERVER config exists. Applies to every world of the game
 * instance.
 *
 * <h2>Recipes</h2>
 * Each switch disables one recipe through a NeoForge recipe condition ({@link RecipeEnabledCondition}): a disabled
 * recipe is simply not loaded. Nothing else references these recipes, so no dangling references remain and other data
 * packs are untouched. Takes effect on the next data-pack load ({@code /reload} or world start).
 *
 * <h2>Periodic backstop checks</h2>
 * Event-driven invalidation (block placed/removed/changed, clutch toggles, structure formed/broken, chunk unload) is
 * <b>always</b> active and is what keeps networks and structures correct. The periodic checks only catch changes that
 * bypassed block callbacks (e.g. external world editors). Disabling them never disables the event-driven path, and
 * recovery checks of paused/frozen things keep running (see the option comments). Read live; no restart needed.
 */
public final class IEConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.BooleanValue RECIPE_DRIVETRAIN_ANALYZER;
    public static final ModConfigSpec.BooleanValue RECIPE_MECHANICAL_GEARBOX;
    public static final ModConfigSpec.BooleanValue RECIPE_ADVANCED_GEARBOX;
    public static final ModConfigSpec.BooleanValue RECIPE_ENGINE_OIL;
    public static final ModConfigSpec.BooleanValue RECIPE_ENGINE_REPAIR_KIT;
    public static final ModConfigSpec.BooleanValue RECIPE_INSULATION_UPGRADE;
    public static final ModConfigSpec.BooleanValue RECIPE_AIR_COOLING_UPGRADE;
    public static final ModConfigSpec.BooleanValue RECIPE_TURBOCHARGER_UPGRADE;
    public static final ModConfigSpec.BooleanValue RECIPE_ALTERNATOR_UPGRADE;
    public static final ModConfigSpec.BooleanValue RECIPE_RADIATOR_CONTROLLER;

    public static final ModConfigSpec.BooleanValue PERIODIC_NETWORK_VALIDATION;
    public static final ModConfigSpec.IntValue NETWORK_VALIDATION_INTERVAL_TICKS;
    public static final ModConfigSpec.BooleanValue PERIODIC_STRUCTURE_VALIDATION;
    public static final ModConfigSpec.IntValue STRUCTURE_VALIDATION_INTERVAL_TICKS;

    public static final ModConfigSpec.BooleanValue POWER_GRID_ALLOW_PLAIN_FE;

    /** Recipe condition keys (used in the generated recipe JSON) → switch. */
    private static final Map<String, ModConfigSpec.BooleanValue> RECIPES;

    public static final int DEFAULT_NETWORK_INTERVAL = 100;
    public static final int DEFAULT_STRUCTURE_INTERVAL = 20;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.comment("Recipe switches. false = the recipe is not loaded (applies on /reload or world start).").push("recipes");
        RECIPE_DRIVETRAIN_ANALYZER = b.define("drivetrainAnalyzer", true);
        RECIPE_MECHANICAL_GEARBOX = b.define("mechanicalGearbox", true);
        RECIPE_ADVANCED_GEARBOX = b.define("advancedGearbox", true);
        RECIPE_ENGINE_OIL = b.define("engineOil", true);
        RECIPE_ENGINE_REPAIR_KIT = b.define("engineRepairKit", true);
        RECIPE_INSULATION_UPGRADE = b.define("insulationUpgrade", true);
        RECIPE_AIR_COOLING_UPGRADE = b.define("airCoolingUpgrade", true);
        RECIPE_TURBOCHARGER_UPGRADE = b.define("turbochargerUpgrade", true);
        RECIPE_ALTERNATOR_UPGRADE = b.define("alternatorUpgrade", true);
        RECIPE_RADIATOR_CONTROLLER = b.define("radiatorController", true);
        b.pop();

        b.comment("Periodic backstop checks. Block/connection changes are always handled immediately, whatever is set here.")
                .push("validation");
        PERIODIC_NETWORK_VALIDATION = b.comment(
                        "Rediscover healthy high-speed networks every networkValidationIntervalTicks.",
                        "false: a healthy network is only rebuilt when a connected block changes or its chunk unloads.",
                        "Frozen networks (unloaded part, missing member) are always retried every 20 ticks.")
                .define("periodicNetworkValidation", true);
        NETWORK_VALIDATION_INTERVAL_TICKS = b.defineInRange("networkValidationIntervalTicks", DEFAULT_NETWORK_INTERVAL, 20, 72_000);
        PERIODIC_STRUCTURE_VALIDATION = b.comment(
                        "Re-validate formed multiblocks (engines, gearboxes) every structureValidationIntervalTicks.",
                        "false: a structure is only re-checked when one of its blocks changes, on load, and on start.",
                        "Structures paused by an unloaded part are always re-checked every 20 ticks until available.")
                .define("periodicStructureValidation", true);
        STRUCTURE_VALIDATION_INTERVAL_TICKS = b.defineInRange("structureValidationIntervalTicks", DEFAULT_STRUCTURE_INTERVAL, 20, 72_000);
        b.pop();
        b.comment("Create: Power Grid (optional). Only used while Power Grid is installed.").push("powerGrid");
        POWER_GRID_ALLOW_PLAIN_FE = b.comment(
                        "true: engines also take plain FE (cables, batteries, Power Grid's Device Connector) while Power Grid is",
                        "installed. That charges far faster than the balanced 12 V starter circuit.",
                        "false: engine FE inputs (Engine Port in energy mode, controller) refuse FE; wire the energy port",
                        "directly to the electrical network instead (only the Creative Energy Source still works). Without Power Grid this",
                        "setting does nothing and FE always works. Changes apply to newly connected blocks.")
                .define("allowPlainFe", false);
        b.pop();
        SPEC = b.build();

        RECIPES = Map.of(
                "drivetrain_analyzer", RECIPE_DRIVETRAIN_ANALYZER,
                "mechanical_gearbox", RECIPE_MECHANICAL_GEARBOX,
                "advanced_gearbox", RECIPE_ADVANCED_GEARBOX,
                "engine_oil", RECIPE_ENGINE_OIL,
                "engine_repair_kit", RECIPE_ENGINE_REPAIR_KIT,
                "insulation_upgrade", RECIPE_INSULATION_UPGRADE,
                "air_cooling_upgrade", RECIPE_AIR_COOLING_UPGRADE,
                "turbocharger_upgrade", RECIPE_TURBOCHARGER_UPGRADE,
                "alternator_upgrade", RECIPE_ALTERNATOR_UPGRADE,
                "radiator_controller", RECIPE_RADIATOR_CONTROLLER);
    }

    private IEConfig() {
    }

    /** Whether the recipe switch {@code key} is on. Unknown keys are on (a typo must not silently remove recipes). */
    public static boolean recipeEnabled(String key) {
        ModConfigSpec.BooleanValue value = RECIPES.get(key);
        return value == null || get(value, true);
    }

    public static boolean isKnownRecipeKey(String key) {
        return RECIPES.containsKey(key);
    }

    /** 0 = disabled. */
    public static int networkValidationInterval() {
        return get(PERIODIC_NETWORK_VALIDATION, true) ? get(NETWORK_VALIDATION_INTERVAL_TICKS, DEFAULT_NETWORK_INTERVAL) : 0;
    }

    /** 0 = disabled. */
    public static int structureValidationInterval() {
        return get(PERIODIC_STRUCTURE_VALIDATION, true) ? get(STRUCTURE_VALIDATION_INTERVAL_TICKS, DEFAULT_STRUCTURE_INTERVAL) : 0;
    }

    /** Whether plain FE may feed engines while Power Grid is installed (see compat/powergrid). */
    public static boolean powerGridAllowsPlainFe() {
        return get(POWER_GRID_ALLOW_PLAIN_FE, false);
    }

    /** Defaults before the config file is loaded (and in unit tests). */
    private static <T> T get(ModConfigSpec.ConfigValue<T> value, T fallback) {
        return SPEC.isLoaded() ? value.get() : fallback;
    }
}
