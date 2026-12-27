package net.alexthecreator.immersive_engines.simulation.drivetrain;

import net.alexthecreator.immersive_engines.api.drivetrain.DrivetrainBlock;
import net.alexthecreator.immersive_engines.api.drivetrain.DrivetrainComponent;
import net.alexthecreator.immersive_engines.api.drivetrain.DrivetrainMemberHost;
import net.alexthecreator.immersive_engines.api.drivetrain.DrivetrainNode;
import net.alexthecreator.immersive_engines.api.drivetrain.DrivetrainPort;
import net.alexthecreator.immersive_engines.api.multiblock.PortSlot;
import net.alexthecreator.immersive_engines.block.entity.GearboxControllerBlockEntity;
import net.alexthecreator.immersive_engines.block.custom.EnginePortBlock;
import net.alexthecreator.immersive_engines.block.custom.EnginePortMode;
import net.alexthecreator.immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.immersive_engines.multiblock.IEMultiblocks;
import net.alexthecreator.immersive_engines.multiblock.MultiblockFormation;
import net.alexthecreator.immersive_engines.multiblock.StructureOrientation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Reads drivetrain components from a level. Never loads chunks: unloaded positions are reported as such.
 *
 * <p>Besides {@link DrivetrainBlock}s it models formed engines: the controller is a hub node (the engine member, no
 * faces) rigidly linked to every Engine Port of its structure that is in {@link EnginePortMode#POWER_OUTPUT} mode;
 * each such port connects through its outer face. All output ports of one engine are therefore the same crankshaft.
 */
final class LevelTopologyView implements NetworkTopology.View {
    private final Level level;

    LevelTopologyView(Level level) {
        this.level = level;
    }

    @Override
    public boolean isLoaded(BlockPos pos) {
        return level.isLoaded(pos);
    }

    @Override
    public @Nullable DrivetrainComponent componentAt(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof DrivetrainBlock block) {
            return block.drivetrainComponent(state, pos);
        }
        if (state.getBlock() instanceof EnginePortBlock) {
            return enginePort(pos, state);
        }
        if (MultiblockFormation.isFormed(state) && level.getBlockEntity(pos) instanceof EngineControllerBlockEntity engine
                && engine.engineType().hasShaftOutput()) { // an engine without shaft output is no drivetrain member
            return engineHub(engine);
        }
        if (MultiblockFormation.isFormed(state) && level.getBlockEntity(pos) instanceof GearboxControllerBlockEntity gearbox) {
            return gearboxHub(gearbox);
        }
        return null;
    }

    /** The controller: member node linked to its output ports. */
    private DrivetrainComponent engineHub(EngineControllerBlockEntity engine) {
        List<DrivetrainNode> links = new ArrayList<>();
        for (PortSlot slot : IEMultiblocks.portSlots(engine.definition())) {
            BlockPos portPos = StructureOrientation.toWorld(engine.getBlockPos(), engine.facing(), slot.offset());
            if (level.isLoaded(portPos) && isFormedOutputPort(level.getBlockState(portPos))) {
                links.add(new DrivetrainNode(portPos, 0));
            }
        }
        return new DrivetrainComponent(List.of(), engine.engine().definition().redlineRpm(), engine.getBlockPos(), links);
    }

    /** A formed output port: its outer face, linked to its engine's hub. */
    private @Nullable DrivetrainComponent enginePort(BlockPos pos, BlockState state) {
        if (isGearboxPort(pos, state)) { // gearbox ports connect in any mode
            GearboxControllerBlockEntity gearbox = EnginePortBlock.gearboxOwner(level, pos, state);
            return gearbox == null ? null : gearboxPort(pos, gearbox);
        }
        if (!isFormedOutputPort(state)) {
            return null;
        }
        EngineControllerBlockEntity engine = EnginePortBlock.owner(level, pos, state);
        if (engine == null || !engine.engineType().hasShaftOutput()) {
            return null;
        }
        for (PortSlot slot : IEMultiblocks.portSlots(engine.definition())) {
            if (StructureOrientation.toWorld(engine.getBlockPos(), engine.facing(), slot.offset()).equals(pos)) {
                Direction side = slot.outward().resolve(engine.facing());
                return new DrivetrainComponent(List.of(new DrivetrainPort(side, 0, 1.0)),
                        engine.engine().definition().redlineRpm(), null,
                        List.of(new DrivetrainNode(engine.getBlockPos(), 0)));
            }
        }
        return null;
    }

    /**
     * Gearbox controller: the input-side member node (input speed, gear inertia, loss and clutch reaction), rigidly
     * linked to the input port only. The output port is a separate member on its own network; the clutch couples the
     * two by torque (see {@link GearboxControllerBlockEntity}), so the ratio is not part of the topology.
     */
    private DrivetrainComponent gearboxHub(GearboxControllerBlockEntity gearbox) {
        BlockPos input = gearbox.inputPos();
        List<DrivetrainNode> links = level.isLoaded(input) && isGearboxPort(input, level.getBlockState(input))
                ? List.of(new DrivetrainNode(input, 0)) : List.of();
        return new DrivetrainComponent(List.of(), NetworkTopology.NO_LIMIT, gearbox.getBlockPos(), links);
    }

    /** Port on a gearbox end face: input = linked to the controller node; output = its own member (clutch output). */
    private @Nullable DrivetrainComponent gearboxPort(BlockPos pos, GearboxControllerBlockEntity gearbox) {
        if (pos.equals(gearbox.inputPos())) {
            return new DrivetrainComponent(List.of(new DrivetrainPort(gearbox.inputSide(), 0, 1.0)),
                    NetworkTopology.NO_LIMIT, null, List.of(new DrivetrainNode(gearbox.getBlockPos(), 0)));
        }
        if (pos.equals(gearbox.outputPos())) {
            return new DrivetrainComponent(List.of(new DrivetrainPort(gearbox.outputSide(), 0, 1.0)),
                    NetworkTopology.NO_LIMIT, pos, List.of());
        }
        return null;
    }

    /**
     * The block entity / object that owns the rotating member at {@code pos}: a {@link DrivetrainMemberHost} block entity,
     * or the output port of a formed gearbox (whose member lives in the gearbox controller). Null if none.
     */
    @Nullable DrivetrainMemberHost memberHost(BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof DrivetrainMemberHost host) {
            return host;
        }
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof EnginePortBlock) {
            GearboxControllerBlockEntity gearbox = EnginePortBlock.gearboxOwner(level, pos, state);
            if (gearbox != null && pos.equals(gearbox.outputPos())) {
                return gearbox.outputHost();
            }
        }
        return null;
    }

    private boolean isGearboxPort(BlockPos pos, BlockState state) {
        return state.getBlock() instanceof EnginePortBlock && EnginePortBlock.isGearboxPiece(level, pos, state);
    }

    private static boolean isFormedOutputPort(BlockState state) {
        return state.getBlock() instanceof EnginePortBlock && MultiblockFormation.isFormed(state)
                && state.getValue(EnginePortBlock.MODE) == EnginePortMode.POWER_OUTPUT;
    }
}
