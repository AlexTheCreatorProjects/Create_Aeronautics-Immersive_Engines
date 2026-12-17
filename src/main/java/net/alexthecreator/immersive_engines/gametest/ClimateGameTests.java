package net.alexthecreator.immersive_engines.gametest;

import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.immersive_engines.compat.climate.AmbientTemperature;
import net.alexthecreator.immersive_engines.compat.coldsweat.ColdSweatCompat;
import net.alexthecreator.immersive_engines.compat.coldsweat.ColdSweatTestSupport;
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
        if (ColdSweatCompat.isLoaded()) {
            double expected = ColdSweatTestSupport.ambientC(engine);
            helper.assertTrue(Math.abs(ambient - expected) < 0.01, "ambient " + ambient + " °C, Cold Sweat says " + expected);
        } else if (PowerGridCompat.isLoaded()) {
            // Power Grid 0.6.2: 13.65 × biome base temperature + 7.1 °C
            float base = helper.getLevel().getBiome(helper.absolutePos(EngineGameTests.CONTROLLER)).value().getBaseTemperature();
            double expected = 13.65f * base + 7.1f;
            helper.assertTrue(Math.abs(ambient - expected) < 0.01, "ambient " + ambient + " °C, Power Grid says " + expected);
        } else {
            helper.assertTrue(ambient == AmbientTemperature.DEFAULT_C, "ambient " + ambient + " °C without climate mods");
        }
        helper.succeed();
    }

    /** With Cold Sweat: a cold engine gives no heat, a hot one warms a nearby mob, less further away. */
    @GameTest(template = "empty_5x5x9")
    public static void hotEngineWarmsNearbyEntities(GameTestHelper helper) {
        if (!ColdSweatCompat.isLoaded()) {
            helper.succeed();
            return;
        }
        EngineControllerBlockEntity engine = EngineGameTests.buildAndForm(helper);
        var mob = helper.spawn(net.minecraft.world.entity.EntityType.PIG, 2, 2, 4);
        double cold = ColdSweatTestSupport.heat(engine, mob, 1);
        helper.assertTrue(cold == 0, "cold engine heats: " + cold);
        engine.engine().restore(new net.alexthecreator.immersive_engines.simulation.engine.EngineController.Snapshot(
                net.alexthecreator.immersive_engines.simulation.engine.EngineState.STOPPED,
                net.alexthecreator.immersive_engines.simulation.engine.EngineNotice.NONE, 0, 95, 0, 0, 0, false));
        double near = ColdSweatTestSupport.heat(engine, mob, 1), far = ColdSweatTestSupport.heat(engine, mob, 5);
        helper.assertTrue(near > 0.5 && near <= 1.0, "hot engine near " + near);
        helper.assertTrue(far < near, "far " + far + " near " + near);
        helper.assertTrue(ColdSweatTestSupport.heat(engine, mob, 20) == 0, "reaches 20 blocks");
        helper.succeed();
    }
}
