package net.alexthecreator.create_aeronautics_immersive_engines.block.entity;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.engine.EngineUnits;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.DrivetrainMemberHost;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.HighSpeedNetworkManager;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.NetworkTopology;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain.RotatingMember;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * TESTING consumer: a constant-torque brake. While turning it resists with the set torque (N·m, at its own port);
 * at rest it holds until the drive exceeds it. Absorbed power = brake torque × ω. Small own inertia.
 */
public class CreativeDynamometerBlockEntity extends BlockEntity implements DrivetrainMemberHost {
    public static final String MSG_READING = "message." + CreateAeronauticsImmersiveEngines.MOD_ID + ".dynamometer.reading";
    public static final double STEP_NM = 20;
    public static final double MAX_NM = 400;
    public static final double INERTIA_KG_M2 = 0.05;

    private double brakeNm;
    private double rpm;

    public CreativeDynamometerBlockEntity(BlockPos pos, BlockState state) {
        super(IEBlockEntities.CREATIVE_DYNAMOMETER.get(), pos, state);
    }

    public void serverTick() {
        if (level instanceof ServerLevel serverLevel) {
            HighSpeedNetworkManager.get(serverLevel).touch(worldPosition, new NetworkTopology.NodeKey(worldPosition, 0));
        }
    }

    public double brakeNm() {
        return brakeNm;
    }

    public double rpm() {
        return rpm;
    }

    public void setBrakeNm(double brakeNm) {
        this.brakeNm = Math.max(0, Math.min(MAX_NM, brakeNm));
        setChanged();
    }

    public void adjustBrake(boolean down) {
        setBrakeNm(brakeNm + (down ? -STEP_NM : STEP_NM));
    }

    /** Torque currently absorbed, N·m (the brake only acts while turning). */
    public double absorbedTorqueNm() {
        return rpm > 0 ? brakeNm : 0;
    }

    public void sendReading(Player player) {
        double kw = EngineUnits.powerWatts(absorbedTorqueNm(), rpm) / 1000.0;
        player.displayClientMessage(Component.translatable(MSG_READING, Math.round(brakeNm), Math.round(rpm),
                String.format(java.util.Locale.ROOT, "%.1f", kw)), true);
    }

    private final RotatingMember member = new RotatingMember() {
        @Override
        public double inertiaKgM2() {
            return INERTIA_KG_M2;
        }

        @Override
        public double rpm() {
            return rpm;
        }

        @Override
        public boolean isAtRest() {
            return rpm == 0;
        }

        @Override
        public void beginStep() {
        }

        @Override
        public double driveTorqueNm(double currentRpm) {
            return 0;
        }

        @Override
        public double resistTorqueNm(double currentRpm) {
            return currentRpm > 0 ? brakeNm : 0;
        }

        @Override
        public void afterSubstep(double rpmAfter, double dtSeconds, double shaftTorqueNm) {
        }

        @Override
        public void endStep(double finalRpm) {
            rpm = finalRpm < 0.5 ? 0 : finalRpm;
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

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putDouble("BrakeNm", brakeNm);
        tag.putDouble("Rpm", rpm);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        brakeNm = Math.max(0, Math.min(MAX_NM, tag.getDouble("BrakeNm")));
        rpm = Math.max(0, tag.getDouble("Rpm"));
    }
}
