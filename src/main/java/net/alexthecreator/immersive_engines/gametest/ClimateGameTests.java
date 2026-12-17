package net.alexthecreator.immersive_engines.gametest;

import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.immersive_engines.compat.climate.AmbientTemperature;
import net.alexthecreator.immersive_engines.compat.powergrid.PowerGridCompat;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Prerelease11.2: the engine's ambient temperature comes from the optional climate mods, else 15 °C. */
@GameTestHolder(ImmersiveEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class ClimateGameTests {
    @GameTest(template = "empty_5x5x9")
    public static void engineUsesTheClimateModsTemperature(GameTestHelper helper) {
        EngineControllerBlockEntity engine = EngineGameTests.buildAndForm(helper);
        double ambient = engine.ambientC();
        if (PowerGridCompat.isLoaded()) {
            // Power Grid 0.6.2: 13.65 × biome base temperature + 7.1 °C
            float base = helper.getLevel().getBiome(helper.absolutePos(EngineGameTests.CONTROLLER)).value().getBaseTemperature();
            double expected = 13.65f * base + 7.1f;
            helper.assertTrue(Math.abs(ambient - expected) < 0.01, "ambient " + ambient + " °C, Power Grid says " + expected);
        } else {
            helper.assertTrue(ambient == AmbientTemperature.DEFAULT_C, "ambient " + ambient + " °C without climate mods");
        }
        helper.succeed();
    }
}
