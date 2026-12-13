package net.alexthecreator.immersive_engines.gametest;

import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.IEBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Prerelease8: flowing fluids must not wash away this mod's blocks (formed parts, shafts, converter, ...). */
@GameTestHolder(ImmersiveEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class FluidResistanceGameTests {
    private static final String TEMPLATE = "empty_5x5x9";

    /** Every state of every block we register (except our fluids) blocks fluids, i.e. vanilla counts it solid. */
    @GameTest(template = TEMPLATE)
    public static void everyStateOfEveryBlockHoldsBackFluids(GameTestHelper helper) {
        int states = 0;
        for (var entry : IEBlocks.BLOCKS.getEntries()) {
            if (entry.get() instanceof LiquidBlock) {
                continue;
            }
            for (BlockState state : entry.get().getStateDefinition().getPossibleStates()) {
                helper.assertTrue(state.blocksMotion(), "fluids would replace " + state);
                states++;
            }
        }
        helper.assertTrue(states > 1000, "checked only " + states + " states");
        helper.succeed();
    }

    /** In the world: a High-Speed Shaft (thin hitbox) next to a water source survives the flow. */
    @GameTest(template = TEMPLATE, timeoutTicks = 60)
    public static void waterDoesNotWashAwayAShaft(GameTestHelper helper) {
        // A closed 3x3 basin (floor + walls), so the water can only spread sideways inside it.
        for (int x = 0; x <= 4; x++) {
            for (int z = 2; z <= 6; z++) {
                boolean wall = x == 0 || x == 4 || z == 2 || z == 6;
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE.defaultBlockState());
                if (wall) {
                    helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE.defaultBlockState());
                }
            }
        }
        BlockPos water = new BlockPos(2, 1, 4);
        BlockPos shaft = water.south();
        helper.setBlock(shaft, IEBlocks.HIGH_SPEED_SHAFT.get().defaultBlockState()
                .trySetValue(BlockStateProperties.AXIS, Direction.Axis.X));
        helper.setBlock(water, Blocks.WATER.defaultBlockState());
        helper.runAfterDelay(40, () -> {
            helper.assertBlockPresent(Blocks.WATER, water.east()); // the water did spread sideways
            helper.assertBlockPresent(IEBlocks.HIGH_SPEED_SHAFT.get(), shaft);
            helper.succeed();
        });
    }
}
