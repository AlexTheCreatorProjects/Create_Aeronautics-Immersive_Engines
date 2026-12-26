package net.alexthecreator.immersive_engines.config;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.LinkedHashMap;
import java.util.List;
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

    /**
     * Recipe condition keys (used in the generated recipe JSON, see IERecipeProvider), one switch each. The config name
     * is the key in camelCase (e.g. {@code engine_casing} → {@code engineCasing}). Add new recipes here.
     */
    public static final List<String> RECIPE_KEYS = List.of(
            "drivetrain_analyzer", "mechanical_gearbox", "advanced_gearbox", "engine_oil", "engine_repair_kit",
            "insulation_upgrade", "air_cooling_upgrade", "turbocharger_upgrade", "alternator_upgrade", "radiator_controller",
            "simple_4_stroke_i4_gasoline_engine_controller", "simple_4_stroke_i4_diesel_engine_controller",
            "gigantic_marine_diesel_controller", "electric_engine_controller", "turbofan_controller",
            "engine_casing", "engine_port", "engine_cylinder", "engine_cylinder_head", "engine_maintenance_hatch",
            "engine_fuel_tank", "high_speed_shaft", "high_speed_gearbox", "high_speed_clutch", "high_speed_automatic_clutch",
            "high_speed_converter", "high_speed_large_propeller", "large_propeller_mount", "gigantic_propeller_controller",
            "gigantic_propeller_casing", "gigantic_rotor_8", "gigantic_rotor_16");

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
        Map<String, ModConfigSpec.BooleanValue> recipes = new LinkedHashMap<>();
        for (String key : RECIPE_KEYS) {
            recipes.put(key, b.define(camelCase(key), true));
        }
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
                        "directly to the electrical network instead. Without Power Grid this",
                        "setting does nothing and FE always works. Changes apply to newly connected blocks.")
                .define("allowPlainFe", false);
        b.pop();
        SPEC = b.build();

        RECIPES = Map.copyOf(recipes);
    }

    private IEConfig() {
    }

    private static String camelCase(String key) {
        StringBuilder sb = new StringBuilder();
        boolean upper = false;
        for (char c : key.toCharArray()) {
            if (c == '_') {
                upper = true;
            } else {
                sb.append(upper ? Character.toUpperCase(c) : c);
                upper = false;
            }
        }
        return sb.toString();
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
