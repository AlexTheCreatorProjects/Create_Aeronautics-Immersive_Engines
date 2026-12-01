package net.alexthecreator.create_aeronautics_immersive_engines.gametest;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.infrastructure.config.AllConfigs;
import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.block.ModBlocks;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.EnginePortBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.EnginePortMode;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.compat.create.ConverterMath;
import net.alexthecreator.create_aeronautics_immersive_engines.compat.create.HighSpeedConverterBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.engine.EngineNotice;
import net.alexthecreator.create_aeronautics_immersive_engines.fluid.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Real Create interop: engine port (1,1,2) → gearbox (0,1,2) → High-Speed Converter (0,1,3, Create side south) →
 * Create shaft (0,1,4) → Create encased fan (0,1,5, stress impact 2 su/RPM).
 */
@GameTestHolder(CreateAeronauticsImmersiveEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class CreateConverterGameTests {
    private static final String TEMPLATE = "empty_5x5x9";
    private static final BlockPos PORT = new BlockPos(1, 1, 2);
    private static final BlockPos GEARBOX = new BlockPos(0, 1, 2);
    private static final BlockPos CONVERTER = new BlockPos(0, 1, 3);
    private static final BlockPos SHAFT = new BlockPos(0, 1, 4);
    private static final BlockPos FAN = new BlockPos(0, 1, 5);

    @GameTest(template = TEMPLATE, timeoutTicks = 500)
    public static void converterDrivesCreateWithinItsLimitsAndCreateLoadsTheEngine(GameTestHelper helper) {
        EngineControllerBlockEntity engine = EngineGameTests.buildAndForm(helper, h -> h.setBlock(PORT,
                ModBlocks.ENGINE_PORT.get().defaultBlockState().setValue(EnginePortBlock.MODE, EnginePortMode.POWER_OUTPUT)));
        EngineGameTests.fillFuel(helper, new FluidStack(ModFluids.GASOLINE.get(), 4000));
        EngineGameTests.charge(helper, 20_000);
        helper.setBlock(GEARBOX, ModBlocks.HIGH_SPEED_GEARBOX.get());
        helper.setBlock(CONVERTER, ModBlocks.HIGH_SPEED_CONVERTER.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.SOUTH));
        helper.setBlock(SHAFT, AllBlocks.SHAFT.getDefaultState().setValue(RotatedPillarKineticBlock.AXIS, Direction.Axis.Z));
        helper.setBlock(FAN, AllBlocks.ENCASED_FAN.getDefaultState().setValue(DirectionalKineticBlock.FACING, Direction.SOUTH));

        helper.runAfterDelay(2, () -> {
            helper.assertTrue(engine.start() == EngineNotice.NONE, "start refused: " + engine.engine().notice());
            engine.engine().setThrottle(1.0);
        });
        helper.runAfterDelay(320, () -> {
            HighSpeedConverterBlockEntity converter = helper.getBlockEntity(CONVERTER);
            KineticBlockEntity shaft = helper.getBlockEntity(SHAFT);
            KineticBlockEntity fan = helper.getBlockEntity(FAN);
            double ieRpm = engine.engine().rpm();
            int max = AllConfigs.server().kinetics.maxRotationSpeed.get();
            int expected = ConverterMath.createRpm(ieRpm, max);
            helper.assertTrue(Math.abs(converter.ieRpm() - ieRpm) < 1e-6, "converter turns with the engine");
            helper.assertTrue(Math.abs(converter.createRpm() - expected) <= 2, "create rpm " + converter.createRpm() + " expected ~" + expected);
            helper.assertTrue(converter.createRpm() > 0 && converter.createRpm() <= max, "within Create's limit: " + converter.createRpm());
            helper.assertTrue(converter.trip() == ConverterMath.Trip.NONE, "tripped: " + converter.trip());
            helper.assertTrue(Math.abs(shaft.getSpeed()) == converter.createRpm(), "Create shaft speed " + shaft.getSpeed());
            helper.assertTrue(Math.abs(fan.getSpeed()) == converter.createRpm(), "fan speed " + fan.getSpeed());
            helper.assertTrue(!fan.isOverStressed(), "Create network overstressed");
            double load = engine.engine().shaftTorqueNm();
            helper.assertTrue(load > 3 && load < 8, "fan load on the engine (expected ≈ 5 N·m): " + load);
            helper.destroyBlock(GEARBOX); // cut the drive: the massless converter must stop at once
        });
        helper.runAfterDelay(322, () -> {
            HighSpeedConverterBlockEntity converter = helper.getBlockEntity(CONVERTER);
            KineticBlockEntity shaft = helper.getBlockEntity(SHAFT);
            helper.assertTrue(converter.ieRpm() == 0 && converter.createRpm() == 0, "converter coasts: " + converter.ieRpm());
            helper.assertTrue(shaft.getSpeed() == 0, "Create shaft still turning without drive: " + shaft.getSpeed());
            helper.assertTrue(Math.abs(engine.engine().shaftTorqueNm()) < 1e-6, "engine still loaded: " + engine.engine().shaftTorqueNm());
            helper.setBlock(GEARBOX, ModBlocks.HIGH_SPEED_GEARBOX.get());
        });
        helper.runAfterDelay(345, () -> {
            KineticBlockEntity shaft = helper.getBlockEntity(SHAFT);
            helper.assertTrue(Math.abs(shaft.getSpeed()) > 0, "reconnected: Create should turn again");
            helper.destroyBlock(CONVERTER);
        });
        helper.runAfterDelay(350, () -> {
            KineticBlockEntity shaft = helper.getBlockEntity(SHAFT);
            helper.assertTrue(shaft.getSpeed() == 0, "Create shaft still turning after the converter was removed: " + shaft.getSpeed());
            helper.assertTrue(Math.abs(engine.engine().shaftTorqueNm()) < 1e-6, "engine still loaded: " + engine.engine().shaftTorqueNm());
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void stoppedHighSpeedSideLeavesCreateStill(GameTestHelper helper) {
        helper.setBlock(CONVERTER, ModBlocks.HIGH_SPEED_CONVERTER.get().defaultBlockState()
                .setValue(DirectionalKineticBlock.FACING, Direction.SOUTH));
        helper.setBlock(SHAFT, AllBlocks.SHAFT.getDefaultState().setValue(RotatedPillarKineticBlock.AXIS, Direction.Axis.Z));
        helper.runAfterDelay(40, () -> {
            HighSpeedConverterBlockEntity converter = helper.getBlockEntity(CONVERTER);
            KineticBlockEntity shaft = helper.getBlockEntity(SHAFT);
            helper.assertTrue(converter.createRpm() == 0 && shaft.getSpeed() == 0, "nothing drives it, nothing may turn");
            helper.succeed();
        });
    }
}
