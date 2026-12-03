package net.alexthecreator.create_aeronautics_immersive_engines.block.entity;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.GearboxControllerBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.gearbox.*;
import net.alexthecreator.create_aeronautics_immersive_engines.menu.GearboxMenu;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.*;
import net.alexthecreator.create_aeronautics_immersive_engines.network.*;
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

/**
 * Block entity of both gearbox controllers. Separate concerns:
 * <ul>
 *   <li>structure lifecycle ({@link MultiblockController}, same framework as engines);</li>
 *   <li>ratio choice ({@link RatioControl}: compound selector or CVT, chosen by {@link GearboxKind});</li>
 *   <li>drivetrain: the controller is a hub node rigidly linked to the input and output connections (see
 *       {@code LevelTopologyView}); the ratio is the speed factor of the output port. The hub is a
 *       {@link RotatingMember} at <i>input</i> speed carrying the gearbox inertia and its spin loss
 *       ({@link GearboxMath#lossTorqueNm}).</li>
 * </ul>
 * A ratio change invalidates the drivetrain at the controller; the rebuilt network starts at the momentum-conserving
 * common speed (like a synchroniser), so a shift costs a little kinetic energy, never creates any.
 * Server-authoritative: the target RPM is set through the menu (validated, clamped) or a computer.
 */
public class GearboxControllerBlockEntity extends BlockEntity implements MultiblockController, MenuProvider,
        DrivetrainMemberHost, AnalyzerInfoProvider {
    private static final String MSG = "message." + CreateAeronauticsImmersiveEngines.MOD_ID + ".gearbox.";
    public static final String MSG_FORMED = MSG + "formed";
    public static final String MSG_ALREADY_FORMED = MSG + "already_formed";
    public static final String MSG_STATUS_UNAVAILABLE = MSG + "status_unavailable";
    public static final String MSG_MISMATCH = MSG + "mismatch";
    public static final String MSG_UNLOADED = MSG + "unloaded";
    public static final String MSG_IN_USE = MSG + "in_use";
    public static final String MSG_BROKEN = MSG + "broken";
    public static final String ANALYZER = MSG + "analyzer.";
    public static final String GUI_TITLE_PREFIX = "container." + CreateAeronauticsImmersiveEngines.MOD_ID + ".";

    public static final int DEFAULT_TARGET_RPM = 1000;
    /** Gear train inertia seen at the input shaft. */
    public static final double INERTIA_KG_M2 = 0.05;
    public static final double SAFE_RPM = 10_000;
    private static final double BROKEN_MESSAGE_RANGE = 16.0;

    private final GearboxKind kind;
    private final RatioControl ratioControl;
    private int targetRpm = DEFAULT_TARGET_RPM;
    /** Input shaft speed (the hub member's own speed), RPM. */
    private double inputRpm;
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
        return MultiblockMember.RelativeFacing.LEFT.resolve(facing());
    }

    public Direction outputSide() {
        return MultiblockMember.RelativeFacing.RIGHT.resolve(facing());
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
        return inputRpm * ratio();
    }

    public double lossW() {
        return GearboxMath.lossTorqueNm(ratioControl.meshingStages(), inputRpm) * inputRpm * Math.PI / 30.0;
    }

    /** Server-side: sets the target output speed (clamped to 0..{@link GearboxMath#MAX_TARGET_RPM}). */
    public void setTargetRpm(int rpm) {
        int clamped = GearboxMath.clampTarget(rpm);
        if (clamped != targetRpm) {
            targetRpm = clamped;
            setChanged();
        }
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
        if (ratioControl.tick(inputRpm, targetRpm)) {
            manager.invalidate(worldPosition);
            setChanged();
        }
        manager.touch(worldPosition, new NetworkTopology.NodeKey(worldPosition, 0));
    }

    // ---------------------------------------------------------------- drivetrain member (input side)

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
            return inputRpm == 0;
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
            return GearboxMath.lossTorqueNm(ratioControl.meshingStages(), rpm);
        }

        @Override
        public void afterSubstep(double rpmAfter, double dtSeconds, double shaftTorqueNm) {
        }

        @Override
        public void endStep(double rpm) {
            inputRpm = rpm < 0.5 ? 0 : rpm;
        }

        @Override
        public void onFrozen(HighSpeedNetwork.Status reason) {
        }
    };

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
        if (level instanceof ServerLevel serverLevel) {
            HighSpeedNetworkManager.get(serverLevel).invalidate(worldPosition);
        }
        setChanged();
    }

    public void onUse(Player player) {
        MultiblockFormation.FormResult result = MultiblockFormation.tryForm(level, worldPosition, definition());
        Component message = switch (result) {
            case MultiblockFormation.FormResult.Formed formed -> {
                checks.requestNow();
                structureAvailable = true;
                if (level instanceof ServerLevel serverLevel) {
                    HighSpeedNetworkManager.get(serverLevel).invalidate(worldPosition);
                }
                yield Component.translatable(MSG_FORMED);
            }
            case MultiblockFormation.FormResult.AlreadyFormed already ->
                    Component.translatable(structureAvailable ? MSG_ALREADY_FORMED : MSG_STATUS_UNAVAILABLE);
            case MultiblockFormation.FormResult.Mismatch m -> Component.translatable(MSG_MISMATCH,
                    m.expected().block().get().getName(), m.pos().getX(), m.pos().getY(), m.pos().getZ(),
                    m.found().getBlock().getName());
            // Gearbox casings have no orientation; kept for completeness of the sealed switch.
            case MultiblockFormation.FormResult.WrongOrientation w -> Component.translatable(MSG_MISMATCH,
                    w.member().block().get().getName(), w.pos().getX(), w.pos().getY(), w.pos().getZ(),
                    w.member().block().get().getName());
            case MultiblockFormation.FormResult.Unloaded u -> Component.translatable(MSG_UNLOADED,
                    u.pos().getX(), u.pos().getY(), u.pos().getZ());
            case MultiblockFormation.FormResult.MemberInUse u -> Component.translatable(MSG_IN_USE,
                    u.pos().getX(), u.pos().getY(), u.pos().getZ(),
                    u.otherController().getX(), u.otherController().getY(), u.otherController().getZ());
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
                case GearboxMenu.DATA_FLAGS -> (isFormed() ? 1 : 0) | (structureAvailable ? 2 : 0)
                        | (kind == GearboxKind.ADVANCED ? 4 : 0) | (isTargetOutOfRange() ? 8 : 0);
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

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("TargetRpm", targetRpm);
        tag.putDouble("RatioState", ratioControl.saveState());
        tag.putDouble("InputRpm", inputRpm);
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
    }
}
