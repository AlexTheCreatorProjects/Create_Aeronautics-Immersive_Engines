package net.alexthecreator.immersive_engines.gametest;

import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.IEBlocks;
import net.alexthecreator.immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.immersive_engines.block.entity.FuelTankBlockEntity;
import net.alexthecreator.immersive_engines.compat.powergrid.PowerGridCompat;
import net.alexthecreator.immersive_engines.config.IEConfig;
import net.alexthecreator.immersive_engines.simulation.engine.EngineNotice;
import net.alexthecreator.immersive_engines.simulation.engine.EngineState;
import net.alexthecreator.immersive_engines.fluid.IEFluids;
import net.alexthecreator.immersive_engines.multiblock.IEMultiblocks;
import net.alexthecreator.immersive_engines.multiblock.MultiblockFormation;
import net.alexthecreator.immersive_engines.multiblock.MultiblockMember;
import net.alexthecreator.immersive_engines.multiblock.StructureOrientation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import java.util.function.Consumer;
import net.alexthecreator.immersive_engines.advancement.IECriteriaTriggers;
import net.alexthecreator.immersive_engines.block.custom.EnginePortBlock;
import net.alexthecreator.immersive_engines.block.custom.EnginePortMode;
import net.alexthecreator.immersive_engines.multiblock.MultiblockDefinition;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;

/**
 * In-world engine tests: fuel/energy go in through the real NeoForge capabilities, the engine runs on the server
 * ticker. Run with ./gradlew runGameTestServer.
 */
@GameTestHolder(ImmersiveEngines.MOD_ID)
@PrefixGameTestTemplate(false)
public class EngineGameTests {
    private static final String TEMPLATE = "empty_5x5x9";
    static final BlockPos CONTROLLER = new BlockPos(2, 1, 1);
    static final Direction FACING = Direction.NORTH;

    private static BlockPos fuelTankPos() {
        for (MultiblockMember member : IEMultiblocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE.members()) {
            if (member.block() == IEBlocks.ENGINE_FUEL_TANK.get()) {
                return StructureOrientation.toWorld(CONTROLLER, FACING, member.offset());
            }
        }
        throw new IllegalStateException("no fuel tank in layout");
    }

    static EngineControllerBlockEntity buildAndForm(GameTestHelper helper) {
        return buildAndForm(helper, h -> {
        });
    }

    /** Builds the I4 with default blocks, lets {@code beforeForm} swap some (e.g. a casing for a port), then forms it. */
    static EngineControllerBlockEntity buildAndForm(GameTestHelper helper, Consumer<GameTestHelper> beforeForm) {
        return buildAndForm(helper, CONTROLLER, beforeForm);
    }

    /** As above with the controller at {@code controller} (facing {@link #FACING}). */
    static EngineControllerBlockEntity buildAndForm(GameTestHelper helper, BlockPos controller, Consumer<GameTestHelper> beforeForm) {
        build(helper, controller);
        beforeForm.accept(helper);
        MultiblockFormation.tryForm(helper.getLevel(), helper.absolutePos(controller), IEMultiblocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE);
        return helper.getBlockEntity(controller);
    }

    /** Places the I4's blocks (unformed) with the controller at {@code controller}. */
    static void build(GameTestHelper helper, BlockPos controller) {
        build(helper, controller, IEMultiblocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE);
    }

    /** Places an engine's blocks (unformed) with the controller at {@code controller} (any engine). */
    static void build(GameTestHelper helper, BlockPos controller, MultiblockDefinition engine) {
        helper.setBlock(controller, engine.controller().get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, FACING));
        for (MultiblockMember member : engine.members()) {
            BlockState state = member.stateFor(FACING); // exactly as in the structure file (e.g. the hatch faces rearwards)
            helper.setBlock(StructureOrientation.toWorld(controller, FACING, member.offset()), state);
        }
    }

    static int fillFuel(GameTestHelper helper, FluidStack stack) {
        IFluidHandler handler = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(fuelTankPos()), Direction.UP);
        helper.assertTrue(handler != null, "fuel tank exposes no fluid capability");
        return handler.fill(stack, IFluidHandler.FluidAction.EXECUTE);
    }

    /**
     * The starter buffer itself. The controller accepts no energy from outside (only an energy port,
     * Power Grid wiring or the built-in alternator feed it — tested elsewhere); these tests only need a charged engine.
     */
    private static IEnergyStorage energy(GameTestHelper helper) {
        return helper.<EngineControllerBlockEntity>getBlockEntity(CONTROLLER).energyStorage();
    }

    /** Fills the starter buffer in steps (it accepts at most 1000 FE per insert, like a per-tick rate). */
    static int charge(GameTestHelper helper, int amount) {
        IEnergyStorage storage = energy(helper);
        int inserted = 0;
        for (int i = 0; i < 100 && inserted < amount; i++) {
            inserted += storage.receiveEnergy(amount - inserted, false);
        }
        return inserted;
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void startsRunsAndStopsWhenAPartBreaks(GameTestHelper helper) {
        EngineControllerBlockEntity controller = buildAndForm(helper);
        helper.assertTrue(fillFuel(helper, new FluidStack(TestFuels.gasoline(), 1000)) == 1000, "fuel not accepted");
        helper.assertTrue(charge(helper, 10_000) == 10_000, "energy not accepted");

        helper.runAfterDelay(2, () -> {
            helper.assertTrue(controller.start() == EngineNotice.NONE, "start refused: " + controller.engine().notice());
        });
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(controller.engine().state() == EngineState.RUNNING,
                    "expected RUNNING, got " + controller.engine().state() + " / " + controller.engine().notice());
            helper.assertTrue(controller.engine().rpm() > 600, "rpm " + controller.engine().rpm());
            helper.assertTrue(controller.energyStorage().getEnergyStored() < 10_000, "starter used no energy");

            helper.destroyBlock(StructureOrientation.toWorld(CONTROLLER, FACING, IEMultiblocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE.members().get(6).offset()));
            helper.assertTrue(controller.engine().state() == EngineState.STOPPED, "engine kept running after structure broke");
            helper.assertTrue(controller.engine().outputRpm() == 0 && controller.engine().availablePowerW() == 0, "output not zero");
            helper.assertTrue(controller.start() == EngineNotice.NOT_FORMED, "unformed engine must not start");
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void crankingWithoutFuelStalls(GameTestHelper helper) {
        EngineControllerBlockEntity controller = buildAndForm(helper);
        charge(helper, 20_000);
        helper.runAfterDelay(2, () -> helper.assertTrue(controller.start() == EngineNotice.NONE, "start refused"));
        helper.runAfterDelay(130, () -> {
            helper.assertTrue(controller.engine().state() == EngineState.STALLED, "expected STALLED, got " + controller.engine().state());
            helper.assertTrue(controller.engine().notice() == EngineNotice.NO_FUEL, "notice " + controller.engine().notice());
            helper.succeed();
        });
    }

    @GameTest(template = TEMPLATE)
    public static void startIsRefusedWithoutEnergy(GameTestHelper helper) {
        EngineControllerBlockEntity controller = buildAndForm(helper);
        fillFuel(helper, new FluidStack(TestFuels.gasoline(), 1000));
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(controller.start() == EngineNotice.NO_ENERGY, "expected NO_ENERGY");
            helper.assertTrue(controller.engine().state() == EngineState.STOPPED, "should still be stopped");
            helper.succeed();
        });
    }

    /** The controller itself takes no energy; an energy port does (plain FE only without Power Grid, see compat/powergrid). */
    @GameTest(template = TEMPLATE)
    public static void controllerRefusesEnergyButAnEnergyPortTakesIt(GameTestHelper helper) {
        BlockPos energyPort = new BlockPos(3, 1, 2); // side port slot; its outer face points EAST to (4,1,2)
        EngineControllerBlockEntity controller = buildAndForm(helper, h -> h.setBlock(energyPort,
                IEBlocks.ENGINE_PORT.get().defaultBlockState().setValue(
                        EnginePortBlock.MODE,
                        EnginePortMode.ENERGY_INPUT)));
        for (Direction side : Direction.values()) {
            helper.assertTrue(helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, helper.absolutePos(CONTROLLER), side) == null,
                    "controller still accepts energy from " + side);
        }
        IEnergyStorage port = helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, helper.absolutePos(energyPort), Direction.EAST);
        if (!PowerGridCompat.isLoaded() || IEConfig.powerGridAllowsPlainFe()) {
            helper.assertTrue(port != null && port.receiveEnergy(500, false) == 500, "energy port did not take FE");
            helper.assertTrue(controller.energyStorage().getEnergyStored() == 500, "FE on the energy port did not reach the starter buffer");
        } else {
            helper.assertTrue(port == null, "plain FE accepted although Power Grid is installed");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void fuelTankRejectsNonGasoline(GameTestHelper helper) {
        buildAndForm(helper);
        helper.assertTrue(fillFuel(helper, new FluidStack(Fluids.WATER, 1000)) == 0, "water was accepted as fuel");
        EngineControllerBlockEntity engine = helper.getBlockEntity(CONTROLLER);
        helper.assertTrue(engine.fuelInputHandler().getFluidInTank(0).isEmpty(), "engine fuel not empty");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void energyCannotBeExtractedByCables(GameTestHelper helper) {
        buildAndForm(helper);
        IEnergyStorage storage = energy(helper);
        charge(helper, 5_000);
        helper.assertTrue(storage.extractEnergy(5_000, false) == 0, "energy was extractable");
        helper.assertTrue(storage.getEnergyStored() == 5_000, "energy changed");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void engineStateSurvivesSaveAndLoad(GameTestHelper helper) {
        EngineControllerBlockEntity controller = buildAndForm(helper);
        charge(helper, 7_000);
        controller.engine().setThrottle(0.4);
        var registries = helper.getLevel().registryAccess();
        var saved = controller.saveWithoutMetadata(registries);
        EngineControllerBlockEntity copy = new EngineControllerBlockEntity(controller.getBlockPos(), controller.getBlockState());
        copy.loadWithComponents(saved, registries);
        helper.assertTrue(copy.energyStorage().getEnergyStored() == 7_000, "energy not persisted");
        helper.assertTrue(Math.abs(copy.engine().throttle() - 0.4) < 1e-9, "throttle not persisted");
        helper.succeed();
    }

    /** The multiblock_formed trigger for the I4 grants "engine_assembled" (trigger registered, JSON valid). */
    @GameTest(template = TEMPLATE)
    public static void formingTheEngineGrantsEngineAssembledAdvancement(GameTestHelper helper) {
        build(helper, CONTROLLER);
        // A ServerPlayer that never logs in and has no connection: real advancement progress, but no login events, so
        // other mods do not send it payloads (makeMockServerPlayerInLevel failed on that). Fresh UUID per run. Without
        // negotiated channels onUse cannot send its feedback packets, so this forms directly and fires the trigger the
        // way onUse does (that one line is covered by code inspection only).
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(),
                helper.getLevel(), new GameProfile(UUID.randomUUID(), "ie_gametest"),
                ClientInformation.createDefault());
        AdvancementHolder advancement = helper.getLevel().getServer().getAdvancements()
                .get(ResourceLocation.fromNamespaceAndPath(ImmersiveEngines.MOD_ID,
                        "immersive_engines/engine_assembled"));
        helper.assertTrue(advancement != null, "advancement engine_assembled not loaded (run runData)");
        helper.assertFalse(player.getAdvancements().getOrStartProgress(advancement).isDone(), "granted before forming");
        IECriteriaTriggers.multiblockFormed(player,
                IEMultiblocks.GIGANTIC_PROPELLER.id());
        helper.assertFalse(player.getAdvancements().getOrStartProgress(advancement).isDone(), "granted by another multiblock");

        EngineControllerBlockEntity controller = helper.getBlockEntity(CONTROLLER);
        MultiblockFormation.tryForm(helper.getLevel(), helper.absolutePos(CONTROLLER), IEMultiblocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE);
        IECriteriaTriggers.multiblockFormed(player,
                IEMultiblocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE.id());
        helper.assertTrue(controller.isFormed(), "engine did not form");
        helper.assertTrue(player.getAdvancements().getOrStartProgress(advancement).isDone(), "engine_assembled not granted");
        helper.succeed();
    }
}
