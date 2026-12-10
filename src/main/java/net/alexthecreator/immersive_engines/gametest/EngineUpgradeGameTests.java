package net.alexthecreator.immersive_engines.gametest;

import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.immersive_engines.block.entity.EngineUpgradeInventory;
import net.alexthecreator.immersive_engines.fluid.IEFluids;
import net.alexthecreator.immersive_engines.item.IEItems;
import net.alexthecreator.immersive_engines.simulation.engine.EngineNotice;
import net.alexthecreator.immersive_engines.simulation.engine.EngineState;
import net.alexthecreator.immersive_engines.simulation.engine.EngineUpgrades;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Prerelease5: engine upgrade slots, persistence and the built-in alternator in a real world. */
@GameTestHolder(ImmersiveEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class EngineUpgradeGameTests {
    private static final String TEMPLATE = "empty_5x5x9";

    @GameTest(template = TEMPLATE)
    public static void upgradeSlotsAllowThreeTypesAndPerTypeLimits(GameTestHelper helper) {
        EngineControllerBlockEntity controller = EngineGameTests.buildAndForm(helper);
        EngineUpgradeInventory slots = controller.upgradeInventory();
        ItemStack left = slots.insertItem(0, new ItemStack(IEItems.INSULATION_UPGRADE.get(), 5), false);
        helper.assertTrue(left.getCount() == 1 && slots.getStackInSlot(0).getCount() == 4, "insulation stacks to exactly 4");
        helper.assertTrue(!slots.insertItem(1, new ItemStack(IEItems.INSULATION_UPGRADE.get()), true).isEmpty(),
                "a second insulation slot must be refused");
        helper.assertTrue(slots.insertItem(1, new ItemStack(IEItems.TURBOCHARGER_UPGRADE.get(), 2), false).getCount() == 1,
                "turbo is limited to 1");
        helper.assertTrue(!slots.insertItem(2, new ItemStack(IEItems.TURBOCHARGER_UPGRADE.get()), true).isEmpty(),
                "no turbo in a second slot");
        helper.assertTrue(slots.insertItem(2, new ItemStack(IEItems.AIR_COOLING_UPGRADE.get()), false).isEmpty(), "air cooling fits");
        helper.assertTrue(!slots.insertItem(2, new ItemStack(IEItems.ALTERNATOR_UPGRADE.get()), true).isEmpty(),
                "only three types: the slots are full");
        helper.assertTrue(!slots.insertItem(0, new ItemStack(IEItems.ENGINE_OIL.get()), true).isEmpty(), "non-upgrades refused");
        EngineUpgrades installed = controller.engine().upgrades();
        helper.assertTrue(installed.equals(new EngineUpgrades(4, true, true, false)), "simulation sees " + installed);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void upgradesSurviveSaveAndLoad(GameTestHelper helper) {
        EngineControllerBlockEntity controller = EngineGameTests.buildAndForm(helper);
        controller.upgradeInventory().insertItem(0, new ItemStack(IEItems.INSULATION_UPGRADE.get(), 3), false);
        controller.upgradeInventory().insertItem(1, new ItemStack(IEItems.ALTERNATOR_UPGRADE.get()), false);
        var registries = helper.getLevel().registryAccess();
        var saved = controller.saveWithoutMetadata(registries);
        EngineControllerBlockEntity copy = new EngineControllerBlockEntity(controller.getBlockPos(), controller.getBlockState());
        copy.loadWithComponents(saved, registries);
        helper.assertTrue(copy.engine().upgrades().equals(new EngineUpgrades(3, false, false, true)),
                "upgrades not restored: " + copy.engine().upgrades());
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 600)
    public static void builtInAlternatorRechargesTheStarterBufferWhileRunning(GameTestHelper helper) {
        EngineControllerBlockEntity controller = EngineGameTests.buildAndForm(helper);
        controller.upgradeInventory().insertItem(0, new ItemStack(IEItems.ALTERNATOR_UPGRADE.get()), false);
        EngineGameTests.fillFuel(helper, new FluidStack(IEFluids.GASOLINE.get(), 4000));
        EngineGameTests.charge(helper, 5_000);
        int[] afterStart = new int[1];
        helper.runAfterDelay(2, () -> helper.assertTrue(controller.start() == EngineNotice.NONE, "start refused: " + controller.engine().notice()));
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(controller.engine().state() == EngineState.RUNNING, "not running: " + controller.engine().notice());
            afterStart[0] = controller.energyStorage().getEnergyStored();
        });
        helper.runAfterDelay(500, () -> {
            int gained = controller.energyStorage().getEnergyStored() - afterStart[0];
            // ≈ 8 FE/tick over 400 ticks (a bit less if the idle speed sags under the load).
            helper.assertTrue(gained > 2_500 && gained < 3_500, "alternator recharged " + gained + " FE in 400 ticks");
            helper.succeed();
        });
    }

    /** Prerelease5.1 (user report: 4 of every upgrade fit through the GUI): the menu's upgrade slots enforce the limits. */
    @GameTest(template = TEMPLATE)
    public static void guiUpgradeSlotsEnforcePerTypeLimits(GameTestHelper helper) {
        EngineControllerBlockEntity controller = EngineGameTests.buildAndForm(helper);
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(helper.getLevel());
        var menu = controller.createMenu(0, player.getInventory(), player);
        helper.assertTrue(menu != null, "no menu");
        var insulationSlot = menu.slots.get(0);
        var turboSlot = menu.slots.get(1);
        ItemStack rest = insulationSlot.safeInsert(new ItemStack(IEItems.INSULATION_UPGRADE.get(), 6), 6);
        helper.assertTrue(insulationSlot.getItem().getCount() == 4 && rest.getCount() == 2, "insulation slot holds " + insulationSlot.getItem().getCount());
        rest = turboSlot.safeInsert(new ItemStack(IEItems.TURBOCHARGER_UPGRADE.get(), 4), 4);
        helper.assertTrue(turboSlot.getItem().getCount() == 1 && rest.getCount() == 3, "turbo slot holds " + turboSlot.getItem().getCount());
        helper.assertTrue(!menu.slots.get(2).mayPlace(new ItemStack(IEItems.TURBOCHARGER_UPGRADE.get())), "second turbo slot allowed");
        helper.assertTrue(controller.engine().upgrades().equals(new EngineUpgrades(4, false, true, false)),
                "simulation sees " + controller.engine().upgrades());
        helper.succeed();
    }
}
