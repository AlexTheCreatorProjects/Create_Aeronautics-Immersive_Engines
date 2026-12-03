package net.alexthecreator.create_aeronautics_immersive_engines.network;

import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.GearboxCasingBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.GearboxControllerBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.EnginePortBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.EnginePortMode;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.IEMultiblocks;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.MultiblockFormation;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.StructureOrientation;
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
    public @Nullable NetworkTopology.Component componentAt(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof DrivetrainBlock block) {
            return block.drivetrainComponent(state, pos);
        }
        if (state.getBlock() instanceof EnginePortBlock) {
            return enginePort(pos, state);
        }
        if (MultiblockFormation.isFormed(state) && level.getBlockEntity(pos) instanceof EngineControllerBlockEntity engine) {
            return engineHub(engine);
        }
        if (state.getBlock() instanceof GearboxCasingBlock) {
            return gearboxConnection(pos, state);
        }
        if (MultiblockFormation.isFormed(state) && level.getBlockEntity(pos) instanceof GearboxControllerBlockEntity gearbox) {
            return gearboxHub(gearbox);
        }
        return null;
    }

    /** The controller: member node linked to its output ports. */
    private NetworkTopology.Component engineHub(EngineControllerBlockEntity engine) {
        List<NetworkTopology.NodeKey> links = new ArrayList<>();
        for (IEMultiblocks.PortSlot slot : IEMultiblocks.portSlots(engine.definition())) {
            BlockPos portPos = StructureOrientation.toWorld(engine.getBlockPos(), engine.facing(), slot.offset());
            if (level.isLoaded(portPos) && isFormedOutputPort(level.getBlockState(portPos))) {
                links.add(new NetworkTopology.NodeKey(portPos, 0));
            }
        }
        return new NetworkTopology.Component(List.of(), engine.engine().definition().redlineRpm(), engine.getBlockPos(), links);
    }

    /** A formed output port: its outer face, linked to its engine's hub. */
    private @Nullable NetworkTopology.Component enginePort(BlockPos pos, BlockState state) {
        if (!isFormedOutputPort(state)) {
            return null;
        }
        EngineControllerBlockEntity engine = EnginePortBlock.owner(level, pos, state);
        if (engine == null) {
            return null;
        }
        for (IEMultiblocks.PortSlot slot : IEMultiblocks.portSlots(engine.definition())) {
            if (StructureOrientation.toWorld(engine.getBlockPos(), engine.facing(), slot.offset()).equals(pos)) {
                Direction side = slot.outward().resolve(engine.facing());
                return new NetworkTopology.Component(List.of(new NetworkTopology.Port(side, 0, 1.0)),
                        engine.engine().definition().redlineRpm(), null,
                        List.of(new NetworkTopology.NodeKey(engine.getBlockPos(), 0)));
            }
        }
        return null;
    }

    /**
     * Gearbox controller: member node (input speed, gear inertia and loss), rigidly linked to the input and output
     * connections. No faces of its own.
     */
    private NetworkTopology.Component gearboxHub(GearboxControllerBlockEntity gearbox) {
        List<NetworkTopology.NodeKey> links = new ArrayList<>(2);
        for (BlockPos io : List.of(gearbox.inputPos(), gearbox.outputPos())) {
            if (level.isLoaded(io) && GearboxCasingBlock.isFormedShaftPiece(level.getBlockState(io))) {
                links.add(new NetworkTopology.NodeKey(io, 0));
            }
        }
        return new NetworkTopology.Component(List.of(), GearboxControllerBlockEntity.SAFE_RPM, gearbox.getBlockPos(), links);
    }

    /**
     * Centre of a gearbox end face: one port on its outer face, linked to the hub. The output port's speed factor is
     * the gear ratio (face speed = ratio × input speed); the input port is 1:1. Other casings are not connectable.
     */
    private @Nullable NetworkTopology.Component gearboxConnection(BlockPos pos, BlockState state) {
        if (!GearboxCasingBlock.isFormedShaftPiece(state)) {
            return null;
        }
        GearboxControllerBlockEntity gearbox = GearboxCasingBlock.owner(level, pos, state);
        if (gearbox == null) {
            return null;
        }
        boolean input = state.getValue(MultiblockFormation.PIECE) == GearboxCasingBlock.PIECE_INPUT;
        if (!pos.equals(input ? gearbox.inputPos() : gearbox.outputPos())) {
            return null;
        }
        NetworkTopology.Port port = new NetworkTopology.Port(input ? gearbox.inputSide() : gearbox.outputSide(), 0,
                input ? 1.0 : gearbox.ratio());
        return new NetworkTopology.Component(List.of(port), GearboxControllerBlockEntity.SAFE_RPM, null,
                List.of(new NetworkTopology.NodeKey(gearbox.getBlockPos(), 0)));
    }

    private static boolean isFormedOutputPort(BlockState state) {
        return state.getBlock() instanceof EnginePortBlock && MultiblockFormation.isFormed(state)
                && state.getValue(EnginePortBlock.MODE) == EnginePortMode.POWER_OUTPUT;
    }
}
