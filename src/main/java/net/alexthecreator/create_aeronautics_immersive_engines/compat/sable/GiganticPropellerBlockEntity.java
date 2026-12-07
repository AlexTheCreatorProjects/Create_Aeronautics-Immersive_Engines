package net.alexthecreator.create_aeronautics_immersive_engines.compat.sable;

import net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.DisplayedSpeed;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.block.propeller.BlockEntityPropeller;
import dev.ryanhcode.sable.api.block.propeller.BlockEntitySubLevelPropellerActor;
import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.FacingBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.IEBlockEntities;
import net.alexthecreator.create_aeronautics_immersive_engines.compat.sable.HighSpeedLargePropellerBlockEntity.ThrustDirection;
import net.alexthecreator.create_aeronautics_immersive_engines.item.custom.GiganticRotorItem;
import net.alexthecreator.create_aeronautics_immersive_engines.menu.GiganticPropellerMenu;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.IEMultiblocks;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.MultiblockController;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.FormFeedback;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.MultiblockFormation;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.StructureCheckSchedule;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.StructureValidator;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.AnalyzerInfoProvider;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.DrivetrainMemberHost;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.HighSpeedNetworkManager;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.NetworkTopology;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.RotatingMember;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.engine.EngineUnits;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.propeller.GiganticRotor;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.propeller.PropellerMath;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.propeller.PropellerRotor;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.propeller.PropellerSpec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Clearable;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * Gigantic Propeller controller: a load on the IE-RPM network ({@link PropellerRotor}) whose type is the mounted
 * rotor ({@link GiganticRotor}, numbers in {@link PropellerSpec#giganticRotor}), and a Sable propeller actor exactly
 * like {@link HighSpeedLargePropellerBlockEntity} (same sign convention, server-side force only, at this block's
 * centre on the rotor axis).
 *
 * <ul>
 *   <li><b>Rotor slot</b> (GUI): one {@link GiganticRotorItem}. It can only be changed while the input shaft is
 *       stopped. Blade fatigue is stored as the item's damage, so it stays with the rotor; at the fatigue limit the
 *       rotor shatters (the item is destroyed, the housing stays).</li>
 *   <li><b>Thrust</b> only when formed and a rotor is mounted; otherwise the input turns a bare hub
 *       ({@link PropellerSpec#HUB_ONLY}: friction only).</li>
 *   <li><b>Thrust direction</b>: a GUI button (the controller's sides are covered by the housing).</li>
 * </ul>
 */
public class GiganticPropellerBlockEntity extends BlockEntity implements MultiblockController, MenuProvider,
        DrivetrainMemberHost, AnalyzerInfoProvider, BlockEntityPropeller, BlockEntitySubLevelPropellerActor, Clearable,
        PropellerRotorHost, DisplayedSpeed {
    private static final String DIRECTION = "message." + CreateAeronauticsImmersiveEngines.MOD_ID + ".multiblock.direction.";
    private static final String MSG = "message." + CreateAeronauticsImmersiveEngines.MOD_ID + ".gigantic_propeller.";
    private static final String PROPELLER_KEY = "message." + CreateAeronauticsImmersiveEngines.MOD_ID + ".propeller.";
    private static final int SYNC_INTERVAL_TICKS = 4;
    private static final double BROKEN_MESSAGE_RANGE = 16.0;
    /** Displayed blade speed / real blade speed: real gigantic rotor speeds strobe at normal frame rates. */
    public static final float VISUAL_SPEED_FACTOR = 0.5F;

    private final PropellerRotor rotor = new PropellerRotor(PropellerSpec.HUB_ONLY);
    private final ItemStackHandler inventory = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.getItem() instanceof GiganticRotorItem;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            onRotorChanged();
        }
    };
    private ThrustDirection thrustDirection = ThrustDirection.TOWARDS_FRONT;
    private final StructureCheckSchedule checks = new StructureCheckSchedule();
    private boolean structureAvailable;
    private boolean specInitialised;
    private int lastWrittenDamage = -1;

    private double lastSyncedRpm;
    private int ticksSinceSync;

    // client-only state
    private double clientRpm;
    @Nullable
    private GiganticRotor clientRotor;
    private float bladeAngle;
    private float previousBladeAngle;

    public GiganticPropellerBlockEntity(BlockPos pos, BlockState state) {
        super(IEBlockEntities.GIGANTIC_PROPELLER.get(), pos, state);
    }

    // ---------------------------------------------------------------- state

    public boolean isFormed() {
        return MultiblockFormation.isFormed(getBlockState());
    }

    public Direction facing() {
        return getBlockState().getValue(FacingBlock.FACING);
    }

    public PropellerRotor rotor() {
        return rotor;
    }

    public ItemStackHandler inventory() {
        return inventory;
    }

    @Nullable
    public GiganticRotor mountedRotor() {
        return inventory.getStackInSlot(0).getItem() instanceof GiganticRotorItem item ? item.rotor() : null;
    }

    /** Rotor slot changes are refused while the input turns (server authority; the GUI also locks the slot). */
    public boolean isRotorLocked() {
        return rotor.rpm() >= PropellerMath.ACTIVE_RPM;
    }

    public ThrustDirection thrustDirection() {
        return thrustDirection;
    }

    public void setThrustDirection(ThrustDirection direction) {
        if (direction != thrustDirection) {
            thrustDirection = direction;
            setChanged();
            forceSync(); // the client draws the wash in this direction
        }
    }

    public void toggleThrustDirection() {
        setThrustDirection(thrustDirection == ThrustDirection.TOWARDS_FRONT ? ThrustDirection.TOWARDS_BACK : ThrustDirection.TOWARDS_FRONT);
    }

    /** Server: puts a rotor into the slot (tests, GUI goes through the slot). Returns the remainder. */
    public ItemStack insertRotor(ItemStack stack) {
        return inventory.insertItem(0, stack, false);
    }

    /** Empties the slot for a block drop. */
    ItemStack takeRotorForDrop() {
        ItemStack stack = inventory.getStackInSlot(0).copy();
        inventory.setStackInSlot(0, ItemStack.EMPTY);
        return stack;
    }

    private void onRotorChanged() {
        lastWrittenDamage = -1;
        updateSpec();
        setChanged();
        forceSync();
    }

    /** The drivetrain sees the mounted rotor only while formed; fatigue comes from the rotor item. */
    private void updateSpec() {
        GiganticRotor mounted = mountedRotor();
        boolean active = mounted != null && isFormed();
        rotor.setSpec(active ? mounted.spec() : PropellerSpec.HUB_ONLY);
        ItemStack stack = inventory.getStackInSlot(0);
        rotor.setFatigue(mounted != null ? GiganticRotorItem.fatigueOf(stack) : 0);
        specInitialised = true;
    }

    // ---------------------------------------------------------------- ticking

    public void serverTick() {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!specInitialised) {
            updateSpec();
        }
        if (isFormed()) {
            if (checks.tick(structureAvailable)) {
                recheck();
            }
        } else {
            structureAvailable = false;
        }
        HighSpeedNetworkManager.get(serverLevel).touch(worldPosition, new NetworkTopology.NodeKey(worldPosition, 0));
        if (mountedRotor() != null && rotor.spec() != PropellerSpec.HUB_ONLY) {
            if (rotor.isBroken()) {
                shatterRotor(serverLevel);
            } else {
                writeFatigueToItem();
                GiganticRotor washRotor = mountedRotor();
                if (isFormed() && washRotor != null) {
                    wash(washRotor, rotor.airflowMs());
                }
            }
        }
        syncIfNeeded();
    }

    public void clientTick() {
        previousBladeAngle = bladeAngle;
        double ratio = clientRotor != null ? clientRotor.spec().rotorSpeedRatio() : 1.0;
        bladeAngle = (float) ((bladeAngle + clientRpm / ratio * VISUAL_SPEED_FACTOR * 360.0 / 60.0 / 20.0) % 360.0);
        if (clientRotor != null) {
            wash(clientRotor, clientRotor.spec().airflowMs(clientRpm));
        }
    }

    /** Rotor disk centre in front of the controller centre, blocks (as drawn: RotorModels "radius_*"). */
    private static final double WASH_AXIAL_OFFSET = 3.0;

    /** Slipstream particles (client) and entity push (both sides), see {@link PropellerWash}. */
    private void wash(GiganticRotor mounted, double airflowMs) {
        Direction facing = facing();
        PropellerWash.tick(level, worldPosition, worldPosition.getCenter().add(net.minecraft.world.phys.Vec3.atLowerCornerOf(facing.getNormal()).scale(WASH_AXIAL_OFFSET)),
                facing, directionSign(), mounted.radiusBlocks(), airflowMs);
    }

    private void writeFatigueToItem() {
        ItemStack stack = inventory.getStackInSlot(0);
        int damage = GiganticRotorItem.damageFor(rotor.fatigue());
        if (damage != lastWrittenDamage) {
            lastWrittenDamage = damage;
            stack.setDamageValue(damage); // no onContentsChanged: only the damage changes
            setChanged();
        }
    }

    /** Blade fatigue limit reached: the rotor is destroyed, the housing and hub stay. */
    private void shatterRotor(ServerLevel serverLevel) {
        inventory.setStackInSlot(0, ItemStack.EMPTY);
        serverLevel.playSound(null, worldPosition, SoundEvents.ITEM_BREAK, SoundSource.BLOCKS, 3.0F, 0.5F);
        notifyNearby(Component.translatable(MSG + "rotor_shattered"));
    }

    private void syncIfNeeded() {
        if (ticksSinceSync < Integer.MAX_VALUE) {
            ticksSinceSync++;
        }
        double rpm = rotor.rpm();
        boolean startedOrStopped = (rpm == 0) != (lastSyncedRpm == 0);
        boolean changed = Math.abs(rpm - lastSyncedRpm) > Math.max(10, 0.02 * lastSyncedRpm);
        if (startedOrStopped || (changed && ticksSinceSync >= SYNC_INTERVAL_TICKS)) {
            forceSync();
        }
    }

    private void forceSync() {
        if (level != null && !level.isClientSide) {
            lastSyncedRpm = rotor.rpm();
            ticksSinceSync = 0;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    // ---------------------------------------------------------------- structure

    public void onUse(Player player) {
        MultiblockFormation.FormResult result = MultiblockFormation.tryForm(level, worldPosition, IEMultiblocks.GIGANTIC_PROPELLER);
        FormFeedback.highlight(player, level, worldPosition, IEMultiblocks.GIGANTIC_PROPELLER, result instanceof MultiblockFormation.FormResult.Formed);
        Component message = switch (result) {
            case MultiblockFormation.FormResult.Formed formed -> {
                checks.requestNow();
                structureAvailable = true;
                net.alexthecreator.create_aeronautics_immersive_engines.advancement.IECriteriaTriggers.multiblockFormed(player, IEMultiblocks.GIGANTIC_PROPELLER.id());
                updateSpec();
                forceSync();
                yield Component.translatable(MSG + "formed");
            }
            case MultiblockFormation.FormResult.AlreadyFormed already -> Component.translatable(MSG + "formed");
            case MultiblockFormation.FormResult.Mismatch m -> Component.translatable(MSG + "mismatch",
                    m.expected().block().get().getName(), FormFeedback.shown(level, m.pos()).getX(), FormFeedback.shown(level, m.pos()).getY(), FormFeedback.shown(level, m.pos()).getZ(),
                    m.found().getBlock().getName());
            // Casings have no orientation; kept for completeness of the sealed switch.
            // The Large Propeller Mount must face out of the front face.
            case MultiblockFormation.FormResult.WrongOrientation w -> Component.translatable(MSG + "wrong_orientation",
                    w.member().block().get().getName(), FormFeedback.shown(level, w.pos()).getX(), FormFeedback.shown(level, w.pos()).getY(), FormFeedback.shown(level, w.pos()).getZ(),
                    Component.translatable(DIRECTION + w.actual().getSerializedName()), Component.translatable(DIRECTION + w.required().getSerializedName()));
            case MultiblockFormation.FormResult.Unloaded u -> Component.translatable(MSG + "unloaded",
                    FormFeedback.shown(level, u.pos()).getX(), FormFeedback.shown(level, u.pos()).getY(), FormFeedback.shown(level, u.pos()).getZ());
            case MultiblockFormation.FormResult.MemberInUse u -> Component.translatable(MSG + "in_use",
                    FormFeedback.shown(level, u.pos()).getX(), FormFeedback.shown(level, u.pos()).getY(), FormFeedback.shown(level, u.pos()).getZ(),
                    FormFeedback.shown(level, u.otherController()).getX(), FormFeedback.shown(level, u.otherController()).getY(), FormFeedback.shown(level, u.otherController()).getZ());
        };
        player.displayClientMessage(message, false);
    }

    private void recheck() {
        StructureValidator.Result result = MultiblockFormation.validate(level, worldPosition, facing(), IEMultiblocks.GIGANTIC_PROPELLER);
        switch (result.outcome()) {
            case VALID -> structureAvailable = true;
            case UNKNOWN -> structureAvailable = false;
            case INVALID -> {
                onUnformed();
                MultiblockFormation.release(level, worldPosition, facing(), IEMultiblocks.GIGANTIC_PROPELLER);
                notifyNearby(Component.translatable(MSG + "broken"));
            }
        }
    }

    private void notifyNearby(Component message) {
        for (Player player : level.players()) {
            if (player.distanceToSqr(worldPosition.getCenter()) <= BROKEN_MESSAGE_RANGE * BROKEN_MESSAGE_RANGE) {
                player.displayClientMessage(message, true);
            }
        }
    }

    @Override
    public void onMemberChanged(BlockPos memberPos) {
        if (level != null && !level.isClientSide && isFormed()) {
            recheck();
        }
    }

    /** The housing is gone: the rotor no longer counts (bare hub), the input keeps turning freely. */
    @Override
    public void onUnformed() {
        structureAvailable = false;
        rotor.setSpec(PropellerSpec.HUB_ONLY);
        setChanged();
        forceSync();
    }

    // ---------------------------------------------------------------- drivetrain member

    @Override
    public RotatingMember drivetrainMember() {
        return rotor;
    }

    @Override
    public void afterDrivetrainStep() {
        setChanged();
    }

    // ---------------------------------------------------------------- Sable propeller

    @Override
    public BlockEntityPropeller getPropeller() {
        return this;
    }

    @Override
    public Direction getBlockDirection() {
        return facing();
    }

    /** Signed for Sable: positive pushes towards −FACING (back), negative pulls towards the front. [pN] */
    @Override
    public double getThrust() {
        return directionSign() * rotor.thrustPn();
    }

    @Override
    public double getAirflow() {
        return directionSign() * rotor.airflowMs();
    }

    @Override
    public boolean isActive() {
        return !isRemoved() && isFormed() && rotor.spec() != PropellerSpec.HUB_ONLY && rotor.isSpinning();
    }

    private double directionSign() {
        return thrustDirection == ThrustDirection.TOWARDS_FRONT ? -1 : 1;
    }

    public boolean isOnShip() {
        return level != null && Sable.HELPER.getContaining(level, worldPosition) != null;
    }

    /** Thrust as applied (Sable-scaled on a ship), pN, ≥ 0. */
    public double effectiveThrustPn() {
        if (!isActive()) {
            return 0;
        }
        return isOnShip() ? Math.abs(getScaledThrust()) : rotor.thrustPn();
    }

    // ---------------------------------------------------------------- analyzer

    @Override
    public void addAnalyzerLines(List<Component> lines) {
        GiganticRotor mounted = mountedRotor();
        lines.add(Component.translatable(MSG + "rotor_line", mounted != null
                        ? Component.translatable(GiganticRotorItem.descriptionKey(mounted)).withStyle(ChatFormatting.WHITE)
                        : Component.translatable(MSG + "no_rotor").withStyle(ChatFormatting.YELLOW),
                Component.literal(Long.toString(Math.round(rotor.rotorRpm()))).withStyle(ChatFormatting.WHITE)).withStyle(ChatFormatting.GRAY));
        if (!isFormed()) {
            lines.add(Component.translatable(MSG + "not_formed").withStyle(ChatFormatting.YELLOW));
        }
        lines.add(Component.translatable(PROPELLER_KEY + "thrust",
                Component.literal(PropellerMath.formatForce(effectiveThrustPn())).withStyle(ChatFormatting.AQUA),
                Component.translatable(thrustDirection.getTranslationKey()).withStyle(ChatFormatting.WHITE)).withStyle(ChatFormatting.GRAY));
        if (!isOnShip()) {
            lines.add(Component.translatable(PROPELLER_KEY + "not_on_ship").withStyle(ChatFormatting.YELLOW));
        } else {
            lines.add(Component.translatable(PROPELLER_KEY + "static_thrust",
                    Component.literal(PropellerMath.formatForce(rotor.thrustPn())).withStyle(ChatFormatting.WHITE)).withStyle(ChatFormatting.GRAY));
        }
        lines.add(Component.translatable(PROPELLER_KEY + "airflow",
                Component.literal(String.format(Locale.ROOT, "%.1f", rotor.airflowMs())).withStyle(ChatFormatting.WHITE)).withStyle(ChatFormatting.GRAY));
        double kw = EngineUnits.powerWatts(rotor.loadTorqueNm(), rotor.rpm()) / 1000.0;
        lines.add(Component.translatable(PROPELLER_KEY + "load",
                Component.literal(Long.toString(Math.round(rotor.loadTorqueNm()))).withStyle(ChatFormatting.WHITE),
                Component.literal(String.format(Locale.ROOT, "%.1f", kw)).withStyle(ChatFormatting.WHITE)).withStyle(ChatFormatting.GRAY));
        if (mounted != null) {
            long fatiguePercent = Math.round(100 * rotor.fatigue() / PropellerMath.FATIGUE_LIMIT);
            lines.add(Component.translatable(PROPELLER_KEY + "fatigue",
                    Component.literal(fatiguePercent + "%").withStyle(PropellerMath.fatigueColor(fatiguePercent)),
                    Component.literal(Long.toString(Math.round(rotor.spec().safeRpm()))).withStyle(ChatFormatting.WHITE)).withStyle(ChatFormatting.GRAY));
        }
    }

    // ---------------------------------------------------------------- menu

    /** Values for the GUI (16-bit data slots: thrust is sent in units of 10 pN). */
    private final ContainerData menuData = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case GiganticPropellerMenu.DATA_INPUT_RPM -> (int) Math.round(rotor.rpm());
                case GiganticPropellerMenu.DATA_ROTOR_RPM -> (int) Math.round(rotor.rotorRpm());
                case GiganticPropellerMenu.DATA_THRUST_10PN -> (int) Math.min(Short.MAX_VALUE, Math.round(effectiveThrustPn() / 10));
                case GiganticPropellerMenu.DATA_FLAGS -> (isFormed() ? GiganticPropellerMenu.FLAG_FORMED : 0)
                        | (isRotorLocked() ? GiganticPropellerMenu.FLAG_LOCKED : 0)
                        | (isOnShip() ? GiganticPropellerMenu.FLAG_ON_SHIP : 0)
                        | (thrustDirection == ThrustDirection.TOWARDS_BACK ? GiganticPropellerMenu.FLAG_PUSH : 0);
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return GiganticPropellerMenu.DATA_COUNT;
        }
    };

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new GiganticPropellerMenu(containerId, playerInventory, this, menuData);
    }

    // ---------------------------------------------------------------- rendering hook (client)

    /** Ponder: show this input-shaft speed without a simulation behind it (see {@link DisplayedSpeed}). */
    @Override
    public void setDisplayedRpm(double rpm) {
        clientRpm = Math.max(0, rpm);
    }

    @Override
    public @Nullable String rotorKind() {
        return clientRotor != null && isFormed() ? clientRotor.id() : null;
    }

    @Override
    public Direction rotorFacing() {
        return facing();
    }

    @Override
    public float rotorAngle(float partialTick) {
        float delta = bladeAngle - previousBladeAngle;
        if (delta < 0) {
            delta += 360;
        }
        return (previousBladeAngle + delta * partialTick) % 360;
    }

    // ---------------------------------------------------------------- persistence / sync

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Inventory", inventory.serializeNBT(registries));
        tag.putDouble("Rpm", rotor.rpm());
        tag.putString("ThrustDirection", thrustDirection.name());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Sync")) { // client update packet
            clientRpm = Math.max(0, tag.getDouble("Rpm"));
            clientRotor = GiganticRotor.byId(tag.getString("Rotor"));
            thrustDirection = tag.getString("ThrustDirection").equals(ThrustDirection.TOWARDS_BACK.name()) ? ThrustDirection.TOWARDS_BACK : ThrustDirection.TOWARDS_FRONT;
            return;
        }
        if (tag.contains("Inventory")) {
            inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
        }
        rotor.load(tag.getDouble("Rpm"), 0);
        try {
            thrustDirection = ThrustDirection.valueOf(tag.getString("ThrustDirection"));
        } catch (IllegalArgumentException e) {
            thrustDirection = ThrustDirection.TOWARDS_FRONT;
        }
        specInitialised = false; // the blockstate (formed) is final only once placed; resolved on the first tick
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("Sync", true);
        tag.putDouble("Rpm", rotor.rpm());
        GiganticRotor mounted = mountedRotor();
        tag.putString("ThrustDirection", thrustDirection.name());
        tag.putString("Rotor", mounted != null ? mounted.id() : "");
        return tag;
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** Sable assembly saves this block entity, then clears the old copy before removing it: no duplicated rotor. */
    @Override
    public void clearContent() {
        inventory.setStackInSlot(0, ItemStack.EMPTY);
    }
}
