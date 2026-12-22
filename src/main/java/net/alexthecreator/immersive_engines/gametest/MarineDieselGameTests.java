package net.alexthecreator.immersive_engines.gametest;

import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.IEBlocks;
import net.alexthecreator.immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.immersive_engines.multiblock.IEMultiblocks;
import net.alexthecreator.immersive_engines.multiblock.MultiblockFormation;
import net.alexthecreator.immersive_engines.multiblock.StructureOrientation;
import net.alexthecreator.immersive_engines.simulation.engine.EngineDefinitions;
import net.alexthecreator.immersive_engines.simulation.engine.EngineNotice;
import net.alexthecreator.immersive_engines.simulation.engine.IEEngineTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Prerelease12: the Gigantic Marine Diesel structure in the world. */
@GameTestHolder(ImmersiveEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class MarineDieselGameTests {
    private static final String TEMPLATE = "empty_13x9x7";
    /** Facing north: right = −x, up = +y, back = +z. Body right −5..5, up −1..5, back −1..3. */
    private static final BlockPos CONTROLLER = new BlockPos(6, 1, 1);

    private static BlockPos at(int right, int up, int back) {
        return StructureOrientation.toWorld(CONTROLLER, EngineGameTests.FACING, new Vec3i(right, up, back));
    }

    private static EngineControllerBlockEntity build(GameTestHelper helper) {
        EngineGameTests.build(helper, CONTROLLER, IEMultiblocks.GIGANTIC_MARINE_DIESEL);
        return helper.getBlockEntity(CONTROLLER);
    }

    private static void form(GameTestHelper helper) {
        MultiblockFormation.tryForm(helper.getLevel(), helper.absolutePos(CONTROLLER), IEMultiblocks.GIGANTIC_MARINE_DIESEL);
        helper.assertTrue(MultiblockFormation.isFormed(helper.getBlockState(CONTROLLER)), "marine diesel did not form");
    }

    @GameTest(template = TEMPLATE)
    public static void marineDieselFormsWithPortsOnTheBottomLayer(GameTestHelper helper) {
        EngineControllerBlockEntity engine = build(helper);
        // ports on the front, back and an end of the bottom layer
        for (BlockPos port : new BlockPos[] {at(-5, -1, 0), at(0, -1, 3), at(5, -1, 2)}) {
            helper.setBlock(port, IEBlocks.ENGINE_PORT.get());
        }
        // the walkway scaffolding as a player builds it (other support distance than in the structure file)
        helper.setBlock(at(0, 2, -1), helper.getBlockState(at(0, 2, -1))
                .setValue(BlockStateProperties.STABILITY_DISTANCE, 1).setValue(BlockStateProperties.BOTTOM, false));
        form(helper);
        helper.assertTrue(engine.engineType() == IEEngineTypes.GIGANTIC_MARINE_DIESEL, "engine type " + engine.engineType().id());
        helper.assertTrue(engine.engine().definition() == EngineDefinitions.GIGANTIC_MARINE_DIESEL, "wrong definition");
        helper.assertTrue(engine.fuelCapacity() == 4 * 8000, "fuel capacity " + engine.fuelCapacity());
        helper.assertTrue(engine.start() == EngineNotice.NO_STARTER, "starts at rest: " + engine.engine().notice());
        // front and back ports get the turned look (stub through their outer face), end ports the normal one
        for (BlockPos port : new BlockPos[] {at(-5, -1, 0), at(0, -1, 3), at(5, -1, 2)}) {
            var expected = port.equals(at(5, -1, 2)) ? net.alexthecreator.immersive_engines.block.custom.EnginePortKind.ENGINE_FULL
                    : net.alexthecreator.immersive_engines.block.custom.EnginePortKind.ENGINE_FULL_CROSS;
            var kind = helper.getLevel().getBlockEntity(helper.absolutePos(port)) instanceof net.alexthecreator.immersive_engines.block.entity.EnginePortBlockEntity p
                    ? p.kind() : null;
            helper.assertTrue(kind == expected, "port " + port + " kind " + kind);
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void marineDieselRejectsPortsAboveTheBottomLayer(GameTestHelper helper) {
        build(helper);
        helper.setBlock(at(-3, 0, 0), IEBlocks.ENGINE_PORT.get());
        MultiblockFormation.tryForm(helper.getLevel(), helper.absolutePos(CONTROLLER), IEMultiblocks.GIGANTIC_MARINE_DIESEL);
        helper.assertFalse(MultiblockFormation.isFormed(helper.getBlockState(CONTROLLER)), "formed with a port in the second layer");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void marineDieselTakesDieselOnly(GameTestHelper helper) {
        build(helper);
        form(helper);
        IFluidHandler tank = helper.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,
                helper.absolutePos(at(5, 0, -1)), Direction.UP);
        helper.assertTrue(tank != null, "fuel tank exposes no fluid capability");
        helper.assertTrue(tank.fill(new FluidStack(TestFuels.gasoline(), 1000), IFluidHandler.FluidAction.EXECUTE) == 0, "took gasoline");
        helper.assertTrue(tank.fill(new FluidStack(TestFuels.diesel(), 20_000), IFluidHandler.FluidAction.EXECUTE) == 20_000, "diesel not accepted");
        helper.assertFalse(helper.getBlockState(at(0, 2, -1)).is(Blocks.AIR), "walkway fell off");
        helper.succeed();
    }

    /**
     * I4 (controller (2,1,1)) → left port (3,1,2) → shaft → Mechanical Gearbox (input (5,1,2), output (9,1,2)) → shaft
     * (10,1,2) → the marine diesel's west end port (11,1,2), marine controller (16,2,1) facing north.
     */
    /** The chain's blocks (Prerelease12.3: shared by the start and the clutch tests). */
    private record Chain(EngineControllerBlockEntity i4, net.alexthecreator.immersive_engines.block.entity.GearboxControllerBlockEntity gearbox,
                         EngineControllerBlockEntity marine) {
    }

    @GameTest(template = "empty_24x9x8", timeoutTicks = 1300)
    public static void anI4StartsTheMarineDieselThroughAGearbox(GameTestHelper helper) {
        Chain chain = buildChain(helper, IEBlocks.HIGH_SPEED_SHAFT.get().defaultBlockState()
                .setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.X));
        EngineControllerBlockEntity i4 = chain.i4();
        var gearbox = chain.gearbox();
        EngineControllerBlockEntity marine = chain.marine();
        startAndCheck(helper, i4, gearbox, marine);
    }

    /** Builds the chain; {@code link} is the block at (10,1,2) between the gearbox output and the marine port. */
    private static Chain buildChain(GameTestHelper helper, net.minecraft.world.level.block.state.BlockState link) {
        net.minecraft.world.level.block.state.BlockState powerOut = IEBlocks.ENGINE_PORT.get().defaultBlockState()
                .setValue(net.alexthecreator.immersive_engines.block.custom.EnginePortBlock.MODE,
                        net.alexthecreator.immersive_engines.block.custom.EnginePortMode.POWER_OUTPUT);
        EngineControllerBlockEntity i4 = EngineGameTests.buildAndForm(helper, h -> h.setBlock(new BlockPos(3, 1, 2), powerOut));
        EngineGameTests.fillFuel(helper, new FluidStack(TestFuels.gasoline(), 4000));
        EngineGameTests.charge(helper, 20_000);
        helper.setBlock(new BlockPos(4, 1, 2), IEBlocks.HIGH_SPEED_SHAFT.get().defaultBlockState()
                .setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.X));
        helper.setBlock(new BlockPos(10, 1, 2), link);
        BlockPos gearboxPos = new BlockPos(7, 1, 3);
        helper.setBlock(gearboxPos, IEBlocks.MECHANICAL_GEARBOX_CONTROLLER.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        for (var member : IEMultiblocks.MECHANICAL_GEARBOX.members()) {
            helper.setBlock(StructureOrientation.toWorld(gearboxPos, Direction.SOUTH, member.offset()),
                    member.block() == IEBlocks.ENGINE_PORT.get() ? powerOut : member.stateFor(Direction.SOUTH));
        }
        MultiblockFormation.tryForm(helper.getLevel(), helper.absolutePos(gearboxPos), IEMultiblocks.MECHANICAL_GEARBOX);
        net.alexthecreator.immersive_engines.block.entity.GearboxControllerBlockEntity gearbox = helper.getBlockEntity(gearboxPos);
        helper.assertTrue(gearbox.isFormed(), "gearbox did not form");
        gearbox.setTargetRpm(100);

        BlockPos marinePos = new BlockPos(16, 2, 1);
        EngineGameTests.build(helper, marinePos, IEMultiblocks.GIGANTIC_MARINE_DIESEL);
        BlockPos marinePort = StructureOrientation.toWorld(marinePos, EngineGameTests.FACING, new Vec3i(5, -1, 1));
        helper.assertTrue(marinePort.equals(new BlockPos(11, 1, 2)), "marine port at " + marinePort);
        helper.setBlock(marinePort, powerOut);
        MultiblockFormation.tryForm(helper.getLevel(), helper.absolutePos(marinePos), IEMultiblocks.GIGANTIC_MARINE_DIESEL);
        helper.assertTrue(MultiblockFormation.isFormed(helper.getBlockState(marinePos)), "marine diesel did not form");
        EngineControllerBlockEntity marine = helper.getBlockEntity(marinePos);
        IFluidHandler tank = helper.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,
                helper.absolutePos(StructureOrientation.toWorld(marinePos, EngineGameTests.FACING, new Vec3i(5, 0, -1))), Direction.UP);
        tank.fill(new FluidStack(TestFuels.diesel(), 8000), IFluidHandler.FluidAction.EXECUTE);
        return new Chain(i4, gearbox, marine);
    }

    private static void startAndCheck(GameTestHelper helper, EngineControllerBlockEntity i4,
                                      net.alexthecreator.immersive_engines.block.entity.GearboxControllerBlockEntity gearbox,
                                      EngineControllerBlockEntity marine) {
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(i4.start() == EngineNotice.NONE, "I4 start refused: " + i4.engine().notice());
            i4.engine().setThrottle(1.0);
        });
        helper.runAfterDelay(100, () -> helper.assertTrue(marine.start() == EngineNotice.NONE,
                "marine start refused while turned: " + marine.engine().notice() + " at " + marine.engine().rpm() + " RPM"));
        helper.runAfterDelay(300, () -> {
            String status = "I4 " + i4.engine().state() + " " + Math.round(i4.engine().rpm()) + " RPM throttle " + i4.engine().throttle() + " shaft " + Math.round(i4.engine().shaftTorqueNm()) + " N·m, gearbox in "
                    + Math.round(gearbox.inputRpm()) + " out " + Math.round(gearbox.outputRpm()) + " ratio " + gearbox.ratio()
                    + " clutch " + gearbox.clutchState() + " " + Math.round(gearbox.clutchTorqueOutNm()) + " N·m, marine "
                    + Math.round(marine.engine().rpm()) + " RPM";
            System.out.println("marine chain: " + status);
            helper.assertTrue(marine.engine().rpm() > EngineDefinitions.GIGANTIC_MARINE_DIESEL.minFiringRpm(), "not turned: " + status);
        });
        helper.runAfterDelay(1150, () -> { // up to 3 × 140 ticks of ignition delay in a cold test biome
            System.out.println("marine chain end: marine " + marine.engine().state() + " " + Math.round(marine.engine().rpm()) + " RPM");
            helper.assertTrue(marine.engine().state() == net.alexthecreator.immersive_engines.simulation.engine.EngineState.RUNNING,
                    "marine " + marine.engine().state() + " / " + marine.engine().notice());
            helper.succeed();
        });
    }

    /** Prerelease12.3: toggling a clutch between a gearbox and the marine diesel's flywheel must not create speed. */
    @GameTest(template = "empty_24x9x8", timeoutTicks = 700)
    public static void togglingAClutchOnTheMarineDieselCreatesNoSpeed(GameTestHelper helper) {
        Chain chain = buildChain(helper, IEBlocks.HIGH_SPEED_CLUTCH.get().defaultBlockState()
                .setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.X)
                .setValue(net.alexthecreator.immersive_engines.block.custom.HighSpeedClutchBlock.ENGAGED, false));
        BlockPos clutch = new BlockPos(10, 1, 2);
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(chain.i4().start() == EngineNotice.NONE, "I4 start refused: " + chain.i4().engine().notice());
            chain.i4().engine().setThrottle(1.0);
        });
        for (int t = 150; t < 600; t += 30) {
            boolean engage = (t / 30) % 2 == 1;
            helper.runAfterDelay(t, () -> helper.setBlock(clutch, helper.getBlockState(clutch)
                    .setValue(net.alexthecreator.immersive_engines.block.custom.HighSpeedClutchBlock.ENGAGED, engage)));
        }
        double[] maxOutput = {0};
        helper.onEachTick(() -> maxOutput[0] = Math.max(maxOutput[0], chain.gearbox().outputRpm()));
        helper.runAfterDelay(620, () -> {
            System.out.println("clutch toggling: max gearbox output " + maxOutput[0] + " RPM");
            helper.assertTrue(maxOutput[0] < 1000, "gearbox output reached " + maxOutput[0] + " RPM (target 100)");
            helper.succeed();
        });
    }
}
