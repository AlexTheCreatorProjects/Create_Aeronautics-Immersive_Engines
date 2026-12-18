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
}
