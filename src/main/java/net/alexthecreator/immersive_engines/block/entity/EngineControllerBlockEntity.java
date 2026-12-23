package net.alexthecreator.immersive_engines.block.entity;

import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.custom.EnginePortBlock;
import net.alexthecreator.immersive_engines.block.custom.EnginePortMode;
import net.alexthecreator.immersive_engines.block.custom.FuelTankBlock;
import net.alexthecreator.immersive_engines.simulation.engine.EngineUpgrades;
import net.alexthecreator.immersive_engines.simulation.engine.*;
import net.alexthecreator.immersive_engines.menu.EngineControllerMenu;
import net.alexthecreator.immersive_engines.multiblock.*;
import net.alexthecreator.immersive_engines.simulation.drivetrain.*;
import net.alexthecreator.immersive_engines.component.IEDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.sounds.SoundSource;
import net.alexthecreator.immersive_engines.item.IEItems;
import net.alexthecreator.immersive_engines.sound.IESounds;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Block entity of an engine controller. Hosts, as separate concerns:
 * <ul>
 *   <li>the multiblock structure lifecycle ({@link MultiblockController});</li>
 *   <li>the engine runtime ({@link EngineController}, pure simulation) and its {@link EngineEnvironment}
 *       (fuel from the structure's fuel tanks, FE from this block's energy buffer);</li>
 *   <li>persistence, client sync for animations, and the GUI menu data.</li>
 * </ul>
 * All simulation runs server-side. Clients receive only the state and RPM (for animations); the open GUI receives its
 * values through menu data slots.
 */
public class EngineControllerBlockEntity extends BlockEntity implements net.alexthecreator.immersive_engines.multiblock.HeatEmitter, MultiblockController, MenuProvider, DrivetrainMemberHost,
        net.alexthecreator.immersive_engines.simulation.drivetrain.DisplayedSpeed,
        dev.ryanhcode.sable.api.block.propeller.BlockEntityPropeller, dev.ryanhcode.sable.api.block.propeller.BlockEntitySubLevelPropellerActor {
    private static final String MSG = "message." + ImmersiveEngines.MOD_ID + ".multiblock.";
    public static final String MSG_FORMED = MSG + "formed";
    public static final String MSG_ALREADY_FORMED = MSG + "already_formed";
    public static final String MSG_STATUS_UNAVAILABLE = MSG + "status_unavailable";
    public static final String MSG_MISMATCH = MSG + "mismatch";
    public static final String MSG_UNLOADED = MSG + "unloaded";
    public static final String MSG_IN_USE = MSG + "in_use";
    public static final String MSG_BROKEN = MSG + "broken";
    public static final String MSG_WRONG_ORIENTATION = MSG + "wrong_orientation";
    /** Prefix for "north", "east", ... */
    public static final String MSG_DIRECTION = MSG + "direction.";
    /** Prefix for MultiblockMember.RelativeFacing names in lower case ("front", "back", "left", "right"). */
    public static final String MSG_RELATIVE = MSG + "relative.";
    public static final String GUI_TITLE = "container." + ImmersiveEngines.MOD_ID + ".engine_controller";

    private static final double BROKEN_MESSAGE_RANGE = 16.0;

    /** Starter energy buffer. Values stay below 32767 so they fit the GUI's 16-bit data slots. */
    public static final int ENERGY_CAPACITY_FE = 20_000;
    public static final int COOLANT_CAPACITY_MB = 1000;
    public static final int ENERGY_MAX_INPUT_FE_PER_TICK = 1_000;
    /** Air temperature here (Prerelease11.2: Cold Sweat → Power Grid biome temperature → 15 °C). */
    private final net.alexthecreator.immersive_engines.compat.climate.AmbientTemperature.Cache ambient =
            new net.alexthecreator.immersive_engines.compat.climate.AmbientTemperature.Cache();
    private static final double THROTTLE_STEP = 0.1;

    /** Client sync: send when RPM changed by more than this fraction/absolute amount, at most every N ticks. */
    private static final double SYNC_RPM_FRACTION = 0.02;
    private static final double SYNC_RPM_ABSOLUTE = 10.0;
    private static final int SYNC_MIN_INTERVAL_TICKS = 4;
    /** Client sync: send when the load fraction (for engine sound) changed by more than this. */
    private static final double SYNC_LOAD_STEP = 0.08;

    /** This controller's engine type (Prerelease11: from {@link net.alexthecreator.immersive_engines.api.engine.EngineTypes}). */
    private final net.alexthecreator.immersive_engines.api.engine.EngineType type;
    private final EngineController engine;
    /** Energy buffer: the starter's, or an electric engine's supply (Prerelease12.5: size per engine type). */
    private final EngineEnergyStorage energy;
    /** Upgrade slots (Prerelease5); saved with the engine, so they travel with the controller item. */
    private final EngineUpgradeInventory upgrades;
    /** Optional intake air and exhaust (Prerelease12.7). */
    private final AirExhaust airExhaust = new AirExhaust(this::setChanged);
    /** External cooling (Prerelease6): Coolant in (COOLANT_COLD_IN ports) → Hot Coolant out (COOLANT_HOT_OUT ports). */
    private final net.alexthecreator.immersive_engines.compat.sable.AirSpeedSampler airSpeed = new net.alexthecreator.immersive_engines.compat.sable.AirSpeedSampler();
    private final CoolantLoop coolant = new CoolantLoop(COOLANT_CAPACITY_MB,
            net.alexthecreator.immersive_engines.fluid.IEFluids.COOLANT, net.alexthecreator.immersive_engines.fluid.IEFluids.HOT_COOLANT,
            this::setChanged);
    private final Environment environment = new Environment();
    /**
     * The engine's fuel while formed (Prerelease10.3): the fuel tanks become Multiblock Parts, so their fuel moves in
     * here when forming and back into the restored tanks on disassembly ({@link #absorbMember} / {@link #restoreMember}).
     * Fuel that has no tank to go back to (the tank itself was broken) is lost, as before.
     */
    private final net.neoforged.neoforge.fluids.capability.templates.FluidTank fuel =
            new net.neoforged.neoforge.fluids.capability.templates.FluidTank(FuelTankBlockEntity.CAPACITY_MB, FuelTankBlockEntity::isFuel) {
                @Override
                protected void onContentsChanged() {
                    setChanged();
                }
            };

    /** Own re-validation (first tick after load, recovery while unavailable, optional periodic backstop). */
    private final StructureCheckSchedule checks = new StructureCheckSchedule();
    /** True when the structure is formed AND every member chunk is loaded. Not persisted. */
    private boolean structureAvailable = false;

    // Server → client sync bookkeeping
    private EngineState lastSyncedState = EngineState.STOPPED;
    private double lastSyncedRpm;
    private double lastSyncedLoad;
    private int ticksSinceSync;

    // Redstone ports (see EngineRedstone)
    private final EngineRedstone.StartStopEdge startStopEdge = new EngineRedstone.StartStopEdge();
    private int redstoneOutputCooldown;
    /** Telemetry: strongest control signals (−1 = no such port), output/power port counts. Not persisted. */
    private int startStopSignal = -1;
    private int throttleSignal = -1;
    private int redstoneOutputPorts;
    private int powerOutputPorts;

    // Lifetime telemetry (persisted)
    private long runningTicks;
    private int successfulStarts;
    private long fuelUsedMb;
    private EngineState lastObservedState = EngineState.STOPPED;

    // Client-side animation state (see getCrankAngle)
    private EngineState clientState = EngineState.STOPPED;
    private double clientRpm;
    private double clientLoad;
    /** Client: installed insulation upgrades (engine sound volume). */
    private int clientInsulation;
    private double crankAngle;
    private double previousCrankAngle;
    /** Client ticks since {@link #clientState} last changed (for state-dependent animations, e.g. a starter engaging). */
    private int clientStateTicks;

    public EngineControllerBlockEntity(BlockPos pos, BlockState state) {
        super(IEBlockEntities.ENGINE_CONTROLLER.get(), pos, state);
        this.type = net.alexthecreator.immersive_engines.api.engine.EngineTypes.byController(state.getBlock())
                .orElseThrow(() -> new IllegalStateException("No engine type for " + state.getBlock()));
        this.energy = new EngineEnergyStorage(type.energyCapacityFe(), type.energyMaxInputFe(), this::setChanged);
        this.upgrades = new EngineUpgradeInventory(this::onUpgradesChanged, type::allowsUpgrade);
        this.engine = type.createRuntime();
        engine.setAirBoost(type.airBoost());
    }

    public MultiblockDefinition definition() {
        return type.structure();
    }

    public net.alexthecreator.immersive_engines.api.engine.EngineType engineType() {
        return type;
    }

    public EngineController engine() {
        return engine;
    }

    public IEnergyStorage energyStorage() {
        return energy;
    }

    public boolean isFormed() {
        return MultiblockFormation.isFormed(getBlockState());
    }

    /** Whether the formed structure is currently complete and fully loaded. */
    public boolean isStructureAvailable() {
        return structureAvailable;
    }

    // ---------------------------------------------------------------- thrust (Prerelease12.5, Sable propeller actor)

    /** Exhaust side: the structure's right end. Sable pushes the ship towards the opposite side (the intake). */
    @Override
    public Direction getBlockDirection() {
        return net.alexthecreator.immersive_engines.multiblock.MultiblockMember.RelativeFacing.RIGHT.resolve(facing());
    }

    @Override
    public double getAirflow() {
        return type.thrust() == null ? 0 : type.thrust().airflowMs(engine.rpm());
    }

    @Override
    public double getThrust() {
        return isActive() ? type.thrust().thrustPn(engine.rpm()) : 0;
    }

    /** Only formed engines with a fan make thrust. */
    @Override
    public boolean isActive() {
        return type.thrust() != null && isFormed() && engine.rpm() > 1;
    }

    @Override
    public dev.ryanhcode.sable.api.block.propeller.BlockEntityPropeller getPropeller() {
        return this;
    }

    public Direction facing() {
        return getBlockState().getValue(HorizontalDirectionalBlock.FACING);
    }

    // ---------------------------------------------------------------- server tick

    /** The air temperature around the engine, °C (cached, see {@link net.alexthecreator.immersive_engines.compat.climate.AmbientTemperature}). */
    public double ambientC() {
        return ambient.get(level, worldPosition);
    }

    @Override
    public double surfaceExcessK() {
        return Math.max(0, engineTemperatureC() - ambientC());
    }

    @Override
    public net.alexthecreator.immersive_engines.multiblock.MultiblockDefinition heatShape() {
        return definition();
    }

    /** Engine temperature for displays: the ambient temperature until the engine has been stepped once. */
    public double engineTemperatureC() {
        return engine.temperatureOr(ambientC());
    }

    public void serverTick() {
        if (!isFormed()) {
            structureAvailable = false;
            return;
        }
        if (checks.tick(structureAvailable)) {
            recheck();
            if (!isFormed()) {
                return; // invalidated by the check
            }
        }
        if (!structureAvailable) {
            // A member chunk is unloaded: freeze the engine (no fuel, no energy, no output) instead of guessing.
            if (engine.state().isActive()) {
                engine.markUnavailable();
            }
            return;
        }
        engine.clearNotice(EngineNotice.STRUCTURE_UNAVAILABLE);
        tickRedstonePorts();
        if (!type.hasShaftOutput()) {
            // No shaft output (Prerelease11; the Turbofan since 12.5): not a drivetrain member, so it steps itself; its fan
            // (if any) is the load, and Sable takes the thrust from the BlockEntityPropeller methods below.
            engine.setLoadTorqueNm(type.thrust() == null ? 0 : type.thrust().loadTorqueNm(engine.rpm()));
            engine.tick(environment);
            afterDrivetrainStep();
        } else if (level instanceof ServerLevel serverLevel) {
            // The engine itself is stepped by the drivetrain solver after all block entities ticked (alone when nothing
            // is connected to its output port); see afterDrivetrainStep.
            HighSpeedNetworkManager.get(serverLevel).touch(worldPosition, new NetworkTopology.NodeKey(worldPosition, 0));
        }
        syncToClientsIfNeeded();
    }

    private void invalidateDrivetrain() {
        if (level instanceof ServerLevel serverLevel) {
            HighSpeedNetworkManager.get(serverLevel).invalidate(worldPosition);
        }
    }

    // ---------------------------------------------------------------- redstone ports

    /**
     * Polls the formed Engine Ports of this structure (port slots only, ≤ 8 positions): control ports read the signal
     * arriving at their outer face; output ports get their level written into their blockstate when it changed, at
     * most every {@link EngineRedstone#OUTPUT_INTERVAL_TICKS}. Runs only while the structure is formed and available.
     */
    private void tickRedstonePorts() {
        if (level == null) {
            return;
        }
        boolean writeOutputs = --redstoneOutputCooldown <= 0;
        if (writeOutputs) {
            redstoneOutputCooldown = EngineRedstone.OUTPUT_INTERVAL_TICKS;
        }
        int startStop = -1;
        int throttle = -1;
        int outputs = 0;
        int powerPorts = 0;
        Direction facing = facing();
        for (IEMultiblocks.PortSlot slot : IEMultiblocks.portSlots(definition())) {
            BlockPos portPos = StructureOrientation.toWorld(worldPosition, facing, slot.offset());
            if (!level.isLoaded(portPos)) {
                continue;
            }
            BlockState port = level.getBlockState(portPos);
            if (!(port.getBlock() instanceof EnginePortBlock) || !MultiblockFormation.isFormed(port)) {
                continue;
            }
            EnginePortMode mode = port.getValue(EnginePortBlock.MODE);
            switch (mode.group()) {
                case POWER -> powerPorts++;
                case REDSTONE_CONTROL -> {
                    int signal = controlSignal(portPos);
                    if (mode == EnginePortMode.REDSTONE_START_STOP) {
                        startStop = Math.max(startStop, signal);
                    } else {
                        throttle = Math.max(throttle, signal);
                    }
                }
                case REDSTONE_OUTPUT -> {
                    outputs++;
                    if (writeOutputs) {
                        int value = EngineRedstone.outputLevel(mode, engine.state(), engine.rpm(), engine.shaftTorqueNm(),
                                engineTemperatureC(), ambientC(), fuelAmountMb(), fuelCapacityMb(), engine.definition());
                        if (value != port.getValue(EnginePortBlock.POWER)) {
                            level.setBlock(portPos, port.setValue(EnginePortBlock.POWER, value), Block.UPDATE_ALL);
                        }
                    }
                }
                default -> {
                }
            }
        }
        startStopSignal = startStop;
        throttleSignal = throttle;
        redstoneOutputPorts = outputs;
        powerOutputPorts = powerPorts;

        switch (startStopEdge.update(startStop)) {
            case START -> start();
            case STOP -> engine.requestStop();
            case NONE -> {
            }
        }
        if (throttle >= 0) {
            double target = EngineRedstone.throttleFor(throttle);
            if (engine.throttle() != target) {
                engine.setThrottle(target);
                setChanged();
            }
        }
    }

    /**
     * Redstone reaching a control port from any side (Prerelease12.2; before, only its outer face). Neighbouring
     * Engine Ports are skipped, so a redstone output port next to it cannot feed back into it.
     */
    private int controlSignal(BlockPos portPos) {
        int signal = 0;
        for (Direction side : Direction.values()) {
            BlockPos source = portPos.relative(side);
            if (level.isLoaded(source) && !(level.getBlockState(source).getBlock() instanceof EnginePortBlock)) {
                signal = Math.max(signal, level.getSignal(source, side));
            }
        }
        return signal;
    }

    /** Whether a formed throttle port currently owns the throttle (GUI/computer throttle commands are refused). */
    public boolean isThrottleRedstoneControlled() {
        return throttleSignal >= 0;
    }

    /** Sets the throttle (0..1) from the GUI or a computer; refused while redstone controls it. */
    public boolean setThrottleCommand(double throttle) {
        if (isThrottleRedstoneControlled()) {
            return false;
        }
        engine.setThrottle(Math.max(0, Math.min(1, throttle)));
        setChanged();
        forceSync();
        return true;
    }

    // ---------------------------------------------------------------- telemetry (GUI page 2, computers)

    public long runningTicks() {
        return runningTicks;
    }

    public int successfulStarts() {
        return successfulStarts;
    }

    public long fuelUsedMb() {
        return fuelUsedMb;
    }

    public int fuelMb() {
        return fuelAmountMb();
    }

    public int fuelCapacity() {
        return fuelCapacityMb();
    }

    /** The drivetrain network the engine's hub node is in, or null. */
    private @Nullable HighSpeedNetwork network() {
        if (!(level instanceof ServerLevel serverLevel)) {
            return null;
        }
        List<HighSpeedNetwork> networks = HighSpeedNetworkManager.get(serverLevel).networksAt(worldPosition);
        return networks.isEmpty() ? null : networks.get(0);
    }

    // ---------------------------------------------------------------- drivetrain member

    /** The engine as a drivetrain member: engine physics with this block's fuel/energy environment. */
    private final RotatingMember drivetrainMember = new RotatingMember() {
        @Override
        public double inertiaKgM2() {
            return engine.definition().inertiaKgM2();
        }

        @Override
        public double rpm() {
            return engine.rpm();
        }

        @Override
        public boolean isAtRest() {
            return engine.isAtRest(ambientC());
        }

        @Override
        public void beginStep() {
            engine.beginStep(environment);
        }

        @Override
        public double driveTorqueNm(double rpm) {
            return engine.stepDriveTorque(rpm);
        }

        @Override
        public double resistTorqueNm(double rpm) {
            return engine.stepResistTorque(rpm);
        }

        @Override
        public void afterSubstep(double rpmAfter, double dtSeconds, double shaftTorqueNm) {
            engine.stepAfterSubstep(rpmAfter, dtSeconds, shaftTorqueNm);
        }

        @Override
        public void endStep(double rpm) {
            engine.endStep(rpm);
        }

        @Override
        public double powerDemand() {
            return engine.state() == EngineState.RUNNING ? engine.throttle() : 0;
        }

        @Override
        public void onFrozen(HighSpeedNetwork.Status reason) {
            if (engine.state().isActive()) {
                engine.markDrivetrainUnavailable();
            }
        }
    };

    @Override
    public RotatingMember drivetrainMember() {
        return drivetrainMember;
    }

    @Override
    public void afterDrivetrainStep() {
        engine.clearNotice(EngineNotice.DRIVETRAIN_UNAVAILABLE);
        EngineState state = engine.state();
        playTransitionSound(lastObservedState, state);
        if (state == EngineState.RUNNING) {
            runningTicks++;
            if (lastObservedState != EngineState.RUNNING) {
                successfulStarts++;
            }
        }
        lastObservedState = state;
        setChanged();
    }

    @Override
    public void onMemberChanged(BlockPos memberPos) {
        if (level != null && !level.isClientSide && isFormed()) {
            recheck();
        }
    }

    private void recheck() {
        StructureValidator.Result result = MultiblockFormation.validate(level, worldPosition, facing(), definition());
        switch (result.outcome()) {
            case VALID -> structureAvailable = true;
            case UNKNOWN -> structureAvailable = false; // unloaded member: pause, never destroy
            case INVALID -> invalidate();
        }
    }

    private void invalidate() {
        onUnformed();
        MultiblockFormation.release(level, worldPosition, facing(), definition());
        Component message = Component.translatable(MSG_BROKEN);
        for (Player player : level.players()) {
            if (player.distanceToSqr(worldPosition.getCenter()) <= BROKEN_MESSAGE_RANGE * BROKEN_MESSAGE_RANGE) {
                player.displayClientMessage(message, true);
            }
        }
    }

    /** Structure no longer formed: the engine stops immediately and cannot output power. */
    @Override
    public void onUnformed() {
        structureAvailable = false;
        startStopEdge.reset();
        startStopSignal = -1;
        throttleSignal = -1;
        checks.requestNow();
        engine.onStructureLost();
        lastObservedState = EngineState.STOPPED;
        invalidateDrivetrain();
        setChanged();
        forceSync();
    }

    // ---------------------------------------------------------------- engine environment

    /** Fuel comes from the engine's own fuel store (the formed fuel tanks); starter energy from this block's buffer. */
    private final class Environment implements EngineEnvironment {
        @Override
        public int drainFuel(int amountMb, boolean simulate) {
            if (type.isElectric()) {
                // electric (Prerelease12.5): one fuel unit = fePerFuelUnit FE from the energy buffer, whole units only
                if (amountMb <= 0 || !isFormed()) {
                    return 0;
                }
                int per = type.fePerFuelUnit();
                int units = Math.min(amountMb, energy.consume(amountMb * per, true) / per);
                if (!simulate && units > 0) {
                    energy.consume(units * per, false);
                }
                return units;
            }
            int drained = amountMb <= 0 || !isFormed() || !type.burns(fuel.getFluid()) ? 0
                    : fuel.drain(amountMb, simulate ? IFluidHandler.FluidAction.SIMULATE : IFluidHandler.FluidAction.EXECUTE).getAmount();
            if (!simulate) {
                fuelUsedMb += drained;
            }
            return drained;
        }

        @Override
        public boolean fuelMismatch() {
            return !type.isElectric() && !fuel.isEmpty() && !type.burns(fuel.getFluid());
        }

        @Override
        public int circulateCoolant(int amountMb) {
            return coolant.transfer(amountMb);
        }

        @Override
        public int receiveStarterEnergy(int amountFe) {
            return energy.receiveEnergy(amountFe, false);
        }

        @Override
        public int extractStarterEnergy(int amountFe, boolean simulate) {
            return energy.consume(amountFe, simulate);
        }

        @Override
        public double airSpeedMs() {
            return level == null ? 0 : airSpeed.sample(level, worldPosition);
        }

        @Override
        public double ambientTemperatureC() {
            return ambientC();
        }

        @Override
        public double supplyIntakeAir(double demandMb) {
            return airExhaust.takeAir(demandMb);
        }

        @Override
        public void emitExhaust(double mb) {
            airExhaust.emitExhaust(mb);
        }
    }

    /** Coolant input for Engine Ports in COOLANT_COLD_IN mode (fill only). */
    public IFluidHandler coolantInputHandler() {
        return coolant.inputHandler();
    }

    /** Hot Coolant output for Engine Ports in COOLANT_HOT_OUT mode (drain only). */
    public IFluidHandler coolantOutputHandler() {
        return coolant.outputHandler();
    }

    public AirExhaust airExhaust() {
        return airExhaust;
    }

    public CoolantLoop coolantLoop() {
        return coolant;
    }

    /**
     * Fluid input for Engine Ports in FUEL_INPUT mode (and the formed fuel tank): the engine's fuel, or null when not
     * formed. Fills only with what this engine burns (Prerelease11); the store itself also holds other engine fuels that
     * came in with its tanks (they can be pumped out, the engine reports {@code WRONG_FUEL}).
     */
    public @Nullable IFluidHandler fuelInputHandler() {
        return isFormed() ? fuelInput : null;
    }

    private final IFluidHandler fuelInput = new IFluidHandler() {
        @Override
        public int getTanks() {
            return fuel.getTanks();
        }

        @Override
        public net.neoforged.neoforge.fluids.FluidStack getFluidInTank(int tank) {
            return fuel.getFluidInTank(tank);
        }

        @Override
        public int getTankCapacity(int tank) {
            return fuel.getTankCapacity(tank);
        }

        @Override
        public boolean isFluidValid(int tank, net.neoforged.neoforge.fluids.FluidStack stack) {
            return type.burns(stack);
        }

        @Override
        public int fill(net.neoforged.neoforge.fluids.FluidStack resource, FluidAction action) {
            return type.burns(resource) ? fuel.fill(resource, action) : 0;
        }

        @Override
        public net.neoforged.neoforge.fluids.FluidStack drain(net.neoforged.neoforge.fluids.FluidStack resource, FluidAction action) {
            return fuel.drain(resource, action);
        }

        @Override
        public net.neoforged.neoforge.fluids.FluidStack drain(int maxDrain, FluidAction action) {
            return fuel.drain(maxDrain, action);
        }
    };

    private int fuelAmountMb() {
        return type.burns(fuel.getFluid()) ? fuel.getFluidAmount() : 0;
    }

    private int fuelCapacityMb() {
        return isFormed() ? fuel.getCapacity() : 0;
    }

    /** Fuel tanks of the structure × their capacity. */
    private int fuelCapacityMbWhenFormed() {
        if (fuelTankCount < 0) {
            fuelTankCount = (int) definition().members().stream().filter(m -> m.block() instanceof FuelTankBlock).count();
        }
        return fuelTankCount * FuelTankBlockEntity.CAPACITY_MB;
    }

    private int fuelTankCount = -1;

    // ---------------------------------------------------------------- Multiblock Parts (Prerelease10.3)

    @Override
    public void absorbMember(net.minecraft.core.Vec3i offset, BlockState original, @Nullable BlockEntity blockEntity) {
        if (blockEntity instanceof FuelTankBlockEntity tank) {
            fuel.setCapacity(fuelCapacityMbWhenFormed());
            net.neoforged.neoforge.fluids.FluidStack stored = tank.fluidHandler().getFluidInTank(0).copy();
            if (!stored.isEmpty()) {
                fuel.fill(stored, IFluidHandler.FluidAction.EXECUTE);
            }
        }
    }

    @Override
    public void restoreMember(net.minecraft.core.Vec3i offset, BlockState original, @Nullable BlockEntity blockEntity) {
        if (blockEntity instanceof FuelTankBlockEntity tank) {
            net.neoforged.neoforge.fluids.FluidStack share = fuel.drain(FuelTankBlockEntity.CAPACITY_MB, IFluidHandler.FluidAction.EXECUTE);
            if (!share.isEmpty()) {
                tank.fluidHandler().fill(share, IFluidHandler.FluidAction.EXECUTE);
            }
        }
    }

    @Override
    public void afterRelease() {
        fuel.setFluid(net.neoforged.neoforge.fluids.FluidStack.EMPTY); // its tank was broken: lost, as before
        setChanged();
    }

    /** Maintenance hatch: Engine Oil / Repair Kit. Fuel tank: buckets and other fluid containers. */
    @Override
    public net.minecraft.world.ItemInteractionResult useItemOnPart(net.minecraft.core.Vec3i offset, BlockState original, ItemStack stack,
                                                                   Player player, InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
        boolean client = level == null || level.isClientSide;
        if (original.getBlock() instanceof net.alexthecreator.immersive_engines.block.custom.MaintenanceHatchBlock) {
            if (!(stack.getItem() instanceof net.alexthecreator.immersive_engines.item.custom.EngineServiceItem)) {
                return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (!client) {
                service(player, hand, stack);
            }
            return net.minecraft.world.ItemInteractionResult.sidedSuccess(client);
        }
        if (original.getBlock() instanceof FuelTankBlock) {
            if (client) { // the fuel is not synced: claim the click for anything holding fluid, the server decides
                return net.neoforged.neoforge.fluids.FluidUtil.getFluidHandler(stack).isPresent()
                        ? net.minecraft.world.ItemInteractionResult.SUCCESS
                        : net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            return net.alexthecreator.immersive_engines.util.FluidContainerSounds.interact(player, hand, level, hit.getBlockPos(), fuelInput)
                    ? net.minecraft.world.ItemInteractionResult.CONSUME
                    : net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        return net.minecraft.world.ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** Maintenance hatch, empty hand: the maintenance screen (Prerelease12.7; was the service report). */
    @Override
    public net.minecraft.world.InteractionResult useWithoutItemOnPart(net.minecraft.core.Vec3i offset, BlockState original, Player player,
                                                                      net.minecraft.world.phys.BlockHitResult hit) {
        if (!(original.getBlock() instanceof net.alexthecreator.immersive_engines.block.custom.MaintenanceHatchBlock)) {
            return net.minecraft.world.InteractionResult.PASS;
        }
        boolean client = level == null || level.isClientSide;
        if (!client && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            serverPlayer.openMenu(new net.minecraft.world.SimpleMenuProvider(
                    (id, inventory, p) -> new net.alexthecreator.immersive_engines.menu.MaintenanceMenu(id, inventory, this),
                    Component.translatable("gui." + ImmersiveEngines.MOD_ID + ".maintenance.title", getBlockState().getBlock().getName())),
                    buf -> net.alexthecreator.immersive_engines.menu.MaintenanceMenu.writeOpenData(buf, this));
        }
        return net.minecraft.world.InteractionResult.sidedSuccess(client);
    }

    @Override
    public @Nullable IFluidHandler partFluidHandler(net.minecraft.core.Vec3i offset, BlockState original, @Nullable Direction side) {
        return original.getBlock() instanceof FuelTankBlock ? fuelInput : null; // filtered like the ports (Prerelease11)
    }

    // ---------------------------------------------------------------- commands (server only, validated)

    public static final int BUTTON_START = 0;
    public static final int BUTTON_STOP = 1;
    public static final int BUTTON_THROTTLE_DOWN = 2;
    public static final int BUTTON_THROTTLE_UP = 3;

    /** Handles a GUI button. Returns false for unknown ids. Always re-validates the structure server-side. */
    public boolean handleButton(int buttonId) {
        switch (buttonId) {
            case BUTTON_START -> start();
            case BUTTON_STOP -> engine.requestStop();
            case BUTTON_THROTTLE_DOWN -> {
                return setThrottleCommand(Math.round((engine.throttle() - THROTTLE_STEP) * 10) / 10.0);
            }
            case BUTTON_THROTTLE_UP -> {
                return setThrottleCommand(Math.round((engine.throttle() + THROTTLE_STEP) * 10) / 10.0);
            }
            default -> {
                return false;
            }
        }
        setChanged();
        forceSync();
        return true;
    }

    /** Server-side start request; only possible on a formed, fully loaded structure. */
    public EngineNotice start() {
        if (!isFormed()) {
            return EngineNotice.NOT_FORMED;
        }
        recheck();
        if (!isFormed()) {
            return EngineNotice.NOT_FORMED;
        }
        if (!structureAvailable) {
            engine.markUnavailable();
            return EngineNotice.STRUCTURE_UNAVAILABLE;
        }
        return engine.requestStart(environment);
    }

    // ---------------------------------------------------------------- service (Maintenance Hatch, server only)

    private static final String MSG_SERVICE = "message." + ImmersiveEngines.MOD_ID + ".service.";

    /**
     * Uses a service item from the Maintenance Hatch. Consumes it (and returns the oil's bottle) only on success.
     * Always tells the player the outcome in the action bar.
     */
    public void service(Player player, InteractionHand hand, ItemStack stack) {
        performService(player, hand, stack, stack.is(IEItems.ENGINE_OIL.get()), null);
    }

    /**
     * From the maintenance screen (Prerelease12.7): repairs {@code part} with one Engine Repair Kit, or changes the oil
     * ({@code part} null) with one Engine Oil, taken from anywhere in the player's inventory (free in creative).
     */
    public void serviceFromScreen(Player player, @Nullable net.alexthecreator.immersive_engines.simulation.engine.EnginePart part) {
        net.minecraft.world.item.Item item = part == null ? IEItems.ENGINE_OIL.get() : IEItems.ENGINE_REPAIR_KIT.get();
        ItemStack stack = ItemStack.EMPTY;
        for (ItemStack candidate : player.getInventory().items) {
            if (candidate.is(item)) {
                stack = candidate;
                break;
            }
        }
        if (stack.isEmpty() && player.getOffhandItem().is(item)) {
            stack = player.getOffhandItem();
        }
        if (stack.isEmpty()) {
            if (!player.getAbilities().instabuild) {
                player.displayClientMessage(Component.translatable(MSG_SERVICE + (part == null ? "need_oil" : "need_kit")), true);
                return;
            }
            stack = new ItemStack(item); // creative: free
        }
        performService(player, null, stack, part == null, part);
    }

    private void performService(Player player, @Nullable InteractionHand hand, ItemStack stack, boolean oil,
                                @Nullable net.alexthecreator.immersive_engines.simulation.engine.EnginePart part) {
        net.alexthecreator.immersive_engines.simulation.engine.EnginePart target = oil ? null : part != null ? part : engine.mostWornPart();
        EngineController.ServiceResult result = oil ? engine.changeOil() : engine.repair(target, EngineMaintenance.REPAIR_KIT_AMOUNT);
        Component message = switch (result) {
            case DONE -> oil
                    ? Component.translatable(MSG_SERVICE + "oil_changed")
                    : Component.translatable(MSG_SERVICE + "repaired", Component.translatable("gui." + ImmersiveEngines.MOD_ID
                    + ".maintenance.part." + target.id()), percent(engine.maintenance().part(target)));
            case ENGINE_RUNNING -> Component.translatable(MSG_SERVICE + "engine_running");
            case TOO_HOT -> Component.translatable(MSG_SERVICE + "too_hot",
                    Math.round(engineTemperatureC()), Math.round(EngineMaintenance.SERVICE_MAX_C));
            case NOT_NEEDED -> Component.translatable(MSG_SERVICE + (oil ? "oil_fresh" : "not_worn"));
        };
        player.displayClientMessage(message, true);
        if (result != EngineController.ServiceResult.DONE || level == null) {
            return;
        }
        net.alexthecreator.immersive_engines.advancement.IECriteriaTriggers.engineServiced(player, oil
                ? net.alexthecreator.immersive_engines.advancement.EngineServicedTrigger.OIL
                : net.alexthecreator.immersive_engines.advancement.EngineServicedTrigger.REPAIR);
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
            if (oil) {
                ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
                if (stack.isEmpty() && hand != null) {
                    player.setItemInHand(hand, bottle);
                } else if (!player.getInventory().add(bottle)) {
                    player.drop(bottle, false);
                }
            }
        }
        level.playSound(null, worldPosition, (oil ? IESounds.SERVICE_OIL : IESounds.SERVICE_REPAIR).get(), SoundSource.BLOCKS,
                oil ? 0.4F : 1.0F, 1.0F); // the oil pour is mastered ≈ 10 dB louder than the wrench
        setChanged();
    }

    /** Live values for the maintenance screen (Prerelease12.7), see {@link net.alexthecreator.immersive_engines.menu.MaintenanceMenu}. */
    public net.minecraft.world.inventory.ContainerData maintenanceData() {
        return new net.minecraft.world.inventory.ContainerData() {
            @Override
            public int get(int index) {
                var parts = net.alexthecreator.immersive_engines.simulation.engine.EnginePart.values();
                EngineMaintenance m = engine.maintenance();
                if (index >= 0 && index < parts.length) {
                    return engine.hasPart(parts[index]) ? (int) Math.round(m.part(parts[index]) * 1000) : -1;
                }
                return switch (index - parts.length) {
                    case 0 -> (int) Math.round(m.oilLife() * 1000);
                    case 1 -> engine.hasDeposits() ? (int) Math.round(m.deposits() * 1000) : -1;
                    case 2 -> (int) Math.round(engineTemperatureC());
                    case 3 -> engine.state().isActive() ? net.alexthecreator.immersive_engines.menu.MaintenanceMenu.FLAG_ACTIVE : 0;
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int getCount() {
                return net.alexthecreator.immersive_engines.menu.MaintenanceMenu.DATA_COUNT;
            }
        };
    }

    private static long percent(double fraction) {
        return Math.round(fraction * 100);
    }

    // ---------------------------------------------------------------- one-shot sounds (server → all nearby players)

    /**
     * Fault one-shots (overheat, seize) for all nearby players. Engine noise, including catch, shutdown and stall, is
     * made on the client from the synced state (see client.EngineSounds).
     */
    private void playTransitionSound(EngineState from, EngineState to) {
        if (level == null || from == to) {
            return;
        }
        var sound = switch (to) {
            case FAULTED -> engine.notice() == EngineNotice.SEIZED ? IESounds.ENGINE_SEIZE : IESounds.ENGINE_OVERHEAT;
            default -> null;
        };
        if (sound != null) {
            level.playSound(null, worldPosition, sound.get(), SoundSource.BLOCKS, 0.7F, 1.0F);
        }
    }

    // ---------------------------------------------------------------- forming interaction (server only)

    public void onUse(Player player) {
        MultiblockFormation.FormResult result = MultiblockFormation.tryForm(level, worldPosition, definition());
        FormFeedback.highlight(player, level, worldPosition, definition(), result instanceof MultiblockFormation.FormResult.Formed);
        Component message = switch (result) {
            case MultiblockFormation.FormResult.Formed formed -> {
                checks.requestNow();
                structureAvailable = true;
                invalidateDrivetrain(); // the output port now exists
                net.alexthecreator.immersive_engines.advancement.IECriteriaTriggers.multiblockFormed(player, definition().id());
                yield Component.translatable(MSG_FORMED);
            }
            case MultiblockFormation.FormResult.AlreadyFormed already ->
                    Component.translatable(structureAvailable ? MSG_ALREADY_FORMED : MSG_STATUS_UNAVAILABLE);
            case MultiblockFormation.FormResult.Mismatch m -> Component.translatable(MSG_MISMATCH,
                    m.expected().block().getName(), FormFeedback.shown(level, m.pos()).getX(), FormFeedback.shown(level, m.pos()).getY(), FormFeedback.shown(level, m.pos()).getZ(),
                    m.found().getBlock().getName());
            case MultiblockFormation.FormResult.WrongOrientation w -> Component.translatable(MSG_WRONG_ORIENTATION,
                    w.member().block().getName(), FormFeedback.shown(level, w.pos()).getX(), FormFeedback.shown(level, w.pos()).getY(), FormFeedback.shown(level, w.pos()).getZ(),
                    directionName(w.actual()), directionName(w.required()),
                    Component.translatable(MSG_RELATIVE + w.relative().name().toLowerCase(Locale.ROOT)));
            case MultiblockFormation.FormResult.Unloaded u -> Component.translatable(MSG_UNLOADED,
                    FormFeedback.shown(level, u.pos()).getX(), FormFeedback.shown(level, u.pos()).getY(), FormFeedback.shown(level, u.pos()).getZ());
            case MultiblockFormation.FormResult.MemberInUse u -> Component.translatable(MSG_IN_USE,
                    FormFeedback.shown(level, u.pos()).getX(), FormFeedback.shown(level, u.pos()).getY(), FormFeedback.shown(level, u.pos()).getZ(),
                    FormFeedback.shown(level, u.otherController()).getX(), FormFeedback.shown(level, u.otherController()).getY(), FormFeedback.shown(level, u.otherController()).getZ());
        };
        player.displayClientMessage(message, false);
    }

    private static Component directionName(Direction direction) {
        return Component.translatable(MSG_DIRECTION + direction.getSerializedName());
    }

    // ---------------------------------------------------------------- GUI

    @Override
    public Component getDisplayName() {
        return Component.translatable(GUI_TITLE);
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new EngineControllerMenu(containerId, playerInventory, this, menuData);
    }

    /** Values for the GUI; see {@link EngineControllerMenu} for indices and units. Server side only. */
    private final ContainerData menuData = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case EngineControllerMenu.DATA_STATE -> engine.state().ordinal();
                case EngineControllerMenu.DATA_NOTICE -> engine.notice().ordinal();
                case EngineControllerMenu.DATA_RPM -> toShort(engine.rpm());
                case EngineControllerMenu.DATA_THROTTLE_PCT -> toShort(engine.throttle() * 100);
                case EngineControllerMenu.DATA_TEMP_DECI_C -> toShort(engineTemperatureC() * 10);
                case EngineControllerMenu.DATA_TORQUE_DECI_NM -> toShort(engine.combustionTorqueNm() * 10);
                case EngineControllerMenu.DATA_POWER_DECA_W -> toShort(engine.combustionPowerW() / 10);
                case EngineControllerMenu.DATA_FUEL_MB -> toShort(fuel.getFluidAmount()); // also wrong fuel (flag bit 3)
                case EngineControllerMenu.DATA_FUEL_CAPACITY_MB -> toShort(fuelCapacityMb());
                case EngineControllerMenu.DATA_ENERGY_FE -> toShort(energy.getEnergyStored());
                case EngineControllerMenu.DATA_ENERGY_CAPACITY_FE -> toShort(energy.getMaxEnergyStored());
                case EngineControllerMenu.DATA_LOAD_DECI_NM -> toShort(engine.shaftTorqueNm() * 10);
                case EngineControllerMenu.DATA_FUEL_RATE_CENTI_MB_S -> toShort(engine.fuelRateMlPerSec() * 100);
                case EngineControllerMenu.DATA_FLAGS -> (isFormed() ? 1 : 0) | (structureAvailable ? 2 : 0)
                        | (isThrottleRedstoneControlled() ? 4 : 0);
                case EngineControllerMenu.DATA_RUN_MINUTES -> toShort(runningTicks / 1200.0 - 0.5);
                case EngineControllerMenu.DATA_STARTS -> toShort(successfulStarts);
                case EngineControllerMenu.DATA_FUEL_USED_L -> toShort(fuelUsedMb / 1000.0 - 0.5);
                case EngineControllerMenu.DATA_NET_STATUS -> {
                    HighSpeedNetwork network = network();
                    yield network == null ? 0 : network.status().ordinal() + 1;
                }
                case EngineControllerMenu.DATA_NET_NODES -> {
                    HighSpeedNetwork network = network();
                    yield network == null ? 0 : toShort(network.nodeCount());
                }
                case EngineControllerMenu.DATA_NET_MEMBERS -> {
                    HighSpeedNetwork network = network();
                    yield network == null ? 0 : toShort(network.members().size());
                }
                case EngineControllerMenu.DATA_POWER_PORTS -> powerOutputPorts;
                case EngineControllerMenu.DATA_RS_START_SIGNAL -> startStopSignal;
                case EngineControllerMenu.DATA_RS_THROTTLE_SIGNAL -> throttleSignal;
                case EngineControllerMenu.DATA_RS_OUTPUT_PORTS -> redstoneOutputPorts;
                case EngineControllerMenu.DATA_CONDITION_PERMILLE -> toShort(engine.maintenance().condition() * 1000);
                case EngineControllerMenu.DATA_OIL_PERMILLE -> toShort(engine.maintenance().oilLife() * 1000);
                case EngineControllerMenu.DATA_COOLANT_IN_MB -> coolant.inputMb();
                case EngineControllerMenu.DATA_COOLANT_OUT_MB -> coolant.outputMb();
                case EngineControllerMenu.DATA_EXT_COOLING_DECA_W -> toShort(engine.externalCoolingW() / 10);
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            // read-only from the server's perspective
        }

        @Override
        public int getCount() {
            return EngineControllerMenu.DATA_COUNT;
        }
    };

    private static int toShort(double value) {
        return (int) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, Math.round(value)));
    }

    // ---------------------------------------------------------------- persistence

    // ---------------------------------------------------------------- item form (kept when the controller is broken)

    /**
     * The engine travels with the dropped controller item ({@link IEDataComponents#ENGINE_STATE}, copied by the loot
     * table): condition, oil, telemetry and starter charge survive breaking and replacing the controller. Only the
     * at-rest state is kept: a broken controller is a stopped engine (a hot faulted engine stays faulted).
     */
    @Override
    protected void collectImplicitComponents(net.minecraft.core.component.DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (level == null) {
            return;
        }
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, level.registryAccess());
        CompoundTag e = tag.getCompound("Engine");
        if (!EngineState.FAULTED.name().equals(e.getString("State"))) {
            e.putString("State", EngineState.STOPPED.name());
        }
        e.putString("Notice", EngineNotice.NONE.name());
        e.putDouble("Rpm", 0);
        e.putDouble("Throttle", 0);
        e.putInt("CrankTicks", 0);
        e.putDouble("FuelDebtMl", 0);
        e.putBoolean("FuelStarved", false);
        tag.remove("Fuel"); // fuel belongs to the tanks (given back on disassembly), never to the controller item
        components.set(IEDataComponents.ENGINE_STATE.get(), net.minecraft.world.item.component.CustomData.of(tag));
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        net.minecraft.world.item.component.CustomData data = input.get(IEDataComponents.ENGINE_STATE.get());
        if (data != null && level != null) {
            loadAdditional(data.copyTag(), level.registryAccess());
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Energy", energy.serializeNBT(registries));
        EngineController.Snapshot s = engine.snapshot();
        CompoundTag e = new CompoundTag();
        e.putString("State", s.state().name());
        e.putString("Notice", s.notice().name());
        e.putDouble("Rpm", s.rpm());
        e.putDouble("TemperatureC", s.temperatureC());
        e.putDouble("Throttle", s.throttle());
        e.putInt("CrankTicks", s.crankTicks());
        e.putDouble("FuelDebtMl", s.fuelDebtMl());
        e.putBoolean("FuelStarved", s.fuelStarved());
        e.putDouble("Condition", s.condition());
        e.putDouble("OilLife", s.oilLife());
        // Prerelease12.7: the individually worn parts
        e.putDouble("Cooling", engine.maintenance().part(net.alexthecreator.immersive_engines.simulation.engine.EnginePart.COOLING));
        e.putDouble("FuelSystem", engine.maintenance().part(net.alexthecreator.immersive_engines.simulation.engine.EnginePart.FUEL_SYSTEM));
        e.putDouble("Starter", engine.maintenance().part(net.alexthecreator.immersive_engines.simulation.engine.EnginePart.STARTER));
        e.putDouble("Deposits", engine.maintenance().deposits());
        tag.put("Engine", e);
        CompoundTag t = new CompoundTag();
        t.putLong("RunningTicks", runningTicks);
        t.putInt("Starts", successfulStarts);
        t.putLong("FuelUsedMb", fuelUsedMb);
        t.putInt("StartStopSignal", startStopEdge.last());
        tag.put("Telemetry", t);
        tag.put("Upgrades", upgrades.serializeNBT(registries));
        tag.put("Coolant", coolant.save(registries));
        tag.put("AirExhaust", airExhaust.save(registries));
        tag.put("Fuel", fuel.writeToNBT(registries, new CompoundTag()));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Coolant")) {
            coolant.load(tag.getCompound("Coolant"), registries);
        }
        if (tag.contains("AirExhaust")) {
            airExhaust.load(tag.getCompound("AirExhaust"), registries);
        }
        fuel.setCapacity(fuelCapacityMbWhenFormed());
        fuel.readFromNBT(registries, tag.getCompound("Fuel"));
        if (tag.contains("Upgrades")) {
            upgrades.deserializeNBT(registries, tag.getCompound("Upgrades"));
        }
        engine.setUpgrades(upgrades.upgrades());
        if (tag.contains("Energy")) {
            energy.deserializeNBT(registries, tag.get("Energy"));
        }
        if (tag.contains("Engine")) {
            CompoundTag e = tag.getCompound("Engine");
            engine.restore(new EngineController.Snapshot(
                    parseEnum(EngineState.class, e.getString("State"), EngineState.STOPPED),
                    parseEnum(EngineNotice.class, e.getString("Notice"), EngineNotice.NONE),
                    e.getDouble("Rpm"),
                    e.contains("TemperatureC") ? e.getDouble("TemperatureC") : Double.NaN,
                    e.getDouble("Throttle"),
                    e.getInt("CrankTicks"),
                    e.getDouble("FuelDebtMl"),
                    e.getBoolean("FuelStarved"),
                    e.contains("Condition") ? e.getDouble("Condition") : 1.0,
                    e.contains("OilLife") ? e.getDouble("OilLife") : 1.0));
            engine.maintenance().restoreParts(e.contains("Cooling") ? e.getDouble("Cooling") : 1.0,
                    e.contains("FuelSystem") ? e.getDouble("FuelSystem") : 1.0,
                    e.contains("Starter") ? e.getDouble("Starter") : 1.0,
                    e.contains("Deposits") ? e.getDouble("Deposits") : 0.0);
        }
        if (tag.contains("Telemetry")) {
            CompoundTag t = tag.getCompound("Telemetry");
            runningTicks = t.getLong("RunningTicks");
            successfulStarts = t.getInt("Starts");
            fuelUsedMb = t.getLong("FuelUsedMb");
            startStopEdge.restore(t.contains("StartStopSignal") ? t.getInt("StartStopSignal") : -1);
        }
        lastObservedState = engine.state();
        readSyncData(tag); // client: animation data from update packets
    }

    private static <E extends Enum<E>> E parseEnum(Class<E> type, String name, E fallback) {
        try {
            return Enum.valueOf(type, name);
        } catch (IllegalArgumentException e) {
            return fallback;
        }
    }

    // ---------------------------------------------------------------- client sync (state + RPM for animations)

    /** Combustion torque / peak torque in [0, 1]: how hard the engine works (drives the engine sound). */
    private double loadFraction() {
        return Math.max(0, Math.min(1, engine.combustionTorqueNm() / engine.definition().peakTorqueNm()));
    }

    private void syncToClientsIfNeeded() {
        ticksSinceSync++;
        double rpm = engine.rpm();
        boolean stateChanged = engine.state() != lastSyncedState;
        double threshold = Math.max(SYNC_RPM_ABSOLUTE, lastSyncedRpm * SYNC_RPM_FRACTION);
        boolean rpmChanged = Math.abs(rpm - lastSyncedRpm) > threshold || (rpm == 0 && lastSyncedRpm != 0);
        boolean loadChanged = Math.abs(loadFraction() - lastSyncedLoad) > SYNC_LOAD_STEP;
        if (stateChanged || ((rpmChanged || loadChanged) && ticksSinceSync >= SYNC_MIN_INTERVAL_TICKS)) {
            forceSync();
        }
    }

    private void forceSync() {
        if (level != null && !level.isClientSide) {
            lastSyncedState = engine.state();
            lastSyncedRpm = engine.rpm();
            lastSyncedLoad = loadFraction();
            ticksSinceSync = 0;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** Sent on chunk load and with every block update: only what clients need for animations. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("SyncState", engine.state().ordinal());
        tag.putFloat("SyncRpm", (float) engine.rpm());
        tag.putFloat("SyncLoad", (float) loadFraction());
        tag.putInt("SyncInsulation", upgrades.upgrades().insulation());
        return tag;
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private void readSyncData(CompoundTag tag) {
        if (tag.contains("SyncState")) {
            EngineState[] states = EngineState.values();
            int ordinal = tag.getInt("SyncState");
            setClientState(ordinal >= 0 && ordinal < states.length ? states[ordinal] : EngineState.STOPPED);
            clientRpm = tag.getFloat("SyncRpm");
            clientLoad = tag.getFloat("SyncLoad");
            clientInsulation = tag.getInt("SyncInsulation");
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && level.isClientSide) {
            net.alexthecreator.immersive_engines.client.sound.EngineSounds.stop(this); // broken or unloaded
        }
    }

    // ---------------------------------------------------------------- client animation hooks

    private void setClientState(EngineState state) {
        if (state != clientState) {
            clientState = state;
            clientStateTicks = 0;
        }
    }

    /** Ponder: show this crank speed without a simulation behind it (see {@link net.alexthecreator.immersive_engines.simulation.drivetrain.DisplayedSpeed}). */
    @Override
    public void setDisplayedRpm(double rpm) {
        clientRpm = Math.max(0, rpm);
    }

    /** Ponder: show this engine state (drives state-dependent animations such as cranking-only parts). */
    public void setDisplayedState(EngineState state) {
        setClientState(state);
    }

    /** Client tick: advances the crank angle from the last synced RPM (no simulation on the client). */
    public void clientTick() {
        net.alexthecreator.immersive_engines.client.sound.EngineSounds.tick(this);
        previousCrankAngle = crankAngle;
        if (clientStateTicks < Integer.MAX_VALUE) {
            clientStateTicks++;
        }
        crankAngle += EngineUnits.rpmToRadPerSec(clientRpm) * EngineUnits.SECONDS_PER_TICK;
        if (crankAngle > Math.PI * 2_000) { // keep precision; both values shift together so interpolation is intact
            crankAngle -= Math.PI * 2_000;
            previousCrankAngle -= Math.PI * 2_000;
        }
    }

    /** Client: crankshaft angle in radians, interpolated for smooth rendering. Animations derive from this. */
    public double getCrankAngle(float partialTick) {
        return previousCrankAngle + (crankAngle - previousCrankAngle) * partialTick;
    }

    /** Client: last synced engine state (for state-dependent animations/effects). */
    public EngineState getClientState() {
        return clientState;
    }

    /** Client: time since the synced state last changed, in seconds (interpolated). */
    public double getClientStateSeconds(float partialTick) {
        return (clientStateTicks + partialTick) * EngineUnits.SECONDS_PER_TICK;
    }

    /** Client: last synced load fraction (combustion torque / peak), 0..1. */
    /** Client: engine sound multiplier from installed insulation upgrades. */
    public double getClientSoundFactor() {
        return new EngineUpgrades(clientInsulation, false, false, false).soundFactor();
    }

    // ---------------------------------------------------------------- upgrades

    public EngineUpgradeInventory upgradeInventory() {
        return upgrades;
    }

    private void onUpgradesChanged() {
        engine.setUpgrades(upgrades.upgrades());
        setChanged();
        forceSync(); // insulation changes the engine sound on clients
    }

    public double getClientLoad() {
        return clientLoad;
    }

    /** Client: last synced crankshaft speed in RPM. */
    public double getClientRpm() {
        return clientRpm;
    }
}
