package net.alexthecreator.immersive_engines.block.entity;

import net.alexthecreator.immersive_engines.api.drivetrain.AnalyzerInfoProvider;
import net.alexthecreator.immersive_engines.api.drivetrain.DrivetrainMemberHost;
import net.alexthecreator.immersive_engines.api.drivetrain.DrivetrainNode;
import net.alexthecreator.immersive_engines.api.drivetrain.NetworkStatus;
import net.alexthecreator.immersive_engines.api.drivetrain.RotatingMember;
import net.alexthecreator.immersive_engines.api.multiblock.RelativeFacing;
import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.custom.GearboxControllerBlock;
import net.alexthecreator.immersive_engines.simulation.gearbox.*;
import net.alexthecreator.immersive_engines.menu.GearboxMenu;
import net.alexthecreator.immersive_engines.multiblock.*;
import net.alexthecreator.immersive_engines.simulation.drivetrain.*;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import net.alexthecreator.immersive_engines.advancement.IECriteriaTriggers;

/**
 * Block entity of both gearbox controllers. Separate concerns:
 * <ul>
 *   <li>structure lifecycle ({@link MultiblockController}, same framework as engines; Andesite Casings become
 *       Multiblock Parts while formed);</li>
 *   <li>ratio choice ({@link RatioControl}: compound selector or CVT, chosen by {@link GearboxKind});</li>
 *   <li>drivetrain: input and output are <b>two separate networks</b>. The controller is the input-side member (gear
 *       inertia, spin loss and the clutch reaction r·τ); the output port is the output-side member (it receives τ).
 *       τ comes from the built-in centrifugal clutch with freewheel ({@link GearboxMath#couplingTorqueOutNm}), computed
 *       once per tick before the networks are stepped. A ratio change therefore never rebuilds a network.</li>
 * </ul>
 * Server-authoritative: the target RPM is set through the menu (validated, clamped) or a computer.
 */
public class GearboxControllerBlockEntity extends BlockEntity implements MultiblockController, MenuProvider,
        DrivetrainMemberHost, AnalyzerInfoProvider {
    private static final String MSG = "message." + ImmersiveEngines.MOD_ID + ".gearbox.";
    public static final String MSG_FORMED = MSG + "formed";
    public static final String MSG_ALREADY_FORMED = MSG + "already_formed";
    public static final String MSG_STATUS_UNAVAILABLE = MSG + "status_unavailable";
    public static final String MSG_MISMATCH = MSG + "mismatch";
    public static final String MSG_UNLOADED = MSG + "unloaded";
    public static final String MSG_IN_USE = MSG + "in_use";
    public static final String MSG_BROKEN = MSG + "broken";
    public static final String ANALYZER = MSG + "analyzer.";
    public static final String GUI_TITLE_PREFIX = "container." + ImmersiveEngines.MOD_ID + ".";

    public static final int DEFAULT_TARGET_RPM = 1000;
    /** Gear train inertia seen at the input shaft. */
    public static final double INERTIA_KG_M2 = 0.05;
    /** Output shaft and clutch drum inertia. */
    public static final double OUTPUT_INERTIA_KG_M2 = 0.02;
    /**
     * Output shaft bearing drag, N·m (+ {@link #OUTPUT_DRAG_NM_PER_KRPM} per 1000 RPM). Without it an output with
     * nothing attached kept its last speed forever once the clutch freewheeled (the shown speed never went down).
     * With only the drum, 3000 RPM coasts to rest in ≈ 9 s.
     */
    public static final double OUTPUT_DRAG_NM = 0.5;
    public static final double OUTPUT_DRAG_NM_PER_KRPM = 0.1;
    private static final double TICK_SECONDS = 0.05;
    private static final double BROKEN_MESSAGE_RANGE = 16.0;

    private final GearboxKind kind;
    private final RatioControl ratioControl;
    private int targetRpm = DEFAULT_TARGET_RPM;
    /** Input shaft speed (the hub member's own speed), RPM. */
    private double inputRpm;
    /** Output shaft speed (the output port member), RPM. */
    private double outputRpm;
    private final ClutchCoupling clutch = new ClutchCoupling();
    private boolean structureAvailable;
    private final StructureCheckSchedule checks = new StructureCheckSchedule();

    public GearboxControllerBlockEntity(BlockPos pos, BlockState state) {
        super(IEBlockEntities.GEARBOX_CONTROLLER.get(), pos, state);
        this.kind = state.getBlock() instanceof GearboxControllerBlock block ? block.kind() : GearboxKind.MECHANICAL;
        this.ratioControl = kind.newRatioControl();
    }

    public GearboxKind kind() {
        return kind;
    }

    public MultiblockDefinition definition() {
        return kind == GearboxKind.MECHANICAL ? IEMultiblocks.MECHANICAL_GEARBOX : IEMultiblocks.ADVANCED_GEARBOX;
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

    public BlockPos inputPos() {
        return StructureOrientation.toWorld(worldPosition, facing(), IEMultiblocks.gearboxInput(kind));
    }

    public BlockPos outputPos() {
        return StructureOrientation.toWorld(worldPosition, facing(), IEMultiblocks.gearboxOutput(kind));
    }

    public Direction inputSide() {
        return RelativeFacing.LEFT.resolve(facing());
    }

    public Direction outputSide() {
        return RelativeFacing.RIGHT.resolve(facing());
    }

    /** Output speed / input speed. */
    public double ratio() {
        return ratioControl.ratio();
    }

    public RatioControl ratioControl() {
        return ratioControl;
    }

    public int targetRpm() {
        return targetRpm;
    }

    public double inputRpm() {
        return inputRpm;
    }

    public double outputRpm() {
        return outputRpm;
    }

    public double clutchTorqueOutNm() {
        return clutch.torqueOutNm();
    }

    /** OPEN = nothing transmitted (below engagement speed, or the output overruns: freewheel). */
    public ClutchCoupling.State clutchState() {
        return clutch.state(inputRpm, outputRpm);
    }

    /** Gear spin loss plus clutch slip loss, W. */
    public double lossW() {
        double spin = GearboxMath.lossTorqueNm(ratioControl.meshingStages(), inputRpm) * inputRpm * Math.PI / 30.0;
        return spin + clutch.slipLossW(inputRpm, outputRpm);
    }

    /** Server-side: sets the target output speed (clamped to 0..{@link GearboxMath#MAX_TARGET_RPM}). */
    public void setTargetRpm(int rpm) {
        int clamped = GearboxMath.clampTarget(rpm);
        if (clamped != targetRpm) {
            targetRpm = clamped;
            setChanged();
        }
    }

    /** The clutch mode: STANDARD for fast engines, HEAVY_DUTY for slow high-torque ones. */
    public ClutchMode clutchMode() {
        return clutch.mode();
    }

    /** Server-side: switches to the next clutch mode (GUI button). */
    public void cycleClutchMode() {
        clutch.setMode(clutch.mode().next());
        setChanged();
    }

    /** True when the target cannot be reached with the available ratios (the range end is used). */
    public boolean isTargetOutOfRange() {
        if (inputRpm < GearboxMath.MIN_INPUT_RPM || targetRpm <= 0) {
            return false;
        }
        double desired = targetRpm / inputRpm;
        double min = kind == GearboxKind.MECHANICAL ? GearboxMath.COMPOUND_RATIOS.get(0).ratio() : GearboxMath.CVT_MIN_RATIO;
        double max = kind == GearboxKind.MECHANICAL
                ? GearboxMath.COMPOUND_RATIOS.get(GearboxMath.COMPOUND_RATIOS.size() - 1).ratio() : GearboxMath.CVT_MAX_RATIO;
        return desired < min * 0.98 || desired > max * 1.02;
    }

    // ---------------------------------------------------------------- server tick

    public void serverTick() {
        if (!isFormed()) {
            structureAvailable = false;
            return;
        }
        if (checks.tick(structureAvailable)) {
            recheck();
            if (!isFormed()) {
                return;
            }
        }
        if (!structureAvailable || !(level instanceof ServerLevel serverLevel)) {
            return; // not touched: its network freezes instead of running with a missing gearbox
        }
        HighSpeedNetworkManager manager = HighSpeedNetworkManager.get(serverLevel);
        if (ratioControl.tick(inputRpm, outputRpm, clutch.torqueOutNm(), manager.powerDemandAt(worldPosition), targetRpm, clutch.mode())) {
            setChanged(); // the clutch takes up the new ratio; no network rebuild
        }
        updateClutch(manager);
        BlockPos output = outputPos();
        manager.touch(worldPosition, new DrivetrainNode(worldPosition, 0));
        manager.touch(output, new DrivetrainNode(output, 0));
    }

    /** Clutch torque for this tick (see {@link ClutchCoupling}). */
    private void updateClutch(HighSpeedNetworkManager manager) {
        double jIn = manager.effectiveInertiaAt(worldPosition, INERTIA_KG_M2);
        double jOut = manager.effectiveInertiaAt(outputPos(), OUTPUT_INERTIA_KG_M2);
        clutch.update(ratio(), inputRpm, outputRpm, jIn, jOut, TICK_SECONDS, GearboxMath.guardRpm(kind, targetRpm));
    }

    // ---------------------------------------------------------------- drivetrain members

    /** Input side: gear inertia, spin loss and the clutch reaction (ratio × clutch torque). */

    private final RotatingMember drivetrainMember = new RotatingMember() {
        @Override
        public double inertiaKgM2() {
            return INERTIA_KG_M2;
        }

        @Override
        public double rpm() {
            return inputRpm;
        }

        @Override
        public boolean isAtRest() {
            return inputRpm == 0 && clutch.torqueOutNm() == 0;
        }

        @Override
        public void beginStep() {
        }

        @Override
        public double driveTorqueNm(double rpm) {
            return 0;
        }

        @Override
        public double resistTorqueNm(double rpm) {
            return rpm > 0 ? GearboxMath.lossTorqueNm(ratioControl.meshingStages(), rpm) + clutch.torqueInNm() : 0;
        }

        @Override
        public void afterSubstep(double rpmAfter, double dtSeconds, double shaftTorqueNm) {
        }

        @Override
        public void endStep(double rpm) {
            inputRpm = rpm < 0.5 && rpm <= inputRpm ? 0 : rpm; // snap to rest only while slowing down
        }

        @Override
        public void onFrozen(NetworkStatus reason) {
        }
    };

    /** Output side (member at the output port): driven by the clutch torque. */
    private final RotatingMember outputMember = new RotatingMember() {
        @Override
        public double inertiaKgM2() {
            return OUTPUT_INERTIA_KG_M2;
        }

        @Override
        public double rpm() {
            return outputRpm;
        }

        @Override
        public boolean isAtRest() {
            return outputRpm == 0 && clutch.torqueOutNm() == 0;
        }

        @Override
        public void beginStep() {
        }

        @Override
        public double driveTorqueNm(double rpm) {
            return clutch.torqueOutNm();
        }

        @Override
        public double maxDrivenRpm() {
            double drive = ratio() * inputRpm;
            return clutch.isSeized() ? drive : Math.min(drive, GearboxMath.guardRpm(kind, targetRpm));
        }

        @Override
        public double resistTorqueNm(double rpm) {
            return rpm > 0 ? OUTPUT_DRAG_NM + OUTPUT_DRAG_NM_PER_KRPM * rpm / 1000.0 : 0;
        }

        @Override
        public void afterSubstep(double rpmAfter, double dtSeconds, double shaftTorqueNm) {
        }

        @Override
        public void endStep(double rpm) {
            outputRpm = rpm < 0.5 && rpm <= outputRpm ? 0 : rpm; // snap to rest only while slowing down
        }
    };

    private final DrivetrainMemberHost outputHost = () -> outputMember;

    /** Host of the output-side member; resolved by the topology view at the output port position. */
    public DrivetrainMemberHost outputHost() {
        return outputHost;
    }

    @Override
    public RotatingMember drivetrainMember() {
        return drivetrainMember;
    }

    @Override
    public void afterDrivetrainStep() {
        setChanged();
    }

    // ---------------------------------------------------------------- structure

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
            case UNKNOWN -> structureAvailable = false;
            case INVALID -> {
                onUnformed();
                MultiblockFormation.release(level, worldPosition, facing(), definition());
                Component message = Component.translatable(MSG_BROKEN);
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
        structureAvailable = false;
        checks.requestNow();
        inputRpm = 0;
        outputRpm = 0;
        clutch.reset(0, 0);
        if (level instanceof ServerLevel serverLevel) {
            HighSpeedNetworkManager manager = HighSpeedNetworkManager.get(serverLevel);
            manager.invalidate(worldPosition);
            manager.invalidate(outputPos());
        }
        setChanged();
    }

    public void onUse(Player player) {
        MultiblockFormation.FormResult result = MultiblockFormation.tryForm(level, worldPosition, definition());
        FormFeedback.highlight(player, level, worldPosition, definition(), result instanceof MultiblockFormation.FormResult.Formed);
        Component message = switch (result) {
            case MultiblockFormation.FormResult.Formed formed -> {
                checks.requestNow();
                structureAvailable = true;
                IECriteriaTriggers.multiblockFormed(player, definition().id());
                if (level instanceof ServerLevel serverLevel) {
                    HighSpeedNetworkManager.get(serverLevel).invalidate(worldPosition);
                }
                yield Component.translatable(MSG_FORMED);
            }
            case MultiblockFormation.FormResult.AlreadyFormed already ->
                    Component.translatable(structureAvailable ? MSG_ALREADY_FORMED : MSG_STATUS_UNAVAILABLE);
            case MultiblockFormation.FormResult.Mismatch m -> Component.translatable(MSG_MISMATCH,
                    m.expected().block().getName(), FormFeedback.shown(level, m.pos()).getX(), FormFeedback.shown(level, m.pos()).getY(), FormFeedback.shown(level, m.pos()).getZ(),
                    m.found().getBlock().getName());
            // Gearbox casings have no orientation; kept for completeness of the sealed switch.
            case MultiblockFormation.FormResult.WrongOrientation w -> Component.translatable(MSG_MISMATCH,
                    w.member().block().getName(), FormFeedback.shown(level, w.pos()).getX(), FormFeedback.shown(level, w.pos()).getY(), FormFeedback.shown(level, w.pos()).getZ(),
                    w.member().block().getName());
            case MultiblockFormation.FormResult.Unloaded u -> Component.translatable(MSG_UNLOADED,
                    FormFeedback.shown(level, u.pos()).getX(), FormFeedback.shown(level, u.pos()).getY(), FormFeedback.shown(level, u.pos()).getZ());
            case MultiblockFormation.FormResult.MemberInUse u -> Component.translatable(MSG_IN_USE,
                    FormFeedback.shown(level, u.pos()).getX(), FormFeedback.shown(level, u.pos()).getY(), FormFeedback.shown(level, u.pos()).getZ(),
                    FormFeedback.shown(level, u.otherController()).getX(), FormFeedback.shown(level, u.otherController()).getY(), FormFeedback.shown(level, u.otherController()).getZ());
        };
        player.displayClientMessage(message, false);
    }

    // ---------------------------------------------------------------- analyzer

    @Override
    public void addAnalyzerLines(List<Component> lines) {
        lines.add(Component.translatable(ANALYZER + "ratio", value(fmtRatio(ratio())), value(stagesText()))
                .withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(ANALYZER + "speeds", value(targetRpm), value(Math.round(inputRpm)), value(Math.round(outputRpm())))
                .withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(ANALYZER + "clutch", Component.translatable(ANALYZER + "clutch." + clutchState().name().toLowerCase(Locale.ROOT)),
                value(Math.round(clutch.torqueInNm()))).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(ANALYZER + "clutch_mode", Component.translatable(ANALYZER + "clutch_mode." + clutch.mode().name().toLowerCase(Locale.ROOT)))
                .withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(ANALYZER + "clutch_heat", value(Math.round(clutch.heatFraction() * 100)))
                .withStyle(clutch.isSeized() ? ChatFormatting.RED : clutch.heatFraction() > 0.7 ? ChatFormatting.GOLD : ChatFormatting.GRAY));
        if (clutch.isSeized()) {
            lines.add(Component.translatable(ANALYZER + "clutch_seized").withStyle(ChatFormatting.RED));
        }
        lines.add(Component.translatable(ANALYZER + "loss", value(String.format(Locale.ROOT, "%.2f", lossW() / 1000.0)))
                .withStyle(ChatFormatting.GRAY));
        if (isTargetOutOfRange()) {
            lines.add(Component.translatable(ANALYZER + "out_of_range").withStyle(ChatFormatting.YELLOW));
        }
    }

    private static Component value(Object value) {
        return Component.literal(String.valueOf(value)).withStyle(ChatFormatting.AQUA);
    }

    public static String fmtRatio(double ratio) {
        return String.format(Locale.ROOT, "×%.3f", ratio);
    }

    /** "24:36 + direct" for the mechanical gearbox, "variable" for the CVT. */
    public String stagesText() {
        if (ratioControl instanceof CompoundGearSelector selector) {
            GearboxMath.CompoundRatio r = selector.current();
            return r.first().label() + " + " + r.second().label();
        }
        return "CVT";
    }

    // ---------------------------------------------------------------- GUI

    @Override
    public Component getDisplayName() {
        return Component.translatable(GUI_TITLE_PREFIX + (kind == GearboxKind.MECHANICAL ? "mechanical_gearbox" : "advanced_gearbox"));
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new GearboxMenu(containerId, playerInventory, this, menuData);
    }

    private final ContainerData menuData = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case GearboxMenu.DATA_TARGET -> targetRpm;
                case GearboxMenu.DATA_INPUT_RPM -> clampShort(inputRpm);
                case GearboxMenu.DATA_OUTPUT_RPM -> clampShort(outputRpm());
                case GearboxMenu.DATA_RATIO_MILLI -> clampShort(ratio() * 1000);
                case GearboxMenu.DATA_STAGE1 -> ratioControl instanceof CompoundGearSelector s ? s.current().stage1() : -1;
                case GearboxMenu.DATA_STAGE2 -> ratioControl instanceof CompoundGearSelector s ? s.current().stage2() : -1;
                case GearboxMenu.DATA_LOSS_W -> clampShort(lossW());
                case GearboxMenu.DATA_CLUTCH -> clutchState().ordinal();
                case GearboxMenu.DATA_FLAGS -> (isFormed() ? 1 : 0) | (structureAvailable ? 2 : 0)
                        | (kind == GearboxKind.ADVANCED ? 4 : 0) | (isTargetOutOfRange() ? 8 : 0)
                        | (clutch.mode() == ClutchMode.HEAVY_DUTY ? 16 : 0);
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return GearboxMenu.DATA_COUNT;
        }
    };

    private static int clampShort(double value) {
        return (int) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, Math.round(value)));
    }

    // ---------------------------------------------------------------- persistence

    private static ClutchMode parseClutchMode(String name) {
        try {
            return ClutchMode.valueOf(name);
        } catch (IllegalArgumentException e) {
            return ClutchMode.STANDARD;
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("TargetRpm", targetRpm);
        tag.putString("ClutchMode", clutch.mode().name());
        tag.putDouble("RatioState", ratioControl.saveState());
        tag.putDouble("InputRpm", inputRpm);
        tag.putDouble("OutputRpm", outputRpm);
        tag.putDouble("ClutchHeat", clutch.heatJ());
        tag.putBoolean("ClutchSeized", clutch.isSeized());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("TargetRpm")) {
            targetRpm = GearboxMath.clampTarget(tag.getInt("TargetRpm"));
        }
        if (tag.contains("RatioState")) {
            ratioControl.loadState(tag.getDouble("RatioState"));
        }
        inputRpm = Math.max(0, tag.getDouble("InputRpm"));
        outputRpm = Math.max(0, tag.getDouble("OutputRpm"));
        clutch.setMode(tag.contains("ClutchMode") ? parseClutchMode(tag.getString("ClutchMode"))
                : ClutchMode.STANDARD);
        clutch.reset(inputRpm, outputRpm);
        clutch.restoreHeat(tag.getDouble("ClutchHeat"), tag.getBoolean("ClutchSeized"));
    }
}
