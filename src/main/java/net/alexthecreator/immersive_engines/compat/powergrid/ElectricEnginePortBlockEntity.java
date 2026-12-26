package net.alexthecreator.immersive_engines.compat.powergrid;

import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.alexthecreator.immersive_engines.block.custom.EnginePortBlock;
import net.alexthecreator.immersive_engines.block.custom.EnginePortMode;
import net.alexthecreator.immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.immersive_engines.block.entity.EnginePortBlockEntity;
import net.alexthecreator.immersive_engines.block.entity.IEBlockEntities;
import net.alexthecreator.immersive_engines.multiblock.MultiblockFormation;
import net.alexthecreator.immersive_engines.simulation.electric.StarterCircuit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;
import org.patryk3211.powergrid.electricity.base.ElectricBehaviour;
import org.patryk3211.powergrid.electricity.base.IDecoratedTerminal;
import org.patryk3211.powergrid.electricity.base.IElectric;
import org.patryk3211.powergrid.electricity.base.IElectricEntity;
import org.patryk3211.powergrid.electricity.base.ITerminalPlacement;
import org.patryk3211.powergrid.electricity.base.TerminalBoundingBox;
import org.patryk3211.powergrid.electricity.base.ThermalBehaviour;
import org.patryk3211.powergrid.electricity.sim.ElectricWire;
import org.patryk3211.powergrid.electricity.sim.SwitchedWire;

import java.util.List;
import net.minecraft.network.chat.Component;

/**
 * Engine Port wired directly into Create: Power Grid (loaded only when Power Grid is installed, see
 * {@link PowerGridCompat}). APIs verified against Power Grid 0.6.2 (NeoForge 1.21.1): modelled on its own
 * {@code ElectricBlockEntity} / {@code HeaterBlockEntity}, which this class cannot extend (it must stay an Engine Port).
 *
 * <p><b>Terminals:</b> two light-wire terminals (+ / −, Power Grid's default "devices take light wires" rule) on the
 * outer face of a <b>formed</b> port in <b>ENERGY_INPUT</b> mode, at the bottom corners left and right of the stub.
 * In any other state there are no terminals, and wires still attached are dropped (mode change, unforming).
 *
 * <p><b>Circuit:</b> the 12 V starter circuit of {@link StarterCircuit} — a {@link SwitchedWire} of
 * {@link StarterCircuit#CHARGER_OHM} (plus the always-connected relay coil, {@link StarterCircuit#COIL_OHM}) between the
 * terminals; the switch is the relay. Each server tick (after Power
 * Grid solved the previous one): the drawn power goes into the engine's starter buffer (FE on this mod's own
 * physical scale {@link StarterCircuit#JOULES_PER_FE}, capped at its rating), the rest and the coil power are heat for
 * Power Grid's {@link ThermalBehaviour}; then the relay is set for the
 * next tick from the terminal voltage and whether the engine can take energy. Too much voltage overheats the port and
 * Power Grid destroys it (explosion if its {@code explosiveDeconstruction} config is on), which unforms the engine.
 */
public class ElectricEnginePortBlockEntity extends EnginePortBlockEntity implements IElectricEntity, IElectric {
    private ElectricBehaviour electricBehaviour;
    @Nullable
    private ThermalBehaviour thermalBehaviour;
    @Nullable
    private SwitchedWire starter;
    @Nullable
    private ElectricWire coil;
    /** Whether the port offered terminals last tick; losing them drops the attached wires. */
    private boolean wasUsable = true;
    private boolean relayClosed;
    private double carryFe;

    // Outer face cache (terminal() is called often, e.g. for hover highlights); keyed by the block state.
    @Nullable
    private BlockState outerFaceFor;
    @Nullable
    private Direction outerFace;

    public ElectricEnginePortBlockEntity(BlockPos pos, BlockState state) {
        super(IEBlockEntities.ENGINE_PORT.get(), pos, state);
    }

    // ---------------------------------------------------------------- behaviours (as Power Grid's ElectricBlockEntity)

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        electricBehaviour = new ElectricBehaviour(this);
        behaviours.add(electricBehaviour);
        // Null when Power Grid's "overheating" config is off: then over-voltage only wastes power.
        thermalBehaviour = ThermalBehaviour.forMaxPower(this, (float) StarterCircuit.THERMAL_MASS_J_PER_C,
                (float) StarterCircuit.CONTINUOUS_HEAT_W);
        if (thermalBehaviour != null) {
            behaviours.add(thermalBehaviour);
        }
    }

    @Override
    public void buildCircuit(CircuitBuilder builder) {
        builder.setTerminalCount(2);
        coil = builder.connect((float) StarterCircuit.COIL_OHM, builder.terminalNode(0), builder.terminalNode(1));
        starter = builder.connectSwitch((float) StarterCircuit.CHARGER_OHM, builder.terminalNode(0), builder.terminalNode(1), false);
        relayClosed = false;
    }

    @Override
    public void tick() {
        if (level != null && (!level.isClientSide || isVirtual())) {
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

    // ---------------------------------------------------------------- starter circuit

    private boolean usable(BlockState state) {
        return state.getBlock() instanceof EnginePortBlock && MultiblockFormation.isFormed(state)
                && !EnginePortBlock.isGearboxPiece(level, worldPosition, state) && state.getValue(EnginePortBlock.MODE) == EnginePortMode.ENERGY_INPUT;
    }

    private void electricalTick() {
        if (starter == null || level == null) {
            return;
        }
        BlockState state = getBlockState();
        boolean usable = usable(state);
        if (wasUsable && !usable && electricBehaviour != null) {
            // Mode cycled away from energy input or the engine unformed: the terminals are gone, so are the wires
            // (they drop as items, as when the block is broken).
            electricBehaviour.breakConnections();
        }
        wasUsable = usable;
        EngineControllerBlockEntity engine = usable ? EnginePortBlock.owner(level, worldPosition, state) : null;
        IEnergyStorage buffer = engine == null ? null : engine.energyStorage();
        boolean converged = starter.isConverged();

        double heatWatts = converged && coil != null ? Math.abs(coil.power()) : 0;
        if (relayClosed && converged) {
            double watts = Math.abs(starter.power());
            int acceptable = buffer == null ? 0 : buffer.receiveEnergy(Integer.MAX_VALUE, true);
            StarterCircuit.Split split = StarterCircuit.split(watts, acceptable, carryFe);
            if (split.fe() > 0 && buffer != null) {
                buffer.receiveEnergy(split.fe(), false);
            }
            carryFe = split.carryFe();
            heatWatts += split.heatWatts();
        }

        if (thermalBehaviour != null && heatWatts > 0) {
            thermalBehaviour.applyTickPower(heatWatts);
        }
        boolean canAccept = buffer != null && buffer.receiveEnergy(1, true) > 0;
        double volts = converged ? starter.potentialDifference() : 0;
        boolean next = StarterCircuit.relayClosed(relayClosed, volts, canAccept);
        if (next != relayClosed) {
            relayClosed = next;
            starter.setState(next);
            if (!next) {
                carryFe = 0;
            }
        }
    }

    /** For GameTests and goggles-style readouts: relay state of the starter circuit. */
    public boolean isRelayClosed() {
        return relayClosed;
    }

    /** Port temperature in °C (Power Grid thermal model), or NaN when Power Grid's overheating is off. */
    public float temperature() {
        return thermalBehaviour == null ? Float.NaN : thermalBehaviour.getTemperature();
    }

    // ---------------------------------------------------------------- terminals (IElectric)

    @Override
    public int terminalCount() {
        return 2;
    }

    @Override
    public @Nullable ITerminalPlacement terminal(BlockState state, int index) {
        if (level == null || index < 0 || index > 1 || !usable(state)) {
            return null;
        }
        if (outerFaceFor != state) {
            outerFaceFor = state;
            outerFace = EnginePortBlock.outerFace(level, worldPosition, state);
        }
        return outerFace == null ? null : terminalBox(outerFace, index);
    }

    /**
     * Terminal boxes (model pixels) at the bottom corners of the outer face, 1 px proud of the formed casing face
     * (which is inset 1 px: casing box 1..15 across the stub axis), left/right of the stub.
     */
    static TerminalBoundingBox terminalBox(Direction outer, int index) {
        boolean positive = index == 0;
        double a1 = positive ? 1.5 : 11.5;
        double a2 = positive ? 4.5 : 14.5;
        double y1 = 1;
        double y2 = 4;
        TerminalBoundingBox box = switch (outer) {
            case EAST -> new TerminalBoundingBox(name(positive), 14.5, y1, a1, 16, y2, a2);
            case WEST -> new TerminalBoundingBox(name(positive), 0, y1, 16 - a2, 1.5, y2, 16 - a1);
            case SOUTH -> new TerminalBoundingBox(name(positive), 16 - a2, y1, 14.5, 16 - a1, y2, 16);
            default -> new TerminalBoundingBox(name(positive), a1, y1, 0, a2, y2, 1.5); // NORTH (UP/DOWN never occur)
        };
        return box.withColor(positive ? IDecoratedTerminal.RED : IDecoratedTerminal.BLUE);
    }

    private static Component name(boolean positive) {
        return positive ? IDecoratedTerminal.POSITIVE : IDecoratedTerminal.NEGATIVE;
    }
}
