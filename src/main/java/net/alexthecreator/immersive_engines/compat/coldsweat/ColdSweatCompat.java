package net.alexthecreator.immersive_engines.compat.coldsweat;

import net.neoforged.fml.ModList;

/**
 * Optional Cold Sweat integration (Prerelease11.2, verified against Cold Sweat 2.4.5 for NeoForge 1.21.1, Modrinth
 * version {@code LTu4f6QB}). <b>This class references no Cold Sweat class</b>; {@link ColdSweatHooks} does and is only
 * loaded when Cold Sweat is installed:
 * <ul>
 *   <li>the world temperature for engines and radiators ({@code compat/climate/AmbientTemperature});</li>
 *   <li>running engines and working radiators warm nearby players ({@link MultiblockHeatBlockTemp}, a Cold Sweat {@code BlockTemp}).</li>
 * </ul>
 */
public final class ColdSweatCompat {
    public static final String MOD_ID = "cold_sweat";

    private static Boolean loaded;

    private ColdSweatCompat() {
    }

    public static boolean isLoaded() {
        if (loaded == null) {
            loaded = ModList.get() != null && ModList.get().isLoaded(MOD_ID);
        }
        return loaded;
    }

    /** From the mod constructor: registers the engine heat source if Cold Sweat is installed. */
    public static void init() {
        if (isLoaded()) {
            ColdSweatHooks.register();
        }
    }
}
