package net.alexthecreator.create_aeronautics_immersive_engines.compat.create;

import com.simibubi.create.content.contraptions.bearing.WindmillBearingBlockEntity.RotationDirection;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.CenteredSideValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollOptionBehaviour;
import com.simibubi.create.foundation.utility.CreateLang;
import com.simibubi.create.infrastructure.config.AllConfigs;
import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.network.AnalyzerInfoProvider;
import net.alexthecreator.create_aeronautics_immersive_engines.network.DrivetrainMemberHost;
import net.alexthecreator.create_aeronautics_immersive_engines.network.HighSpeedNetworkManager;
import net.alexthecreator.create_aeronautics_immersive_engines.network.NetworkTopology;
import net.alexthecreator.create_aeronautics_immersive_engines.network.RotatingMember;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Locale;

/**
 * High-Speed Converter: the only bridge between the addon's high-speed network and Create's kinetic network.
 * One direction only: high-speed network → Create. Create rotation never drives the high-speed side.
 *
 * <ul>
 *   <li>High-speed side (back face): a massless {@link RotatingMember} whose resisting torque is the Create load. Being
 *       massless, it stops instantly when nothing drives it (and so does its Create side).</li>
 *   <li>Create side (FACING): a {@link GeneratingKineticBlockEntity} turning at the converted speed (see
 *       {@link ConverterMath}), direction chosen with Create's rotation-direction selector on the converter's sides.</li>
 *   <li>Trip: see {@link ConverterMath#checkTrip}. While tripped it generates nothing and passes no load; it retries
 *       after {@link ConverterMath#TRIP_RETRY_TICKS} ticks. The analyzer shows the state.</li>
 * </ul>
 * Create speed updates re-propagate the Create network, so they are pushed only on integer change and at most every
 * {@link #MIN_UPDATE_INTERVAL_TICKS} ticks (going to 0 is immediate).
 */
public class HighSpeedConverterBlockEntity extends GeneratingKineticBlockEntity implements DrivetrainMemberHost, AnalyzerInfoProvider {
    public static final int MIN_UPDATE_INTERVAL_TICKS = 10;
    private static final double CAPACITY_UPDATE_FRACTION = 0.02;
    private static final String KEY = "message." + CreateAeronauticsImmersiveEngines.MOD_ID + ".converter.";

    protected ScrollOptionBehaviour<RotationDirection> rotationDirection;

    private double ieRpm;
    private int createRpm;
    private float capacityPerRpm;
    private double loadTorqueNm;
    private int ticksSinceUpdate;
    private ConverterMath.Trip trip = ConverterMath.Trip.NONE;
    private int tripTicks;

    public HighSpeedConverterBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public double ieRpm() {
        return ieRpm;
    }

    public int createRpm() {
        return createRpm;
    }

    public double loadTorqueNm() {
        return loadTorqueNm;
    }

    public ConverterMath.Trip trip() {
        return trip;
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        rotationDirection = new ScrollOptionBehaviour<>(RotationDirection.class,
                CreateLang.translateDirect("contraptions.windmill.rotation_direction"), this,
                new CenteredSideValueBoxTransform((state, side) ->
                        side.getAxis() != state.getValue(DirectionalKineticBlock.FACING).getAxis()));
        rotationDirection.withCallback(i -> {
            if (level != null && !level.isClientSide && createRpm != 0) {
                updateGeneratedRotation();
            }
        });
        behaviours.add(rotationDirection);
    }

    private static int maxCreateRpm() {
        return AllConfigs.server().kinetics.maxRotationSpeed.get();
    }

    @Override
    public void initialize() {
        super.initialize();
        if (!hasSource() || getGeneratedSpeed() > getTheoreticalSpeed()) {
            updateGeneratedRotation();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        HighSpeedNetworkManager.get(serverLevel).touch(worldPosition, new NetworkTopology.NodeKey(worldPosition, 0));
        if (ticksSinceUpdate < Integer.MAX_VALUE) {
            ticksSinceUpdate++;
        }
        if (trip != ConverterMath.Trip.NONE) {
            loadTorqueNm = 0;
            if (++tripTicks >= ConverterMath.TRIP_RETRY_TICKS) {
                trip = ConverterMath.Trip.NONE; // retry
                setChanged();
            }
            setCreateSpeed(0, 0);
            return;
        }
        updateLoadFromCreate();
        ConverterMath.Trip check = ConverterMath.checkTrip(isOverStressed(), ieRpm, loadTorqueNm);
        if (check != ConverterMath.Trip.NONE) {
            trip = check;
            tripTicks = 0;
            loadTorqueNm = 0;
            setCreateSpeed(0, 0);
            setChanged();
            return;
        }
        int target = ConverterMath.createRpm(ieRpm, maxCreateRpm());
        float targetCapacity = (float) ConverterMath.capacityPerCreateRpm(ieRpm, target);
        boolean due = ticksSinceUpdate >= MIN_UPDATE_INTERVAL_TICKS;
        if (target != createRpm && (target == 0 || due)) {
            setCreateSpeed(target, targetCapacity);
        } else if (createRpm != 0 && due && hasNetwork()
                && Math.abs(targetCapacity - capacityPerRpm) > CAPACITY_UPDATE_FRACTION * Math.max(capacityPerRpm, 1e-3f)) {
            capacityPerRpm = targetCapacity;
            ticksSinceUpdate = 0;
            notifyStressCapacityChange(calculateAddedStressCapacity());
            setChanged();
        }
    }

    private void setCreateSpeed(int rpm, float perRpmCapacity) {
        if (rpm == createRpm) {
            return;
        }
        createRpm = rpm;
        capacityPerRpm = perRpmCapacity;
        ticksSinceUpdate = 0;
        updateGeneratedRotation();
        setChanged();
    }

    /** Converts this converter's share of the Create network's stress into load on the high-speed side. */
    private void updateLoadFromCreate() {
        if (createRpm == 0 || !hasNetwork()) {
            loadTorqueNm = 0;
            return;
        }
        double ownCapacitySu = (double) capacityPerRpm * createRpm;
        double share = ConverterMath.stressShareSu(stress, capacity, ownCapacitySu);
        loadTorqueNm = ConverterMath.loadTorqueNm(share, ieRpm);
    }

    // ---------------------------------------------------------------- Create side

    @Override
    public float getGeneratedSpeed() {
        if (!(getBlockState().getBlock() instanceof HighSpeedConverterBlock)) {
            return 0;
        }
        int sign = rotationDirection != null && rotationDirection.get() == RotationDirection.COUNTER_CLOCKWISE ? -1 : 1;
        return convertToDirection(sign * createRpm, getBlockState().getValue(DirectionalKineticBlock.FACING));
    }

    @Override
    public float calculateAddedStressCapacity() {
        lastCapacityProvided = capacityPerRpm;
        return capacityPerRpm;
    }

    // ---------------------------------------------------------------- analyzer

    @Override
    public void addAnalyzerLines(List<Component> lines) {
        if (trip != ConverterMath.Trip.NONE) {
            int seconds = (int) Math.ceil((ConverterMath.TRIP_RETRY_TICKS - tripTicks) / 20.0);
            lines.add(Component.translatable(KEY + "tripped",
                    Component.translatable(KEY + "trip." + trip.name().toLowerCase(Locale.ROOT)), seconds).withStyle(ChatFormatting.RED));
        } else if (createRpm == 0) {
            lines.add(Component.translatable(KEY + "idle").withStyle(ChatFormatting.YELLOW));
        } else {
            lines.add(Component.translatable(KEY + "connected").withStyle(ChatFormatting.GREEN));
        }
        lines.add(Component.translatable(KEY + "create_side",
                Component.literal(Integer.toString(createRpm)).withStyle(ChatFormatting.AQUA),
                Component.literal(Long.toString(Math.round(stress))).withStyle(ChatFormatting.WHITE),
                Component.literal(Long.toString(Math.round(capacity))).withStyle(ChatFormatting.WHITE)).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(KEY + "load",
                Component.literal(Long.toString(Math.round(loadTorqueNm))).withStyle(ChatFormatting.WHITE)).withStyle(ChatFormatting.GRAY));
    }

    // ---------------------------------------------------------------- high-speed side

    private final RotatingMember member = new RotatingMember() {
        @Override
        public double inertiaKgM2() {
            return 0; // massless: stops at once when nothing drives it
        }

        @Override
        public double rpm() {
            return ieRpm;
        }

        @Override
        public boolean isAtRest() {
            return ieRpm == 0;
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
            return rpm > 0 ? loadTorqueNm : 0;
        }

        @Override
        public void afterSubstep(double rpmAfter, double dtSeconds, double shaftTorqueNm) {
        }

        @Override
        public void endStep(double rpm) {
            ieRpm = rpm < 0.5 ? 0 : rpm;
        }
    };

    @Override
    public RotatingMember drivetrainMember() {
        return member;
    }

    @Override
    public void afterDrivetrainStep() {
        setChanged();
    }

    // ---------------------------------------------------------------- persistence

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        tag.putDouble("IeRpm", ieRpm);
        tag.putInt("CreateRpm", createRpm);
        tag.putFloat("CapacityPerRpm", capacityPerRpm);
        tag.putString("Trip", trip.name());
        tag.putInt("TripTicks", tripTicks);
        super.write(tag, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        ieRpm = Math.max(0, tag.getDouble("IeRpm"));
        createRpm = Math.max(0, tag.getInt("CreateRpm"));
        capacityPerRpm = Math.max(0, tag.getFloat("CapacityPerRpm"));
        try {
            trip = ConverterMath.Trip.valueOf(tag.getString("Trip"));
        } catch (IllegalArgumentException e) {
            trip = ConverterMath.Trip.NONE;
        }
        tripTicks = Math.max(0, tag.getInt("TripTicks"));
        super.read(tag, registries, clientPacket);
    }
}
