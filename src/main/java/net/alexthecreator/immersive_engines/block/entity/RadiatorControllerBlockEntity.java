package net.alexthecreator.immersive_engines.block.entity;

import net.alexthecreator.immersive_engines.ImmersiveEngines;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Radiator Controller block entity (Prerelease6): owns the Radiator's two tanks ({@link CoolantLoop}: Hot Coolant in →
 * Coolant out) and cools up to {@link ExternalCooling#RADIATOR_W} of hot coolant back every tick while the structure is
 * formed and complete. The input port (left) takes Hot Coolant, the output port (right) gives Coolant.
 */
public class RadiatorControllerBlockEntity extends BlockEntity implements MultiblockController, AnalyzerInfoProvider {
    private static final String MSG = "message." + ImmersiveEngines.MOD_ID + ".radiator.";
    private static final double BROKEN_MESSAGE_RANGE = 16.0;
    public static final int CAPACITY_MB = 2000;

    private final CoolantLoop loop = new CoolantLoop(CAPACITY_MB, IEFluids.HOT_COOLANT, IEFluids.COOLANT, this::setChanged);
    private final StructureCheckSchedule checks = new StructureCheckSchedule();
    private boolean structureAvailable;
    private double carryMb;
    private int lastCooledMb;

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

    public void serverTick() {
        if (!isFormed()) {
            structureAvailable = false;
            lastCooledMb = 0;
            return;
        }
        if (checks.tick(structureAvailable)) {
            recheck();
            if (!isFormed()) {
                return;
            }
        }
        if (!structureAvailable) {
            lastCooledMb = 0;
            return;
        }
        carryMb += ExternalCooling.radiatorMbPerTick();
        int whole = (int) Math.floor(carryMb);
        lastCooledMb = whole > 0 ? loop.transfer(whole) : 0;
        carryMb = lastCooledMb < whole ? Math.min(carryMb - lastCooledMb, 1.0) : carryMb - whole;
    }

    /** Fluid handler for a formed radiator port at {@code portPos}: input (Hot Coolant in) or output (Coolant out). */
    public @Nullable IFluidHandler portHandler(BlockPos portPos) {
        if (!isFormed()) {
            return null;
        }
        if (portPos.equals(StructureOrientation.toWorld(worldPosition, facing(), IEMultiblocks.RADIATOR_INPUT))) {
            return loop.inputHandler();
        }
        if (portPos.equals(StructureOrientation.toWorld(worldPosition, facing(), IEMultiblocks.RADIATOR_OUTPUT))) {
            return loop.outputHandler();
        }
        return null;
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
            case VALID -> structureAvailable = true;
            case UNKNOWN -> structureAvailable = false;
            case INVALID -> {
                onUnformed();
                MultiblockFormation.release(level, worldPosition, facing(), IEMultiblocks.RADIATOR);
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
        structureAvailable = false;
        lastCooledMb = 0;
        checks.requestNow();
        if (level != null && !level.isClientSide) {
            invalidatePorts();
        }
        setChanged();
    }

    /** Pipes cache port capabilities: forming and unforming must refresh them. */
    private void invalidatePorts() {
        level.invalidateCapabilities(StructureOrientation.toWorld(worldPosition, facing(), IEMultiblocks.RADIATOR_INPUT));
        level.invalidateCapabilities(StructureOrientation.toWorld(worldPosition, facing(), IEMultiblocks.RADIATOR_OUTPUT));
    }

    public void onUse(Player player) {
        if (isFormed()) {
            player.displayClientMessage(Component.translatable(MSG + (structureAvailable ? "status" : "status_unavailable"),
                    loop.inputMb(), loop.outputMb(), CAPACITY_MB), false);
            return;
        }
        MultiblockFormation.FormResult result = MultiblockFormation.tryForm(level, worldPosition, IEMultiblocks.RADIATOR);
        FormFeedback.highlight(player, level, worldPosition, IEMultiblocks.RADIATOR, result instanceof MultiblockFormation.FormResult.Formed);
        Component message = switch (result) {
            case MultiblockFormation.FormResult.Formed formed -> {
                checks.requestNow();
                structureAvailable = true;
                invalidatePorts();
                net.alexthecreator.immersive_engines.advancement.IECriteriaTriggers.multiblockFormed(player, IEMultiblocks.RADIATOR.id());
                yield Component.translatable(MSG + "formed");
            }
            case MultiblockFormation.FormResult.AlreadyFormed already -> Component.translatable(MSG + "formed");
            case MultiblockFormation.FormResult.Mismatch m -> Component.translatable(MSG + "mismatch",
                    m.expected().block().get().getName(), FormFeedback.shown(level, m.pos()).getX(), FormFeedback.shown(level, m.pos()).getY(), FormFeedback.shown(level, m.pos()).getZ(),
                    m.found().getBlock().getName());
            // Radiator members have no orientation; kept for completeness of the sealed switch.
            case MultiblockFormation.FormResult.WrongOrientation w -> Component.translatable(MSG + "mismatch",
                    w.member().block().get().getName(), FormFeedback.shown(level, w.pos()).getX(), FormFeedback.shown(level, w.pos()).getY(), FormFeedback.shown(level, w.pos()).getZ(),
                    w.member().block().get().getName());
            case MultiblockFormation.FormResult.Unloaded u -> Component.translatable(MSG + "unloaded",
                    FormFeedback.shown(level, u.pos()).getX(), FormFeedback.shown(level, u.pos()).getY(), FormFeedback.shown(level, u.pos()).getZ());
            case MultiblockFormation.FormResult.MemberInUse u -> Component.translatable(MSG + "in_use",
                    FormFeedback.shown(level, u.pos()).getX(), FormFeedback.shown(level, u.pos()).getY(), FormFeedback.shown(level, u.pos()).getZ(),
                    FormFeedback.shown(level, u.otherController()).getX(), FormFeedback.shown(level, u.otherController()).getY(), FormFeedback.shown(level, u.otherController()).getZ());
        };
        player.displayClientMessage(message, false);
    }

    // ---------------------------------------------------------------- analyzer

    @Override
    public void addAnalyzerLines(List<Component> lines) {
        lines.add(Component.translatable(MSG + "analyzer.tanks", loop.inputMb(), loop.outputMb(), CAPACITY_MB).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(MSG + "analyzer.cooling",
                String.format(java.util.Locale.ROOT, "%.1f", lastCooledMb * ExternalCooling.JOULES_PER_MB * 20 / 1000.0),
                String.format(java.util.Locale.ROOT, "%.0f", ExternalCooling.RADIATOR_W / 1000.0)).withStyle(ChatFormatting.GRAY));
    }

    // ---------------------------------------------------------------- persistence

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
    }
}
