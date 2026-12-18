package net.alexthecreator.immersive_engines.gametest;

import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.IEBlocks;
import net.alexthecreator.immersive_engines.block.custom.EnginePortBlock;
import net.alexthecreator.immersive_engines.block.custom.EnginePortMode;
import net.alexthecreator.immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.immersive_engines.block.entity.RadiatorControllerBlockEntity;
import net.alexthecreator.immersive_engines.fluid.IEFluids;
import net.alexthecreator.immersive_engines.multiblock.IEMultiblocks;
import net.alexthecreator.immersive_engines.multiblock.MultiblockFormation;
import net.alexthecreator.immersive_engines.multiblock.MultiblockMember;
import net.alexthecreator.immersive_engines.multiblock.StructureOrientation;
import net.alexthecreator.immersive_engines.simulation.engine.EngineController;
import net.alexthecreator.immersive_engines.simulation.engine.EngineNotice;
import net.alexthecreator.immersive_engines.simulation.engine.EngineState;
import com.simibubi.create.AllBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Prerelease6: the Radiator multiblock and the external cooling loop with an engine. */
@GameTestHolder(ImmersiveEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class RadiatorGameTests {
    private static final String TEMPLATE = "empty_5x5x9";
    private static final String WIDE = "empty_11x5x9";
    private static final Direction FACING = Direction.NORTH;

    /** Builds and forms a radiator with its controller at {@code controller} (cube behind it, y −1..1). */
    static RadiatorControllerBlockEntity buildRadiator(GameTestHelper helper, BlockPos controller) {
        helper.setBlock(controller, IEBlocks.RADIATOR_CONTROLLER.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, FACING));
        for (MultiblockMember member : IEMultiblocks.RADIATOR.members()) {
            helper.setBlock(StructureOrientation.toWorld(controller, FACING, member.offset()), member.stateFor(FACING));
        }
        MultiblockFormation.FormResult result = MultiblockFormation.tryForm(helper.getLevel(), helper.absolutePos(controller), IEMultiblocks.RADIATOR);
        helper.assertTrue(result instanceof MultiblockFormation.FormResult.Formed, "radiator did not form: " + result);
        return helper.getBlockEntity(controller);
    }

    private static IFluidHandler fluid(GameTestHelper helper, BlockPos pos) {
        return helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(pos), Direction.UP);
    }

    private static BlockPos at(BlockPos controller, net.minecraft.core.Vec3i offset) {
        return StructureOrientation.toWorld(controller, FACING, offset);
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void radiatorFormsWithOneWayPortsAndCoolsHotCoolant(GameTestHelper helper) {
        BlockPos controller = new BlockPos(2, 2, 1);
        RadiatorControllerBlockEntity radiator = buildRadiator(helper, controller);
        // Formed looks: casings are Multiblock Parts (radiator cells), ports the radiator piece.
        BlockState casing = helper.getBlockState(at(controller, new net.minecraft.core.Vec3i(1, 1, 2)));
        helper.assertTrue(casing.is(net.alexthecreator.immersive_engines.block.IEBlocks.MULTIBLOCK_PART.get()), "casing should be a part: " + casing);
        BlockPos input = at(controller, IEMultiblocks.RADIATOR_INPUT);
        BlockPos output = at(controller, IEMultiblocks.RADIATOR_OUTPUT);
        helper.assertTrue(EnginePortBlock.isRadiatorPiece(helper.getLevel(), helper.absolutePos(input), helper.getBlockState(input)), "input port kind");

        IFluidHandler in = fluid(helper, input);
        IFluidHandler out = fluid(helper, output);
        helper.assertTrue(in != null && out != null, "radiator ports expose no fluid handler");
        helper.assertTrue(in.fill(new FluidStack(IEFluids.COOLANT.get(), 100), IFluidHandler.FluidAction.SIMULATE) == 0, "input takes cold coolant");
        helper.assertTrue(out.fill(new FluidStack(IEFluids.HOT_COOLANT.get(), 100), IFluidHandler.FluidAction.SIMULATE) == 0, "output takes fluid");
        helper.assertTrue(in.fill(new FluidStack(IEFluids.HOT_COOLANT.get(), 1000), IFluidHandler.FluidAction.EXECUTE) == 1000, "hot coolant refused");
        helper.assertTrue(in.drain(100, IFluidHandler.FluidAction.SIMULATE).isEmpty(), "input can be drained");

        helper.runAfterDelay(100, () -> {
            // Port looks (Prerelease7.2): the structure check gives the top port the "in" and the bottom port the "out" model.
            helper.assertTrue(helper.getBlockState(input).getValue(EnginePortBlock.MODE) == RadiatorControllerBlockEntity.INPUT_PORT_MODE,
                    "input port mode " + helper.getBlockState(input).getValue(EnginePortBlock.MODE));
            helper.assertTrue(helper.getBlockState(output).getValue(EnginePortBlock.MODE) == RadiatorControllerBlockEntity.OUTPUT_PORT_MODE,
                    "output port mode " + helper.getBlockState(output).getValue(EnginePortBlock.MODE));
            int cooled = radiator.loop().outputMb();
            // still air, at the climate's ambient temperature (Prerelease11.2; 2.625 mB/tick at 20 °C), minus the first ticks
            double ambient = net.alexthecreator.immersive_engines.compat.climate.AmbientTemperature.at(helper.getLevel(), radiator.getBlockPos());
            double expected = 100 * net.alexthecreator.immersive_engines.simulation.engine.ExternalCooling.radiatorMbPerTick(ambient,
                    net.alexthecreator.immersive_engines.simulation.engine.ExternalCooling.airflowFactor(0));
            helper.assertTrue(cooled >= expected * 0.83 && cooled <= expected + 3, "radiator cooled " + cooled + " mB in 100 ticks, expected ≈ " + expected);
            helper.assertTrue(radiator.loop().inputMb() + cooled == 1000, "coolant not conserved");
            FluidStack drained = out.drain(1000, IFluidHandler.FluidAction.EXECUTE);
            helper.assertTrue(drained.getFluid() == IEFluids.COOLANT.get() && drained.getAmount() == cooled, "output drain " + drained.getAmount());
            helper.succeed();
        });
    }

    /**
     * Full loop: an engine (cold-in and hot-out ports) and a radiator, with the test moving the fluids each tick like
     * pumps and pipes would. A hot engine sends its heat into the radiator and cools faster than with its own cooling.
     */
    @GameTest(template = WIDE, timeoutTicks = 800)
    public static void engineAndRadiatorFormACoolingLoop(GameTestHelper helper) {
        BlockPos coldIn = new BlockPos(1, 1, 2);
        BlockPos hotOut = new BlockPos(3, 1, 2);
        EngineControllerBlockEntity engine = EngineGameTests.buildAndForm(helper, h -> {
            h.setBlock(coldIn, IEBlocks.ENGINE_PORT.get().defaultBlockState().setValue(EnginePortBlock.MODE, EnginePortMode.COOLANT_COLD_IN));
            h.setBlock(hotOut, IEBlocks.ENGINE_PORT.get().defaultBlockState().setValue(EnginePortBlock.MODE, EnginePortMode.COOLANT_HOT_OUT));
        });
        BlockPos radController = new BlockPos(7, 2, 1);
        RadiatorControllerBlockEntity radiator = buildRadiator(helper, radController);
        BlockPos radIn = at(radController, IEMultiblocks.RADIATOR_INPUT);
        BlockPos radOut = at(radController, IEMultiblocks.RADIATOR_OUTPUT);

        IFluidHandler engineIn = fluid(helper, coldIn);
        IFluidHandler engineOut = fluid(helper, hotOut);
        helper.assertTrue(engineIn != null && engineOut != null, "engine coolant ports expose no fluid handler");
        helper.assertTrue(engineIn.fill(new FluidStack(IEFluids.HOT_COOLANT.get(), 10), IFluidHandler.FluidAction.SIMULATE) == 0,
                "cold-in port takes hot coolant");
        helper.assertTrue(engineIn.fill(new FluidStack(IEFluids.COOLANT.get(), 1000), IFluidHandler.FluidAction.EXECUTE) == 1000, "coolant refused");
        // A hot, stopped engine (100 °C).
        engine.engine().restore(new EngineController.Snapshot(EngineState.STOPPED, EngineNotice.NONE, 0, 100, 0, 0, 0, false));

        // "Pipes": every tick hot coolant engine → radiator and coolant radiator → engine.
        for (int t = 1; t < 600; t++) {
            helper.runAfterDelay(t, () -> {
                IFluidHandler rIn = fluid(helper, radIn);
                IFluidHandler rOut = fluid(helper, radOut);
                FluidStack hot = engineOut.drain(50, IFluidHandler.FluidAction.SIMULATE);
                int accepted = rIn.fill(hot, IFluidHandler.FluidAction.EXECUTE);
                engineOut.drain(accepted, IFluidHandler.FluidAction.EXECUTE);
                FluidStack cold = rOut.drain(50, IFluidHandler.FluidAction.SIMULATE);
                int back = engineIn.fill(cold, IFluidHandler.FluidAction.EXECUTE);
                rOut.drain(back, IFluidHandler.FluidAction.EXECUTE);
            });
        }
        double[] at200 = new double[1];
        helper.runAfterDelay(200, () -> at200[0] = engine.engine().temperatureC());
        helper.runAfterDelay(600, () -> {
            double temp = engine.engine().temperatureC();
            int total = engine.coolantLoop().inputMb() + engine.coolantLoop().outputMb()
                    + radiator.loop().inputMb() + radiator.loop().outputMb();
            helper.assertTrue(total == 1000, "coolant lost or created in the loop: " + total + " mB");
            // Own cooling alone (stopped): 100 → ≈ 92 °C in 30 s; the loop (400 W/K) takes far more.
            helper.assertTrue(temp < 80, "engine still at " + temp + " °C after 30 s in the loop");
            helper.assertTrue(temp < at200[0], "engine not cooling");
            helper.succeed();
        });
    }

    /**
     * Prerelease7 fix: a Create pipe running past a radiator port connects to it when the radiator forms (members are
     * formed before the controller, so the port's own neighbour updates came too early; forming now refreshes them).
     */
    @GameTest(template = TEMPLATE, timeoutTicks = 40)
    public static void formingConnectsAdjacentCreatePipes(GameTestHelper helper) {
        BlockPos controller = new BlockPos(2, 2, 1);
        helper.setBlock(controller, IEBlocks.RADIATOR_CONTROLLER.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, FACING));
        for (MultiblockMember member : IEMultiblocks.RADIATOR.members()) {
            helper.setBlock(StructureOrientation.toWorld(controller, FACING, member.offset()), member.stateFor(FACING));
        }
        BlockPos port = at(controller, IEMultiblocks.RADIATOR_INPUT);
        BlockPos pipe = at(controller, new net.minecraft.core.Vec3i(0, 1, 3)); // just behind the input port
        Direction towardsPort = Direction.fromDelta(port.getX() - pipe.getX(), port.getY() - pipe.getY(), port.getZ() - pipe.getZ());
        Direction along = towardsPort.getClockWise();
        // A straight pipe passing the port sideways: pipe - pipe - pipe.
        helper.setBlock(pipe.relative(along), AllBlocks.FLUID_PIPE.getDefaultState());
        helper.setBlock(pipe.relative(along.getOpposite()), AllBlocks.FLUID_PIPE.getDefaultState());
        helper.setBlock(pipe, AllBlocks.FLUID_PIPE.get().updateBlockState(AllBlocks.FLUID_PIPE.getDefaultState(), along, null,
                helper.getLevel(), helper.absolutePos(pipe)));
        BooleanProperty side = PipeBlock.PROPERTY_BY_DIRECTION.get(towardsPort); // test structures are not rotated
        helper.assertFalse(helper.getBlockState(pipe).getValue(side), "pipe connected to an unformed port");

        MultiblockFormation.FormResult result = MultiblockFormation.tryForm(helper.getLevel(), helper.absolutePos(controller), IEMultiblocks.RADIATOR);
        helper.assertTrue(result instanceof MultiblockFormation.FormResult.Formed, "radiator did not form: " + result);
        helper.assertTrue(helper.getBlockState(pipe).getValue(side), "pipe did not connect to the formed port: " + helper.getBlockState(pipe));
        helper.succeed();
    }

    /** Prerelease7.2: breaking a formed radiator resets its ports' look modes, so a reused port starts in Power Output. */
    @GameTest(template = TEMPLATE, timeoutTicks = 100)
    public static void breakingTheRadiatorResetsPortModes(GameTestHelper helper) {
        BlockPos controller = new BlockPos(2, 2, 1);
        buildRadiator(helper, controller);
        BlockPos input = at(controller, IEMultiblocks.RADIATOR_INPUT);
        BlockPos output = at(controller, IEMultiblocks.RADIATOR_OUTPUT);
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(helper.getBlockState(output).getValue(EnginePortBlock.MODE) == RadiatorControllerBlockEntity.OUTPUT_PORT_MODE,
                    "looks not applied");
            helper.setBlock(at(controller, new net.minecraft.core.Vec3i(1, 1, 1)), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
        });
        helper.runAfterDelay(60, () -> {
            helper.assertFalse(MultiblockFormation.isFormed(helper.getBlockState(controller)), "radiator still formed");
            helper.assertTrue(helper.getBlockState(input).getValue(EnginePortBlock.MODE) == EnginePortMode.POWER_OUTPUT,
                    "input port mode " + helper.getBlockState(input).getValue(EnginePortBlock.MODE));
            helper.assertTrue(helper.getBlockState(output).getValue(EnginePortBlock.MODE) == EnginePortMode.POWER_OUTPUT,
                    "output port mode " + helper.getBlockState(output).getValue(EnginePortBlock.MODE));
            helper.succeed();
        });
    }

    /** Prerelease11.4, with Cold Sweat: an idle radiator gives no heat, one cooling Hot Coolant warms a mob next to it. */
    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void workingRadiatorWarmsNearbyEntities(GameTestHelper helper) {
        if (!net.alexthecreator.immersive_engines.compat.coldsweat.ColdSweatCompat.isLoaded()) {
            helper.succeed();
            return;
        }
        BlockPos controller = new BlockPos(2, 2, 1);
        RadiatorControllerBlockEntity radiator = buildRadiator(helper, controller);
        var mob = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.PIG, 2, 2, 0); // must not wander out of range
        double idle = net.alexthecreator.immersive_engines.compat.coldsweat.ColdSweatTestSupport.heatPerBlock(radiator, mob)
                .stream().mapToDouble(Double::doubleValue).sum();
        helper.assertTrue(idle == 0, "idle radiator heats: " + idle);
        IFluidHandler in = fluid(helper, at(controller, IEMultiblocks.RADIATOR_INPUT));
        in.fill(new FluidStack(IEFluids.HOT_COOLANT.get(), 1000), IFluidHandler.FluidAction.EXECUTE);
        helper.runAfterDelay(60, () -> {
            var heat = net.alexthecreator.immersive_engines.compat.coldsweat.ColdSweatTestSupport.heatPerBlock(radiator, mob);
            long sources = heat.stream().filter(h -> h > 0).count();
            double total = heat.stream().mapToDouble(Double::doubleValue).sum();
            helper.assertTrue(radiator.surfaceExcessK() > 20, "surface " + radiator.surfaceExcessK() + " K above the air");
            // > 0.15: the amount varies with the test biome's temperature and where the pig wanders (0.29 seen once)
            helper.assertTrue(sources == 1 && total > 0.15 && total <= 1.0, "radiator heat " + heat + " at distance "
                    + Math.sqrt(mob.distanceToSqr(helper.absoluteVec(controller.getCenter()))));
            helper.succeed();
        });
    }
}
