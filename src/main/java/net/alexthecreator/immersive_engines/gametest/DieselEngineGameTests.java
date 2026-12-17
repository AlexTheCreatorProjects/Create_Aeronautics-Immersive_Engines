package net.alexthecreator.immersive_engines.gametest;

import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.immersive_engines.fluid.IEFluids;
import net.alexthecreator.immersive_engines.multiblock.IEMultiblocks;
import net.alexthecreator.immersive_engines.multiblock.MultiblockFormation;
import net.alexthecreator.immersive_engines.simulation.engine.EngineDefinitions;
import net.alexthecreator.immersive_engines.simulation.engine.EngineNotice;
import net.alexthecreator.immersive_engines.simulation.engine.EngineState;
import net.alexthecreator.immersive_engines.simulation.engine.IEEngineTypes;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static net.alexthecreator.immersive_engines.gametest.EngineGameTests.CONTROLLER;

/** Prerelease11: the diesel I4 and per-engine fuels, in the world (real capabilities, server ticker). */
@GameTestHolder(ImmersiveEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class DieselEngineGameTests {
    private static final String TEMPLATE = "empty_5x5x9";

    private static EngineControllerBlockEntity buildDiesel(GameTestHelper helper, boolean form) {
        EngineGameTests.build(helper, CONTROLLER, IEMultiblocks.SIMPLE_4_STROKE_I4_DIESEL_ENGINE);
        if (form) {
            form(helper);
        }
        return helper.getBlockEntity(CONTROLLER);
    }

    private static void form(GameTestHelper helper) {
        MultiblockFormation.tryForm(helper.getLevel(), helper.absolutePos(CONTROLLER), IEMultiblocks.SIMPLE_4_STROKE_I4_DIESEL_ENGINE);
        helper.assertTrue(MultiblockFormation.isFormed(helper.getBlockState(CONTROLLER)), "diesel engine did not form");
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void dieselEngineFormsAndRunsOnDiesel(GameTestHelper helper) {
        EngineControllerBlockEntity engine = buildDiesel(helper, true);
        helper.assertTrue(engine.engineType() == IEEngineTypes.DIESEL_I4, "engine type " + engine.engineType().id());
        helper.assertTrue(engine.engine().definition() == EngineDefinitions.DIESEL_I4, "wrong definition");
        helper.assertTrue(EngineGameTests.fillFuel(helper, new FluidStack(IEFluids.GASOLINE.get(), 1000)) == 0, "diesel engine took gasoline");
        helper.assertTrue(EngineGameTests.fillFuel(helper, new FluidStack(IEFluids.DIESEL.get(), 1000)) == 1000, "diesel not accepted");
        EngineGameTests.charge(helper, 20_000);
        helper.runAfterDelay(2, () -> helper.assertTrue(engine.start() == EngineNotice.NONE, "start refused: " + engine.engine().notice()));
        helper.runAfterDelay(170, // cold start: up to ≈ 140 ticks of cranking (frost)
                () -> {
            helper.assertTrue(engine.engine().state() == EngineState.RUNNING,
                    "expected RUNNING, got " + engine.engine().state() + " / " + engine.engine().notice());
            helper.assertTrue(engine.engine().rpm() > 600 && engine.engine().rpm() < 800, "idle rpm " + engine.engine().rpm());
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE)
    public static void gasolineEngineRefusesDiesel(GameTestHelper helper) {
        EngineGameTests.buildAndForm(helper);
        helper.assertTrue(EngineGameTests.fillFuel(helper, new FluidStack(IEFluids.DIESEL.get(), 1000)) == 0, "gasoline engine took diesel");
        helper.assertTrue(EngineGameTests.fillFuel(helper, new FluidStack(IEFluids.GASOLINE.get(), 1000)) == 1000, "gasoline not accepted");
        helper.succeed();
    }

    /** A tank filled with gasoline before forming keeps it (nothing is lost); the diesel then reports the wrong fuel. */
    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public static void wrongFuelFromATankIsKeptAndReported(GameTestHelper helper) {
        EngineControllerBlockEntity engine = buildDiesel(helper, false);
        helper.assertTrue(EngineGameTests.fillFuel(helper, new FluidStack(IEFluids.GASOLINE.get(), 1000)) == 1000,
                "an unformed Engine Fuel Tank takes any engine fuel");
        form(helper);
        helper.assertTrue(engine.fuelInputHandler().getFluidInTank(0).getAmount() == 1000, "gasoline lost when forming");
        EngineGameTests.charge(helper, 50_000);
        helper.runAfterDelay(2, () -> helper.assertTrue(engine.start() == EngineNotice.NONE, "start refused: " + engine.engine().notice()));
        helper.runAfterDelay(EngineDefinitions.DIESEL_I4.maxCrankTicks() + 30, () -> {
            helper.assertTrue(engine.engine().state() == EngineState.STALLED, "state " + engine.engine().state());
            helper.assertTrue(engine.engine().notice() == EngineNotice.WRONG_FUEL, "notice " + engine.engine().notice());
            helper.assertTrue(engine.fuelInputHandler().getFluidInTank(0).getAmount() == 1000, "wrong fuel was burnt");
            helper.succeed();
        });
    }

    /** Prerelease11.3: other mods' fuels through the common c: tags (Create: Diesel Generators when installed). */
    @GameTest(template = TEMPLATE)
    public static void otherModsFuelsAreAccepted(GameTestHelper helper) {
        var diesel = net.minecraft.core.registries.BuiltInRegistries.FLUID.get(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("createdieselgenerators", "diesel"));
        if (diesel == net.minecraft.world.level.material.Fluids.EMPTY) {
            helper.succeed(); // Create: Diesel Generators not installed
            return;
        }
        buildDiesel(helper, true);
        helper.assertTrue(EngineGameTests.fillFuel(helper, new FluidStack(diesel, 1000)) == 1000, "Diesel Generators' diesel refused");
        var gasoline = net.minecraft.core.registries.BuiltInRegistries.FLUID.get(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("createdieselgenerators", "gasoline"));
        helper.assertTrue(EngineGameTests.fillFuel(helper, new FluidStack(gasoline, 1000)) == 0, "diesel engine took their gasoline");
        helper.succeed();
    }
}
