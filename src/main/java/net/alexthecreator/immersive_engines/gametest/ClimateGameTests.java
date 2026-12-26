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
import net.alexthecreator.immersive_engines.simulation.engine.EngineController;
import net.alexthecreator.immersive_engines.simulation.engine.EngineNotice;
import net.alexthecreator.immersive_engines.simulation.engine.EngineState;
import net.minecraft.world.entity.EntityType;

/** The engine's ambient temperature comes from the optional climate mods, else 15 °C. */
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

    /**
     * With Cold Sweat: a cold engine gives no heat; a hot one warms a nearby mob through exactly one engine block (the
     * nearest, so the whole engine radiates without counting many times), and not from far away.
     */
    @GameTest(template = "empty_5x5x9")
    public static void hotEngineWarmsNearbyEntities(GameTestHelper helper) {
        if (!ColdSweatCompat.isLoaded()) {
            helper.succeed();
            return;
        }
        EngineControllerBlockEntity engine = EngineGameTests.buildAndForm(helper);
        var mob = helper.spawnWithNoFreeWill(EntityType.PIG, 2, 1, 7); // must not wander out of range
        double cold = ColdSweatTestSupport.heatPerBlock(engine, mob).stream().mapToDouble(Double::doubleValue).sum();
        helper.assertTrue(cold == 0, "cold engine heats: " + cold);
        engine.engine().restore(new EngineController.Snapshot(
                EngineState.STOPPED,
                EngineNotice.NONE, 0, 95, 0, 0, 0, false));
        var heat = ColdSweatTestSupport.heatPerBlock(engine, mob);
        long sources = heat.stream().filter(h -> h > 0).count();
        double total = heat.stream().mapToDouble(Double::doubleValue).sum();
        helper.assertTrue(sources == 1, "heating blocks: " + sources + " " + heat);
        helper.assertTrue(heat.get(0) == 0, "the controller is not the nearest block here but heats");
        helper.assertTrue(total > 0.5 && total <= 1.0, "hot engine heat " + total);
        mob.teleportTo(mob.getX(), mob.getY(), mob.getZ() + 30);
        double far = ColdSweatTestSupport.heatPerBlock(engine, mob).stream().mapToDouble(Double::doubleValue).sum();
        helper.assertTrue(far == 0, "reaches 30 blocks: " + far);
        helper.succeed();
    }
}
