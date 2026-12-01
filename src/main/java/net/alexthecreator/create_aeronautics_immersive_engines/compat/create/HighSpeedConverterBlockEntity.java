package net.alexthecreator.create_aeronautics_immersive_engines.compat.create;

import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import com.simibubi.create.infrastructure.config.AllConfigs;
import net.alexthecreator.create_aeronautics_immersive_engines.network.DrivetrainMemberHost;
import net.alexthecreator.create_aeronautics_immersive_engines.network.HighSpeedNetworkManager;
import net.alexthecreator.create_aeronautics_immersive_engines.network.NetworkTopology;
import net.alexthecreator.create_aeronautics_immersive_engines.network.RotatingMember;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * High-Speed Converter: the only bridge between the addon's high-speed network and Create's kinetic network.
 * Direction: high-speed network → Create (it is a Create <i>generator</i>; Create cannot drive the high-speed side).
 *
 * <ul>
 *   <li>High-speed side (back face): a {@link RotatingMember} with a small inertia whose resisting torque is the load
 *       Create puts on it, converted by {@link ConverterMath}.</li>
 *   <li>Create side (FACING, shaft): a {@link GeneratingKineticBlockEntity} turning at the converted, integer, capped
 *       speed with a capacity derived from the high-speed side's speed.</li>
 * </ul>
 * Create speed updates re-propagate the whole Create network, so they are only pushed when the integer speed changes
 * and at most every {@link #MIN_UPDATE_INTERVAL_TICKS} ticks (going to 0 is applied immediately). Removing the block
 * runs Create's normal removal (detaches the kinetic network) and invalidates the high-speed network.
 */
public class HighSpeedConverterBlockEntity extends GeneratingKineticBlockEntity implements DrivetrainMemberHost {
    public static final int MIN_UPDATE_INTERVAL_TICKS = 10;
    /** Capacity changes smaller than this fraction are not pushed to Create (avoids network churn). */
    private static final double CAPACITY_UPDATE_FRACTION = 0.02;
    public static final double INERTIA_KG_M2 = 0.05;

    private int ratio = ConverterMath.DEFAULT_RATIO;
    /** Speed of the high-speed side, IE-RPM (server). */
    private double ieRpm;
    /** Current generated Create speed (unsigned), RPM. Persisted so Create sees the same value after reload. */
    private int createRpm;
    /** Per-RPM capacity reported to Create. */
    private float capacityPerRpm;
    /** Load currently applied to the high-speed side, N·m. */
    private double loadTorqueNm;
    private int ticksSinceUpdate;

    public HighSpeedConverterBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public int ratio() {
        return ratio;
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

    /** Cycles the ratio (server) and pushes the new speed right away. */
    public void cycleRatio() {
        ratio = ConverterMath.nextRatio(ratio);
        ticksSinceUpdate = MIN_UPDATE_INTERVAL_TICKS;
        setChanged();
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
        pushCreateSpeedIfNeeded();
        updateLoadFromCreate();
    }

    private void pushCreateSpeedIfNeeded() {
        int target = ConverterMath.createRpm(ieRpm, ratio, maxCreateRpm());
        float targetCapacity = (float) ConverterMath.capacityPerCreateRpm(ieRpm, target);
        boolean due = ticksSinceUpdate >= MIN_UPDATE_INTERVAL_TICKS;
        if (target != createRpm && (target == 0 || due)) {
            createRpm = target;
            capacityPerRpm = targetCapacity;
            ticksSinceUpdate = 0;
            updateGeneratedRotation();
            setChanged();
        } else if (createRpm != 0 && due && hasNetwork()
                && Math.abs(targetCapacity - capacityPerRpm) > CAPACITY_UPDATE_FRACTION * Math.max(capacityPerRpm, 1e-3f)) {
            capacityPerRpm = targetCapacity;
            ticksSinceUpdate = 0;
            notifyStressCapacityChange(calculateAddedStressCapacity());
            setChanged();
        }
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
        return convertToDirection(createRpm, getBlockState().getValue(DirectionalKineticBlock.FACING));
    }

    @Override
    public float calculateAddedStressCapacity() {
        lastCapacityProvided = capacityPerRpm;
        return capacityPerRpm;
    }

    // ---------------------------------------------------------------- high-speed side

    private final RotatingMember member = new RotatingMember() {
        @Override
        public double inertiaKgM2() {
            return INERTIA_KG_M2;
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
        tag.putInt("Ratio", ratio);
        tag.putDouble("IeRpm", ieRpm);
        tag.putInt("CreateRpm", createRpm);
        tag.putFloat("CapacityPerRpm", capacityPerRpm);
        super.write(tag, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        int stored = tag.getInt("Ratio");
        ratio = ConverterMath.isValidRatio(stored) ? stored : ConverterMath.DEFAULT_RATIO;
        ieRpm = Math.max(0, tag.getDouble("IeRpm"));
        createRpm = Math.max(0, tag.getInt("CreateRpm"));
        capacityPerRpm = Math.max(0, tag.getFloat("CapacityPerRpm"));
        super.read(tag, registries, clientPacket);
    }
}
