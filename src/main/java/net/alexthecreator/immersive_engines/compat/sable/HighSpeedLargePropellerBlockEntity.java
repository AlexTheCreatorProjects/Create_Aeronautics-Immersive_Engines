package net.alexthecreator.immersive_engines.compat.sable;

import net.alexthecreator.immersive_engines.api.drivetrain.AnalyzerInfoProvider;
import net.alexthecreator.immersive_engines.api.drivetrain.DrivetrainMemberHost;
import net.alexthecreator.immersive_engines.api.drivetrain.DrivetrainNode;
import net.alexthecreator.immersive_engines.api.drivetrain.RotatingMember;
import net.alexthecreator.immersive_engines.api.engine.EngineUnits;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.contraptions.DirectionalExtenderScrollOptionSlot;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.INamedIconOptions;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollOptionBehaviour;
import com.simibubi.create.foundation.gui.AllIcons;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.block.propeller.BlockEntityPropeller;
import dev.ryanhcode.sable.api.block.propeller.BlockEntitySubLevelPropellerActor;
import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.IEBlocks;
import net.alexthecreator.immersive_engines.block.entity.GoggleLines;
import net.alexthecreator.immersive_engines.block.custom.FacingBlock;
import net.alexthecreator.immersive_engines.component.IEDataComponents;
import net.alexthecreator.immersive_engines.sound.IESounds;
import net.alexthecreator.immersive_engines.simulation.drivetrain.*;
import net.alexthecreator.immersive_engines.simulation.propeller.PropellerMath;
import net.alexthecreator.immersive_engines.simulation.propeller.PropellerRotor;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.alexthecreator.immersive_engines.simulation.propeller.PropellerSpec;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Locale;

/**
 * High-Speed Large Propeller: a load on the IE-RPM network ({@link PropellerRotor}, model in {@link PropellerMath})
 * and a Sable propeller actor.
 *
 * <h2>Sable integration (verified against sable-common 2.0.6 sources)</h2>
 * Implements {@link BlockEntityPropeller} + {@link BlockEntitySubLevelPropellerActor}. When this block is inside a
 * sub-level's plot, Sable's {@code LevelPlot#onBlockChange} registers the block entity as an actor and calls
 * {@code sable$physicsTick(ServerSubLevel, RigidBodyHandle, timeStep)} on the server thread for every physics
 * sub-step; the default implementation queues a point force at the block centre into the sub-level's PROPULSION
 * force group: force = normal(FACING) × getScaledThrust() (= −getThrust() × airflow scaling × air pressure). Outside a
 * sub-level nothing calls it, so a propeller on the ground only loads the drivetrain. All values come from server
 * state; the client never decides thrust.
 *
 * <h2>Thrust direction</h2>
 * Rotation direction is not modelled, so the direction is a setting. Same selector as Aeronautics' propeller bearing
 * (user decision): Create's {@code DirectionalExtenderScrollOptionSlot} on the four sides, icons and labels "Pull air
 * when clockwise" / "Push air when clockwise". {@link ThrustDirection#TOWARDS_FRONT} ("pull") pulls the ship towards
 * the front face, {@link ThrustDirection#TOWARDS_BACK} ("push") pushes it towards the back. Sign convention for Sable: a positive {@link #getThrust()} pushes towards −FACING.
 *
 * <h2>Overspeed</h2>
 * Fatigue accumulates above {@link PropellerMath#SAFE_RPM} and is saved. At the limit the server replaces this block
 * with a Large Propeller Mount (same facing) in one {@code setBlock}: no drops, no break particles/animation. The
 * replacement runs in this block entity's own tick, never inside the drivetrain step.
 */
public class HighSpeedLargePropellerBlockEntity extends SmartBlockEntity
        implements DrivetrainMemberHost, AnalyzerInfoProvider, BlockEntityPropeller, BlockEntitySubLevelPropellerActor,
        PropellerRotorHost, DisplayedSpeed, IHaveGoggleInformation {
    private static final String KEY = "message." + ImmersiveEngines.MOD_ID + ".propeller.";
    private static final int SYNC_INTERVAL_TICKS = 4;
    /** Displayed blade speed / real speed: real propeller speeds (80+ rev/s) strobe at normal frame rates. */
    public static final float VISUAL_SPEED_FACTOR = 0.05F;

    private final PropellerRotor rotor = new PropellerRotor();
    protected ScrollOptionBehaviour<ThrustDirection> thrustDirection;

    private boolean replaced;
    private double lastSyncedRpm;
    /** Blade fatigue in whole percent at the last sync: the client shows it in the goggle overlay. */
    private long lastSyncedFatiguePercent;
    private int ticksSinceSync;

    // client-only animation state (for the user's propeller visuals)
    private double clientRpm;
    /** Client: synced blade fatigue (fraction of {@link PropellerMath#FATIGUE_LIMIT}), for the goggles. */
    private double clientFatigue;
    private float bladeAngle;
    private float previousBladeAngle;

    /** Rotor disk centre in front of the block centre, blocks (as drawn: RotorModels "large"). */
    private static final double WASH_AXIAL_OFFSET = 0.625;

    public HighSpeedLargePropellerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public enum ThrustDirection implements INamedIconOptions {
        TOWARDS_FRONT(AllIcons.I_REFRESH, "pull_when_clockwise"),
        TOWARDS_BACK(AllIcons.I_ROTATE_CCW, "push_when_clockwise");

        private final AllIcons icon;
        private final String translationKey;

        ThrustDirection(AllIcons icon, String name) {
            this.icon = icon;
            this.translationKey = ImmersiveEngines.MOD_ID + ".propeller.thrust_direction." + name;
        }

        @Override
        public AllIcons getIcon() {
            return icon;
        }

        @Override
        public String getTranslationKey() {
            return translationKey;
        }
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        thrustDirection = new ScrollOptionBehaviour<>(ThrustDirection.class,
                Component.translatable(ImmersiveEngines.MOD_ID + ".propeller.thrust_direction"), this,
                new DirectionalExtenderScrollOptionSlot((state, side) ->
                        side.getAxis() != state.getValue(FacingBlock.FACING).getAxis()));
        behaviours.add(thrustDirection);
    }

    public PropellerRotor rotor() {
        return rotor;
    }

    public ThrustDirection thrustDirectionSetting() {
        return thrustDirection != null ? thrustDirection.get() : ThrustDirection.TOWARDS_FRONT;
    }

    /** Sets the thrust direction (server side; also used by tests). */
    public void setThrustDirection(ThrustDirection direction) {
        thrustDirection.setValue(direction.ordinal());
    }

    // ---------------------------------------------------------------- ticking

    @Override
    public void tick() {
        super.tick();
        if (level == null) {
            return;
        }
        if (level.isClientSide) {
            previousBladeAngle = bladeAngle;
            bladeAngle = (float) ((bladeAngle + clientRpm * VISUAL_SPEED_FACTOR * 360.0 / 60.0 / 20.0) % 360.0);
            wash(PropellerSpec.LARGE.airflowMs(clientRpm));
            return;
        }
        if (rotor.isBroken()) {
            replaceWithMount();
            return;
        }
        wash(rotor.airflowMs());
        HighSpeedNetworkManager.get((ServerLevel) level).touch(worldPosition, new DrivetrainNode(worldPosition, 0));
        syncIfNeeded();
    }

    /** Slipstream particles (client) and entity push (both sides), see {@link PropellerWash}. */
    private void wash(double airflowMs) {
        Direction facing = rotorFacing();
        PropellerWash.tick(level, worldPosition, worldPosition.getCenter().add(Vec3.atLowerCornerOf(facing.getNormal()).scale(WASH_AXIAL_OFFSET)),
                facing, directionSign(), PropellerMath.LARGE_ROTOR_RADIUS_BLOCKS, airflowMs);
    }

    private void syncIfNeeded() {
        if (ticksSinceSync < Integer.MAX_VALUE) {
            ticksSinceSync++;
        }
        double rpm = rotor.rpm();
        boolean startedOrStopped = (rpm == 0) != (lastSyncedRpm == 0);
        boolean changed = Math.abs(rpm - lastSyncedRpm) > Math.max(10, 0.02 * lastSyncedRpm);
        boolean fatigueChanged = fatiguePercent() != lastSyncedFatiguePercent;
        if (startedOrStopped || fatigueChanged || (changed && ticksSinceSync >= SYNC_INTERVAL_TICKS)) {
            lastSyncedRpm = rpm;
            lastSyncedFatiguePercent = fatiguePercent();
            ticksSinceSync = 0;
            sendData();
        }
    }

    /** One atomic server-side replacement with the mount: no drops, no break animation. */
    private void replaceWithMount() {
        if (replaced || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        replaced = true;
        Direction facing = getBlockState().getValue(FacingBlock.FACING);
        BlockState mount = IEBlocks.LARGE_PROPELLER_MOUNT.get().defaultBlockState().setValue(FacingBlock.FACING, facing);
        serverLevel.setBlock(worldPosition, mount, Block.UPDATE_ALL);
        serverLevel.playSound(null, worldPosition, SoundEvents.ITEM_BREAK, SoundSource.BLOCKS, 1.5F, 0.6F);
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
        return getBlockState().getValue(FacingBlock.FACING);
    }

    /** Signed for Sable: positive pushes towards −FACING (back), negative pulls towards the front. [pN] */
    @Override
    public double getThrust() {
        return directionSign() * rotor.thrustPn();
    }

    /** Same sign as {@link #getThrust()} (Sable compares it with the ship's velocity along FACING). [m/s] */
    @Override
    public double getAirflow() {
        return directionSign() * rotor.airflowMs();
    }

    @Override
    public boolean isActive() {
        return !replaced && !isRemoved() && rotor.isSpinning();
    }

    private double directionSign() {
        return thrustDirectionSetting() == ThrustDirection.TOWARDS_FRONT ? -1 : 1;
    }

    public boolean isOnShip() {
        return level != null && Sable.HELPER.getContaining(level, worldPosition) != null;
    }

    /** Thrust as applied (Sable-scaled on a ship), pN, ≥ 0; off a ship the unscaled value (nothing is applied). */
    public double effectiveThrustPn() {
        return isOnShip() && isActive() ? Math.abs(getScaledThrust()) : rotor.thrustPn();
    }

    // ---------------------------------------------------------------- analyzer

    @Override
    public void addAnalyzerLines(List<Component> lines) {
        boolean onShip = isOnShip();
        double thrust = effectiveThrustPn();
        Component direction = Component.translatable(thrustDirectionSetting().getTranslationKey());
        lines.add(Component.translatable(KEY + "thrust",
                Component.literal(PropellerMath.formatForce(thrust)).withStyle(ChatFormatting.AQUA),
                direction.copy().withStyle(ChatFormatting.WHITE)).withStyle(ChatFormatting.GRAY));
        if (!onShip) {
            lines.add(Component.translatable(KEY + "not_on_ship").withStyle(ChatFormatting.YELLOW));
        } else {
            lines.add(Component.translatable(KEY + "static_thrust",
                    Component.literal(PropellerMath.formatForce(rotor.thrustPn())).withStyle(ChatFormatting.WHITE)).withStyle(ChatFormatting.GRAY));
        }
        lines.add(Component.translatable(KEY + "airflow",
                Component.literal(String.format(Locale.ROOT, "%.1f", rotor.airflowMs())).withStyle(ChatFormatting.WHITE)).withStyle(ChatFormatting.GRAY));
        double kw = EngineUnits.powerWatts(rotor.loadTorqueNm(), rotor.rpm()) / 1000.0;
        lines.add(Component.translatable(KEY + "load",
                Component.literal(Long.toString(Math.round(rotor.loadTorqueNm()))).withStyle(ChatFormatting.WHITE),
                Component.literal(String.format(Locale.ROOT, "%.1f", kw)).withStyle(ChatFormatting.WHITE)).withStyle(ChatFormatting.GRAY));
        long fatiguePercent = fatiguePercent();
        lines.add(Component.translatable(KEY + "fatigue",
                Component.literal(fatiguePercent + "%").withStyle(PropellerMath.fatigueColor(fatiguePercent))).withStyle(ChatFormatting.GRAY));
    }

    /** Ponder: show this speed without a simulation behind it (see {@link DisplayedSpeed}). */
    @Override
    public void setDisplayedRpm(double rpm) {
        clientRpm = Math.max(0, rpm);
    }

    // ---------------------------------------------------------------- client animation hook

    /** Synced speed (client), IE-RPM. */
    public double clientRpm() {
        return clientRpm;
    }

    /** Displayed blade angle in degrees (slowed by {@link #VISUAL_SPEED_FACTOR}), interpolated (client only). */
    public float getBladeAngle(float partialTick) {
        float delta = bladeAngle - previousBladeAngle;
        if (delta < 0) {
            delta += 360;
        }
        return (previousBladeAngle + delta * partialTick) % 360;
    }

    @Override
    public String rotorKind() {
        return "large";
    }

    @Override
    public Direction rotorFacing() {
        return getBlockState().getValue(FacingBlock.FACING);
    }

    @Override
    public float rotorAngle(float partialTick) {
        return getBladeAngle(partialTick);
    }

    // ---------------------------------------------------------------- repair (Engine Repair Kit)

    /** Fatigue one Engine Repair Kit removes: a quarter of the limit, like the 25 % condition it gives an engine. */
    public static final double REPAIR_KIT_FATIGUE = 0.25 * PropellerMath.FATIGUE_LIMIT;

    /**
     * Repairs the blades with a kit (server only): only while the propeller stands still and is worn. Consumes the kit
     * only on success and always tells the player the outcome in the action bar.
     */
    public void repair(Player player, ItemStack kit) {
        if (level == null || level.isClientSide) {
            return;
        }
        if (rotor.isSpinning()) {
            player.displayClientMessage(Component.translatable(KEY + "repair_running"), true);
            return;
        }
        if (rotor.fatigue() <= 0) {
            player.displayClientMessage(Component.translatable(KEY + "not_worn"), true);
            return;
        }
        rotor.setFatigue(rotor.fatigue() - REPAIR_KIT_FATIGUE);
        long percent = Math.round(100 * rotor.fatigue() / PropellerMath.FATIGUE_LIMIT);
        player.displayClientMessage(Component.translatable(KEY + "repaired", percent), true);
        if (!player.getAbilities().instabuild) {
            kit.shrink(1);
        }
        level.playSound(null, worldPosition, IESounds.SERVICE_REPAIR.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        setChanged();
        lastSyncedFatiguePercent = fatiguePercent();
        sendData(); // goggles
    }

    private long fatiguePercent() {
        return Math.round(100 * rotor.fatigue() / PropellerMath.FATIGUE_LIMIT);
    }

    // ---------------------------------------------------------------- goggles (client: synced fatigue)

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        GoggleLines.title(tooltip, getBlockState().getBlock().getName());
        long percent = Math.round(100 * clientFatigue / PropellerMath.FATIGUE_LIMIT);
        GoggleLines.line(tooltip, 1, Component.translatable(GoggleLines.KEY + "propeller.fatigue",
                Component.literal(percent + "%").withStyle(PropellerMath.fatigueColor(percent))), ChatFormatting.GRAY);
        if (percent > 0) {
            GoggleLines.line(tooltip, 1, Component.translatable(GoggleLines.KEY + "propeller.repair_hint"), ChatFormatting.DARK_GRAY);
        }
        return true;
    }

    // ---------------------------------------------------------------- item form (kept when the propeller is broken)

    /** A broken-out propeller keeps its blade fatigue on the item ({@link IEDataComponents#BLADE_FATIGUE}). */
    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (rotor.fatigue() > 0) {
            components.set(IEDataComponents.BLADE_FATIGUE.get(), rotor.fatigue());
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        Double fatigue = input.get(IEDataComponents.BLADE_FATIGUE.get());
        if (fatigue != null) {
            rotor.setFatigue(fatigue);
        }
    }

    // ---------------------------------------------------------------- persistence / sync

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        tag.putDouble("Rpm", rotor.rpm());
        tag.putDouble("Fatigue", rotor.fatigue());
        super.write(tag, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        if (clientPacket) {
            clientRpm = Math.max(0, tag.getDouble("Rpm"));
            clientFatigue = Math.max(0, tag.getDouble("Fatigue"));
        } else {
            rotor.load(tag.getDouble("Rpm"), tag.getDouble("Fatigue"));
        }
        super.read(tag, registries, clientPacket);
    }
}
