package net.alexthecreator.immersive_engines.compat.powergrid;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.custom.AlternatorBlock;
import net.alexthecreator.immersive_engines.block.entity.IEBlockEntities;
import net.alexthecreator.immersive_engines.simulation.drivetrain.AnalyzerInfoProvider;
import net.alexthecreator.immersive_engines.simulation.drivetrain.DrivetrainMemberHost;
import net.alexthecreator.immersive_engines.simulation.drivetrain.HighSpeedNetworkManager;
import net.alexthecreator.immersive_engines.simulation.drivetrain.NetworkTopology;
import net.alexthecreator.immersive_engines.simulation.drivetrain.RotatingMember;
import net.alexthecreator.immersive_engines.simulation.electric.AlternatorModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.patryk3211.powergrid.electricity.base.ElectricBehaviour;
import org.patryk3211.powergrid.electricity.base.IElectric;
import org.patryk3211.powergrid.electricity.base.IElectricEntity;
import org.patryk3211.powergrid.electricity.base.ITerminalPlacement;
import org.patryk3211.powergrid.electricity.base.ThermalBehaviour;
import org.patryk3211.powergrid.electricity.sim.node.IElectricNode;
import org.patryk3211.powergrid.electricity.sim.node.VoltageSourceCoupling;

import java.util.List;
import java.util.Locale;

/**
 * Alternator block entity (loaded only with Create: Power Grid; APIs verified against Power Grid 0.6.2 NeoForge 1.21.1).
 * Both a high-speed drivetrain member and a Power Grid electrical source; the numbers are in {@link AlternatorModel}.
 *
 * <p><b>Circuit:</b> two terminals (+ = 0, − = 1, front face, any wire) with a Power Grid {@link VoltageSourceCoupling}
 * between them — the same element Power Grid's batteries and creative source use. Its voltage is the regulated EMF, its
 * series resistance the internal resistance while the rectifier conducts and {@link AlternatorModel#BLOCKING_OHM} (with
 * 0 V) while it blocks.
 *
 * <p><b>Coupling the two solvers</b> (one tick of lag each way, each tick's energy counted once): every server tick this
 * block entity first reads the electrical result Power Grid solved with the EMF it set last tick (current, terminal
 * voltage), turns it into heat (Power Grid's {@link ThermalBehaviour}) and into the shaft torque for the next drivetrain
 * step ({@code (E/ω)·I/η}, using the speed that EMF was computed from, so torque × ω = E·I/η exactly), then sets the
 * next EMF from the drivetrain's latest speed and decides the rectifier state. An electrical load therefore brakes the
 * engine; more demand than the engine can deliver slows and can stall it.
 */
public class AlternatorBlockEntity extends SmartBlockEntity implements DrivetrainMemberHost, AnalyzerInfoProvider,
        IElectricEntity, IElectric {
    private static final String KEY = "message." + ImmersiveEngines.MOD_ID + ".alternator.";

    private ElectricBehaviour electricBehaviour;
    @Nullable
    private ThermalBehaviour thermalBehaviour;
    @Nullable
    private VoltageSourceCoupling source;
    @Nullable
    private IElectricNode positive;
    @Nullable
    private IElectricNode negative;

    private double rpm;
    private boolean conducting;
    /** EMF set for the solve now running, and the shaft speed it was computed from. */
    private double appliedEmf;
    private double emfRpm;
    /** Readings of the last solve. */
    private double outputCurrent;
    private double terminalVoltage;
    private AlternatorModel.Powers powers = AlternatorModel.powers(0, 0);
    /** Torque the electrical load puts on the shaft for the next drivetrain step. */
    private double loadTorqueNm;

    public AlternatorBlockEntity(BlockPos pos, BlockState state) {
        super(IEBlockEntities.ALTERNATOR.get(), pos, state);
    }

    // ---------------------------------------------------------------- behaviours / circuit

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        electricBehaviour = new ElectricBehaviour(this);
        behaviours.add(electricBehaviour);
        thermalBehaviour = ThermalBehaviour.forMaxPower(this, (float) AlternatorModel.THERMAL_MASS_J_PER_C,
                (float) AlternatorModel.CONTINUOUS_HEAT_W);
        if (thermalBehaviour != null) {
            behaviours.add(thermalBehaviour);
        }
    }

    @Override
    public void buildCircuit(CircuitBuilder builder) {
        builder.setTerminalCount(2);
        positive = builder.terminalNode(0);
        negative = builder.terminalNode(1);
        source = new VoltageSourceCoupling(positive, negative, (float) AlternatorModel.BLOCKING_OHM);
        builder.add(source);
        conducting = false;
        appliedEmf = 0;
    }

    @Override
    public void tick() {
        if (level instanceof ServerLevel serverLevel) {
            HighSpeedNetworkManager.get(serverLevel).touch(worldPosition, new NetworkTopology.NodeKey(worldPosition, 0));
            electricalTick();
        }
        super.tick();
    }

    @Override
    public void remove() {
        super.remove();
        if (electricBehaviour != null) {
            electricBehaviour.remove();
        }
    }

    private void electricalTick() {
        if (source == null || positive == null || negative == null) {
            return;
        }
        // 1. Result of the solve that used appliedEmf (Power Grid's sign: a supplying source has negative current).
        double current = conducting ? -source.getCurrent() : 0;
        double volts = positive.getVoltage() - negative.getVoltage();
        if (!Double.isFinite(current) || !Double.isFinite(volts)) {
            current = 0;
            volts = 0;
        }
        outputCurrent = current;
        terminalVoltage = volts;
        powers = AlternatorModel.powers(conducting ? appliedEmf : 0, current);
        loadTorqueNm = AlternatorModel.torqueNm(conducting ? appliedEmf : 0, current, emfRpm);
        if (thermalBehaviour != null && powers.heatW() > 0) {
            thermalBehaviour.applyTickPower(powers.heatW());
        }

        // 2. Next solve: EMF from the latest shaft speed, rectifier state from what was measured.
        double emf = AlternatorModel.emf(rpm);
        boolean next = AlternatorModel.conducting(conducting, emf, volts, current);
        if (next != conducting) {
            conducting = next;
            source.setResistance((float) (next ? AlternatorModel.INTERNAL_OHM : AlternatorModel.BLOCKING_OHM));
        }
        appliedEmf = conducting ? emf : 0;
        emfRpm = rpm;
        source.setVoltage(appliedEmf);
    }

    // ---------------------------------------------------------------- drivetrain member

    private final RotatingMember member = new RotatingMember() {
        @Override
        public double inertiaKgM2() {
            return AlternatorModel.INERTIA_KG_M2;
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
            return currentRpm > 0 ? loadTorqueNm + AlternatorModel.FRICTION_NM : 0;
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

    // ---------------------------------------------------------------- readouts

    public double rpm() {
        return rpm;
    }

    public double outputCurrent() {
        return outputCurrent;
    }

    public double terminalVoltage() {
        return terminalVoltage;
    }

    public AlternatorModel.Powers powers() {
        return powers;
    }

    public double loadTorqueNm() {
        return loadTorqueNm;
    }

    public boolean isConducting() {
        return conducting;
    }

    public float temperature() {
        return thermalBehaviour == null ? Float.NaN : thermalBehaviour.getTemperature();
    }

    @Override
    public void addAnalyzerLines(List<Component> lines) {
        lines.add(Component.translatable(KEY + "emf", fmt(AlternatorModel.emf(rpm)), Math.round(rpm),
                Math.round(AlternatorModel.REGULATION_RPM)));
        lines.add(Component.translatable(KEY + "output", fmt(terminalVoltage), fmtSmall(outputCurrent), fmtSmall(powers.loadW())));
        lines.add(Component.translatable(KEY + "shaft", fmt(loadTorqueNm), fmt(powers.mechanicalW())));
        lines.add(Component.translatable(conducting ? KEY + "conducting" : KEY + "blocking"));
        float t = temperature();
        if (!Float.isNaN(t)) {
            lines.add(Component.translatable(KEY + "temperature", fmt(t)));
        }
    }

    /** Small values (a 120 V bulb on 14 V draws ≈ 0.03 A) get more decimals so they do not read as 0.0. */
    private static String fmtSmall(double value) {
        return String.format(Locale.ROOT, Math.abs(value) < 1 ? "%.3f" : "%.1f", value);
    }

    private static String fmt(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    // ---------------------------------------------------------------- terminals

    @Override
    public int terminalCount() {
        return 2;
    }

    @Override
    public @Nullable ITerminalPlacement terminal(BlockState state, int index) {
        if (index < 0 || index > 1 || !state.hasProperty(AlternatorBlock.FACING)) {
            return null;
        }
        return ElectricEnginePortBlockEntity.terminalBox(state.getValue(AlternatorBlock.FACING), index);
    }

    /** Any Power Grid wire: it is a power source (up to ≈ 100 A), not a small device. */
    @Override
    public boolean accepts(ItemStack wireStack) {
        return true;
    }

    // ---------------------------------------------------------------- persistence

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putDouble("Rpm", rpm);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        rpm = Math.max(0, tag.getDouble("Rpm"));
    }
}
