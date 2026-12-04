package net.alexthecreator.create_aeronautics_immersive_engines.gametest;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.block.IEBlocks;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.engine.EngineMaintenance;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.engine.EngineNotice;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.engine.EngineState;
import net.alexthecreator.create_aeronautics_immersive_engines.item.IEItems;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.IEMultiblocks;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.MultiblockMember;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.StructureOrientation;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.alexthecreator.create_aeronautics_immersive_engines.fluid.IEFluids;

/** Stage 8 in-world tests: servicing through the Maintenance Hatch, its rules, and persistence of condition/oil. */
@GameTestHolder(CreateAeronauticsImmersiveEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class MaintenanceGameTests {
    private static final String TEMPLATE = "empty_5x5x9";

    private static BlockPos hatch() {
        for (MultiblockMember member : IEMultiblocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE.members()) {
            if (member.block().get() == IEBlocks.ENGINE_MAINTENANCE_HATCH.get()) {
                return StructureOrientation.toWorld(EngineGameTests.CONTROLLER, EngineGameTests.FACING, member.offset());
            }
        }
        throw new IllegalStateException("no maintenance hatch in layout");
    }

    private static Player holding(GameTestHelper helper, ItemStack stack) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return player;
    }

    @GameTest(template = TEMPLATE)
    public static void repairKitAndOilServiceTheEngineThroughTheHatch(GameTestHelper helper) {
        EngineControllerBlockEntity engine = EngineGameTests.buildAndForm(helper);
        engine.engine().maintenance().restore(0.4, 0.1);

        Player mechanic = holding(helper, new ItemStack(IEItems.ENGINE_REPAIR_KIT.get(), 2));
        helper.useBlock(hatch(), mechanic);
        helper.assertTrue(Math.abs(engine.engine().maintenance().condition() - 0.65) < 1e-9,
                "condition " + engine.engine().maintenance().condition());
        helper.assertTrue(mechanic.getMainHandItem().getCount() == 1, "repair kit not consumed");

        Player oiler = holding(helper, new ItemStack(IEItems.ENGINE_OIL.get()));
        helper.useBlock(hatch(), oiler);
        helper.assertTrue(engine.engine().maintenance().oilLife() == 1.0, "oil " + engine.engine().maintenance().oilLife());
        helper.assertTrue(oiler.getMainHandItem().is(Items.GLASS_BOTTLE), "bottle not returned: " + oiler.getMainHandItem());
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 300)
    public static void noServiceWhileTheEngineRuns(GameTestHelper helper) {
        EngineControllerBlockEntity engine = EngineGameTests.buildAndForm(helper);
        EngineGameTests.fillFuel(helper, new FluidStack(IEFluids.GASOLINE.get(), 4000));
        EngineGameTests.charge(helper, 20_000);
        engine.engine().maintenance().restore(0.5, 0.5);
        helper.assertTrue(engine.start() == EngineNotice.NONE, "start refused");
        helper.runAfterDelay(150, () -> {
            helper.assertTrue(engine.engine().state() == EngineState.RUNNING, "not running");
            Player oiler = holding(helper, new ItemStack(IEItems.ENGINE_OIL.get()));
            helper.useBlock(hatch(), oiler);
            helper.assertTrue(engine.engine().maintenance().oilLife() < 0.6, "oil changed while running");
            helper.assertTrue(oiler.getMainHandItem().is(IEItems.ENGINE_OIL.get()), "oil consumed although refused");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE)
    public static void hatchOfAnUnformedEngineDoesNothing(GameTestHelper helper) {
        helper.setBlock(new BlockPos(2, 1, 4), IEBlocks.ENGINE_MAINTENANCE_HATCH.get());
        Player mechanic = holding(helper, new ItemStack(IEItems.ENGINE_REPAIR_KIT.get()));
        helper.useBlock(new BlockPos(2, 1, 4), mechanic);
        helper.assertTrue(mechanic.getMainHandItem().getCount() == 1, "kit consumed on a loose hatch");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void conditionAndOilSurviveSaveAndLoad(GameTestHelper helper) {
        EngineControllerBlockEntity engine = EngineGameTests.buildAndForm(helper);
        engine.engine().maintenance().restore(0.37, 0.58);
        var registries = helper.getLevel().registryAccess();
        CompoundTag saved = engine.saveWithoutMetadata(registries);
        engine.engine().maintenance().restore(1, 1);
        engine.loadWithComponents(saved, registries);
        helper.assertTrue(Math.abs(engine.engine().maintenance().condition() - 0.37) < 1e-9, "condition " + engine.engine().maintenance().condition());
        helper.assertTrue(Math.abs(engine.engine().maintenance().oilLife() - 0.58) < 1e-9, "oil " + engine.engine().maintenance().oilLife());
        helper.succeed();
    }
}
