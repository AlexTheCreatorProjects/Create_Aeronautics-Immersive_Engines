package net.alexthecreator.create_aeronautics_immersive_engines.network;

import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.ModMultiblocks;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.MultiblockFormation;
import net.alexthecreator.create_aeronautics_immersive_engines.multiblock.StructureOrientation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * Reads drivetrain components from a level. Never loads chunks: unloaded positions are reported as such.
 * Besides {@link DrivetrainBlock}s it recognizes formed engines' output ports (see {@link ModMultiblocks#outputPort}).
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
        if (MultiblockFormation.isFormed(state) && ModMultiblocks.isOutputPortBlock(state.getBlock())) {
            return enginePort(pos, state);
        }
        return null;
    }

    /** The output port of the formed engine owning this block, if this block is that engine's port member. */
    private @Nullable NetworkTopology.Component enginePort(BlockPos pos, BlockState state) {
        if (!(MultiblockFormation.findOwner(level, pos, state, null) instanceof MultiblockFormation.OwnerLookup.Found found)
                || !(found.controller() instanceof EngineControllerBlockEntity engine)) {
            return null;
        }
        Optional<ModMultiblocks.OutputPort> port = ModMultiblocks.outputPort(engine.definition());
        if (port.isEmpty()) {
            return null;
        }
        Direction facing = engine.facing();
        if (!StructureOrientation.toWorld(found.controllerPos(), facing, port.get().memberOffset()).equals(pos)) {
            return null; // same block type, but not the port position
        }
        Direction side = port.get().side().resolve(facing);
        return new NetworkTopology.Component(List.of(new NetworkTopology.Port(side, 0, 1.0)),
                engine.engine().definition().redlineRpm(), found.controllerPos());
    }
}
