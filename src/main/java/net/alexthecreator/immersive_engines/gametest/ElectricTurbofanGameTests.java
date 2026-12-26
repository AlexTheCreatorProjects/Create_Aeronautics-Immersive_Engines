package net.alexthecreator.immersive_engines.gametest;

import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.IEBlocks;
import net.alexthecreator.immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.immersive_engines.multiblock.IEMultiblocks;
import net.alexthecreator.immersive_engines.multiblock.MultiblockDefinition;
import net.alexthecreator.immersive_engines.multiblock.MultiblockFormation;
import net.alexthecreator.immersive_engines.multiblock.StructureOrientation;
import net.alexthecreator.immersive_engines.simulation.engine.EngineNotice;
import net.alexthecreator.immersive_engines.simulation.engine.IEEngineTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.alexthecreator.immersive_engines.simulation.engine.EngineState;

/** The Electric Engine and the Turbofan in the world. */
@GameTestHolder(ImmersiveEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class ElectricTurbofanGameTests {
    private static final String TEMPLATE = "empty_5x5x9";
    /** Facing north: right = −x, up = +y, back = +z. */
    private static final BlockPos CONTROLLER = new BlockPos(2, 1, 1);

    private static BlockPos at(int right, int up, int back) {
        return StructureOrientation.toWorld(CONTROLLER, EngineGameTests.FACING, new Vec3i(right, up, back));
    }

    private static EngineControllerBlockEntity buildAndForm(GameTestHelper helper, MultiblockDefinition def, BlockPos... ports) {
        EngineGameTests.build(helper, CONTROLLER, def);
        for (BlockPos port : ports) {
            helper.setBlock(port, IEBlocks.ENGINE_PORT.get());
        }
        MultiblockFormation.tryForm(helper.getLevel(), helper.absolutePos(CONTROLLER), def);
        helper.assertTrue(MultiblockFormation.isFormed(helper.getBlockState(CONTROLLER)), def.id() + " did not form");
        return helper.getBlockEntity(CONTROLLER);
    }

    private static void charge(EngineControllerBlockEntity engine) {
        for (int i = 0; i < 20; i++) {
            engine.energyStorage().receiveEnergy(3_000, false);
        }
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void electricEngineRunsOnItsEnergyBuffer(GameTestHelper helper) {
        EngineControllerBlockEntity engine = buildAndForm(helper, IEMultiblocks.ELECTRIC_ENGINE, at(-1, 0, 1), at(1, 0, 1));
        helper.assertTrue(engine.engineType() == IEEngineTypes.ELECTRIC_ENGINE, "engine type " + engine.engineType().id());
        helper.assertTrue(engine.energyStorage().getMaxEnergyStored() == 30_000, "buffer " + engine.energyStorage().getMaxEnergyStored());
        charge(engine);
        helper.assertTrue(engine.start() == EngineNotice.NONE, "start: " + engine.engine().notice());
        engine.setThrottleCommand(1);
        int before = engine.energyStorage().getEnergyStored();
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(engine.engine().rpm() > 1000, "rpm " + engine.engine().rpm() + " notice " + engine.engine().notice());
            helper.assertTrue(engine.energyStorage().getEnergyStored() < before, "used no energy");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void electricEngineStopsPullingWithoutEnergy(GameTestHelper helper) {
        EngineControllerBlockEntity engine = buildAndForm(helper, IEMultiblocks.ELECTRIC_ENGINE);
        helper.assertTrue(engine.start() == EngineNotice.NONE, "start: " + engine.engine().notice());
        engine.setThrottleCommand(1);
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(engine.engine().rpm() < 1, "turned without energy: " + engine.engine().rpm());
            helper.assertTrue(engine.engine().notice() == EngineNotice.NO_ENERGY, "notice " + engine.engine().notice());
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 1000)
    public static void turbofanSpoolsUpAndMakesThrust(GameTestHelper helper) {
        EngineControllerBlockEntity engine = buildAndForm(helper, IEMultiblocks.TURBOFAN, at(0, 0, 1), at(0, 1, 1));
        helper.assertTrue(engine.engineType() == IEEngineTypes.TURBOFAN, "engine type " + engine.engineType().id());
        helper.assertTrue(engine.fuelCapacity() == 8000, "fuel capacity " + engine.fuelCapacity());
        IFluidHandler tank = engine.fuelInputHandler();
        helper.assertTrue(tank != null, "no fuel handler");
        helper.assertTrue(tank.fill(new FluidStack(TestFuels.diesel(), 8000), IFluidHandler.FluidAction.EXECUTE) == 8000, "diesel not accepted");
        charge(engine);
        helper.assertTrue(engine.getBlockDirection() == Direction.WEST, "exhaust side " + engine.getBlockDirection());
        helper.assertTrue(engine.getThrust() == 0 && !engine.isActive(), "thrust at rest");
        helper.assertTrue(engine.start() == EngineNotice.NONE, "start: " + engine.engine().notice());
        helper.runAfterDelay(400, () -> {
            helper.assertTrue(engine.engine().state() == EngineState.RUNNING,
                    "not running: " + engine.engine().notice());
            engine.setThrottleCommand(1);
        });
        helper.runAfterDelay(900, () -> {
            helper.assertTrue(engine.isActive(), "not active");
            helper.assertTrue(engine.getThrust() > 15_000, "thrust " + engine.getThrust() + " at " + engine.engine().rpm() + " RPM");
            helper.succeed();
        });
    }
}
