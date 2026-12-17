package net.alexthecreator.immersive_engines.block.entity;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.custom.EnginePortBlock;
import net.alexthecreator.immersive_engines.block.custom.EnginePortMode;
import net.alexthecreator.immersive_engines.compat.sable.AirSpeedSampler;
import net.alexthecreator.immersive_engines.fluid.IEFluids;
import net.alexthecreator.immersive_engines.multiblock.FormFeedback;
import net.alexthecreator.immersive_engines.multiblock.IEMultiblocks;
import net.alexthecreator.immersive_engines.multiblock.MultiblockController;
import net.alexthecreator.immersive_engines.multiblock.MultiblockFormation;
import net.alexthecreator.immersive_engines.multiblock.StructureCheckSchedule;
import net.alexthecreator.immersive_engines.multiblock.StructureOrientation;
import net.alexthecreator.immersive_engines.multiblock.StructureValidator;
import net.alexthecreator.immersive_engines.simulation.drivetrain.AnalyzerInfoProvider;
import net.alexthecreator.immersive_engines.simulation.engine.ExternalCooling;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * Radiator Controller block entity (Prerelease6): owns the Radiator's two tanks ({@link CoolantLoop}: Hot Coolant in →
 * Coolant out) and cools hot coolant back every tick while the structure is formed and complete, at
 * {@link ExternalCooling#radiatorW} (scaled by the ambient temperature and, on a moving Sable ship, the airflow).
 * The input port (back face, top centre) takes Hot Coolant, the output port (back face, bottom centre) gives Coolant.
 *
 * <p>Prerelease7: tank levels and cooling power are synced to the client for Create's goggle overlay (here and on the
 * two ports); a formed right-click does nothing (Prerelease8).
 */
public class RadiatorControllerBlockEntity extends BlockEntity implements MultiblockController, net.alexthecreator.immersive_engines.multiblock.HeatEmitter, AnalyzerInfoProvider, IHaveGoggleInformation {
    private static final String MSG = "message." + ImmersiveEngines.MOD_ID + ".radiator.";
    private static final double BROKEN_MESSAGE_RANGE = 16.0;
    private static final int SYNC_INTERVAL_TICKS = 10;
    public static final int CAPACITY_MB = 2000;
    /*
     * Radiator ports ignore their mode (their role comes from their position), so the mode only picks the port's look
     * (Prerelease7.2, no extra block states): the input (top, Hot Coolant in) gets INPUT_PORT_MODE and shows
     * radiator_port_in, the output (bottom, Coolant out) gets OUTPUT_PORT_MODE and shows radiator_port_out. Reset to
     * POWER_OUTPUT when the radiator is unformed.
     */
    public static final EnginePortMode INPUT_PORT_MODE = EnginePortMode.COOLANT_HOT_OUT;
    public static final EnginePortMode OUTPUT_PORT_MODE = EnginePortMode.COOLANT_COLD_IN;

    private final CoolantLoop loop = new CoolantLoop(CAPACITY_MB, IEFluids.HOT_COOLANT, IEFluids.COOLANT, this::setChanged);
    private final StructureCheckSchedule checks = new StructureCheckSchedule();
    private final AirSpeedSampler airSpeed = new AirSpeedSampler();
    private boolean structureAvailable;
    private double carryMb;
    private int lastCooledMb;
    /** Heat rejected, W, averaged over about a second (whole mB per tick would make it jump). Synced. */
    private double coolingW;
    /** Air speed (m/s) last used; synced for the goggles. */
    private double airSpeedMs;
    private int syncCountdown;
    private int lastSyncedHash;

    public RadiatorControllerBlockEntity(BlockPos pos, BlockState state) {
        super(IEBlockEntities.RADIATOR_CONTROLLER.get(), pos, state);
    }

    public boolean isFormed() {
        return MultiblockFormation.isFormed(getBlockState());
    }

    public boolean isStructureAvailable() {
        return structureAvailable;
    }

    public Direction facing() {
        return getBlockState().getValue(HorizontalDirectionalBlock.FACING);
    }

    public CoolantLoop loop() {
        return loop;
    }

    /** Hot Coolant cooled back in the last tick, mB. */
    public int lastCooledMb() {
        return lastCooledMb;
    }

    /** Heat rejected, W (averaged); on the client the last synced value. */
    public double coolingW() {
        return coolingW;
    }

    /**
     * Its core is about as hot as the Hot Coolant ({@value ExternalCooling#HOT_COOLANT_C} °C) while it works at full
     * capacity; less as it rejects less (Prerelease11.4, heat felt with Cold Sweat).
     */
    @Override
    public double surfaceExcessK() {
        double capacity = capacityW();
        double ambientC = ambient.get(level, worldPosition);
        if (capacity <= 0 || coolingW <= 0) {
            return 0;
        }
        return Math.max(0, ExternalCooling.HOT_COOLANT_C - ambientC) * Math.min(1, coolingW / capacity);
    }

    @Override
    public net.alexthecreator.immersive_engines.multiblock.MultiblockDefinition heatShape() {
        return net.alexthecreator.immersive_engines.multiblock.IEMultiblocks.RADIATOR;
    }

    /** What this radiator could reject right now, W. */
    public double capacityW() {
        return ExternalCooling.radiatorW(ambient.get(level, worldPosition), ExternalCooling.airflowFactor(airSpeedMs));
    }

    /** Air temperature here (Prerelease11.2), see {@link net.alexthecreator.immersive_engines.compat.climate.AmbientTemperature}. */
    private final net.alexthecreator.immersive_engines.compat.climate.AmbientTemperature.Cache ambient =
            new net.alexthecreator.immersive_engines.compat.climate.AmbientTemperature.Cache();

    public void serverTick() {
        tickCooling();
        if (--syncCountdown <= 0) {
            syncCountdown = SYNC_INTERVAL_TICKS;
            syncIfChanged();
        }
    }

    private void tickCooling() {
        if (!isFormed()) {
            stopCooling();
            return;
        }
        if (checks.tick(structureAvailable)) {
            recheck();
            if (!isFormed()) {
                return;
            }
        }
        if (!structureAvailable) {
            stopCooling();
            return;
        }
        airSpeedMs = airSpeed.sample(level, worldPosition);
        carryMb += ExternalCooling.radiatorMbPerTick(ambient.get(level, worldPosition), ExternalCooling.airflowFactor(airSpeedMs));
        int whole = (int) Math.floor(carryMb);
        lastCooledMb = whole > 0 ? loop.transfer(whole) : 0;
        carryMb = lastCooledMb < whole ? Math.min(carryMb - lastCooledMb, 1.0) : carryMb - whole;
        double instantW = lastCooledMb * ExternalCooling.JOULES_PER_MB * 20;
        coolingW += 0.1 * (instantW - coolingW);
        if (coolingW < 1) {
            coolingW = 0;
        }
    }

    private void stopCooling() {
        structureAvailable = false;
        lastCooledMb = 0;
        coolingW = 0;
    }

    /** Sends tanks / cooling to clients (goggles) when they changed, at most every {@value #SYNC_INTERVAL_TICKS} ticks. */
    private void syncIfChanged() {
        if (level == null || level.isClientSide) {
            return;
        }
        int hash = java.util.Objects.hash(loop.inputMb(), loop.outputMb(), (int) (coolingW / 100), (int) airSpeedMs, structureAvailable);
        if (hash != lastSyncedHash) {
            lastSyncedHash = hash;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** Fluid handler for a formed radiator port at {@code portPos}: input (Hot Coolant in) or output (Coolant out). */
    public @Nullable IFluidHandler portHandler(BlockPos portPos) {
        if (!isFormed()) {
            return null;
        }
        return switch (portRole(portPos)) {
            case INPUT -> loop.inputHandler();
            case OUTPUT -> loop.outputHandler();
            case NONE -> null;
        };
    }

    public enum PortRole { INPUT, OUTPUT, NONE }

    /** Which of this radiator's ports is at {@code portPos} (works on the client too). */
    public PortRole portRole(BlockPos portPos) {
        if (portPos.equals(StructureOrientation.toWorld(worldPosition, facing(), IEMultiblocks.RADIATOR_INPUT))) {
            return PortRole.INPUT;
        }
        if (portPos.equals(StructureOrientation.toWorld(worldPosition, facing(), IEMultiblocks.RADIATOR_OUTPUT))) {
            return PortRole.OUTPUT;
        }
        return PortRole.NONE;
    }

    // ---------------------------------------------------------------- structure

    @Override
    public void onMemberChanged(BlockPos memberPos) {
        if (level != null && !level.isClientSide && isFormed()) {
            recheck();
        }
    }

    private void recheck() {
        StructureValidator.Result result = MultiblockFormation.validate(level, worldPosition, facing(), IEMultiblocks.RADIATOR);
        switch (result.outcome()) {
            case VALID -> {
                structureAvailable = true;
                syncPortLooks();
            }
            case UNKNOWN -> structureAvailable = false;
            case INVALID -> {
                onUnformed();
                MultiblockFormation.release(level, worldPosition, facing(), IEMultiblocks.RADIATOR);
                resetPortLooks(level, worldPosition, facing());
                Component message = Component.translatable(MSG + "broken");
                for (Player player : level.players()) {
                    if (player.distanceToSqr(worldPosition.getCenter()) <= BROKEN_MESSAGE_RANGE * BROKEN_MESSAGE_RANGE) {
                        player.displayClientMessage(message, true);
                    }
                }
            }
        }
    }

    @Override
    public void onUnformed() {
        stopCooling();
        checks.requestNow();
        if (level != null && !level.isClientSide) {
            invalidatePorts();
        }
        setChanged();
    }

    /**
     * Gives both formed ports the mode that selects their model (see {@link #INPUT_PORT_MODE}). A mode change of a
     * formed member notifies this controller (one extra structure check that finds nothing to change).
     */
    private void syncPortLooks() {
        if (level == null || level.isClientSide) {
            return;
        }
        setPortMode(level, StructureOrientation.toWorld(worldPosition, facing(), IEMultiblocks.RADIATOR_INPUT), null, INPUT_PORT_MODE, true);
        setPortMode(level, StructureOrientation.toWorld(worldPosition, facing(), IEMultiblocks.RADIATOR_OUTPUT), null, OUTPUT_PORT_MODE, true);
    }

    /**
     * After {@link MultiblockFormation#release}: ports still showing a radiator look go back to POWER_OUTPUT, so a port
     * reused in an engine does not start in a coolant mode. Runs once the ports are unformed (no controller notified).
     */
    public static void resetPortLooks(Level level, BlockPos controllerPos, Direction facing) {
        setPortMode(level, StructureOrientation.toWorld(controllerPos, facing, IEMultiblocks.RADIATOR_INPUT), INPUT_PORT_MODE, EnginePortMode.POWER_OUTPUT, false);
        setPortMode(level, StructureOrientation.toWorld(controllerPos, facing, IEMultiblocks.RADIATOR_OUTPUT), OUTPUT_PORT_MODE, EnginePortMode.POWER_OUTPUT, false);
    }

    /** Sets the port's mode to {@code to} if it is a port in the expected formed state (and in mode {@code from}, if given). */
    private static void setPortMode(Level level, BlockPos pos, @Nullable EnginePortMode from, EnginePortMode to, boolean formed) {
        if (!level.isLoaded(pos)) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof EnginePortBlock) || MultiblockFormation.isFormed(state) != formed
                || (formed && !EnginePortBlock.isRadiatorPiece(level, pos, state))) {
            return;
        }
        EnginePortMode mode = state.getValue(EnginePortBlock.MODE);
        if (mode != to && (from == null || mode == from)) {
            level.setBlock(pos, state.setValue(EnginePortBlock.MODE, to), Block.UPDATE_ALL);
        }
    }

    /** Pipes cache port capabilities: forming and unforming must refresh them. */
    private void invalidatePorts() {
        level.invalidateCapabilities(StructureOrientation.toWorld(worldPosition, facing(), IEMultiblocks.RADIATOR_INPUT));
        level.invalidateCapabilities(StructureOrientation.toWorld(worldPosition, facing(), IEMultiblocks.RADIATOR_OUTPUT));
    }

    public void onUse(Player player) {
        if (isFormed()) {
            return; // formed: no message (Create goggles show the status)
        }
        MultiblockFormation.FormResult result = MultiblockFormation.tryForm(level, worldPosition, IEMultiblocks.RADIATOR);
        FormFeedback.highlight(player, level, worldPosition, IEMultiblocks.RADIATOR, result instanceof MultiblockFormation.FormResult.Formed);
        Component message = switch (result) {
            case MultiblockFormation.FormResult.Formed formed -> {
                checks.requestNow();
                structureAvailable = true;
                syncPortLooks();
                invalidatePorts();
                net.alexthecreator.immersive_engines.advancement.IECriteriaTriggers.multiblockFormed(player, IEMultiblocks.RADIATOR.id());
                yield Component.translatable(MSG + "formed");
            }
            case MultiblockFormation.FormResult.AlreadyFormed already -> Component.translatable(MSG + "formed");
            case MultiblockFormation.FormResult.Mismatch m -> Component.translatable(MSG + "mismatch",
                    m.expected().block().getName(), FormFeedback.shown(level, m.pos()).getX(), FormFeedback.shown(level, m.pos()).getY(), FormFeedback.shown(level, m.pos()).getZ(),
                    m.found().getBlock().getName());
            // Radiator members have no orientation; kept for completeness of the sealed switch.
            case MultiblockFormation.FormResult.WrongOrientation w -> Component.translatable(MSG + "mismatch",
                    w.member().block().getName(), FormFeedback.shown(level, w.pos()).getX(), FormFeedback.shown(level, w.pos()).getY(), FormFeedback.shown(level, w.pos()).getZ(),
                    w.member().block().getName());
            case MultiblockFormation.FormResult.Unloaded u -> Component.translatable(MSG + "unloaded",
                    FormFeedback.shown(level, u.pos()).getX(), FormFeedback.shown(level, u.pos()).getY(), FormFeedback.shown(level, u.pos()).getZ());
            case MultiblockFormation.FormResult.MemberInUse u -> Component.translatable(MSG + "in_use",
                    FormFeedback.shown(level, u.pos()).getX(), FormFeedback.shown(level, u.pos()).getY(), FormFeedback.shown(level, u.pos()).getZ(),
                    FormFeedback.shown(level, u.otherController()).getX(), FormFeedback.shown(level, u.otherController()).getY(), FormFeedback.shown(level, u.otherController()).getZ());
        };
        player.displayClientMessage(message, false);
    }

    // ---------------------------------------------------------------- goggles / analyzer

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        GoggleLines.title(tooltip, getBlockState().getBlock().getName());
        if (!isFormed()) {
            GoggleLines.line(tooltip, 1, Component.translatable(GoggleLines.KEY + "radiator.not_formed"), ChatFormatting.GRAY);
            return true;
        }
        if (!structureAvailable) {
            GoggleLines.line(tooltip, 1, Component.translatable(GoggleLines.KEY + "radiator.unavailable"), ChatFormatting.GOLD);
        }
        addCoolingLines(tooltip);
        addTankLine(tooltip, PortRole.INPUT);
        addTankLine(tooltip, PortRole.OUTPUT);
        return true;
    }

    void addCoolingLines(List<Component> tooltip) {
        GoggleLines.line(tooltip, 1, Component.translatable(GoggleLines.KEY + "radiator.cooling", kw(coolingW), kw(capacityW())),
                coolingW > 0 ? ChatFormatting.AQUA : ChatFormatting.GRAY);
        if (airSpeedMs >= 1) {
            GoggleLines.line(tooltip, 1, Component.translatable(GoggleLines.KEY + "radiator.airflow",
                    String.format(Locale.ROOT, "%.0f", airSpeedMs), String.format(Locale.ROOT, "%.1f", ExternalCooling.airflowFactor(airSpeedMs))),
                    ChatFormatting.GRAY);
        }
    }

    void addTankLine(List<Component> tooltip, PortRole role) {
        boolean input = role == PortRole.INPUT;
        GoggleLines.line(tooltip, 1, Component.translatable(GoggleLines.KEY + (input ? "radiator.hot" : "radiator.cold"),
                input ? loop.inputMb() : loop.outputMb(), CAPACITY_MB), input ? ChatFormatting.GOLD : ChatFormatting.AQUA);
    }

    private static String kw(double watts) {
        return String.format(Locale.ROOT, "%.1f", watts / 1000.0);
    }

    @Override
    public void addAnalyzerLines(List<Component> lines) {
        lines.add(Component.translatable(MSG + "analyzer.tanks", loop.inputMb(), loop.outputMb(), CAPACITY_MB).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(MSG + "analyzer.cooling", kw(coolingW), kw(capacityW())).withStyle(ChatFormatting.GRAY));
    }

    // ---------------------------------------------------------------- persistence / sync

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Coolant", loop.save(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Coolant")) {
            loop.load(tag.getCompound("Coolant"), registries);
        }
        if (tag.contains("CoolingW")) { // client sync only
            coolingW = tag.getDouble("CoolingW");
            airSpeedMs = tag.getDouble("AirSpeed");
            structureAvailable = tag.getBoolean("Available");
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.put("Coolant", loop.save(registries));
        tag.putDouble("CoolingW", coolingW);
        tag.putDouble("AirSpeed", airSpeedMs);
        tag.putBoolean("Available", structureAvailable);
        return tag;
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
