package net.alexthecreator.immersive_engines.api;

import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.api.drivetrain.DrivetrainMemberHost;
import net.alexthecreator.immersive_engines.api.drivetrain.DrivetrainNode;
import net.alexthecreator.immersive_engines.api.engine.EngineInfo;
import net.alexthecreator.immersive_engines.block.entity.MultiblockPartBlockEntity;
import net.alexthecreator.immersive_engines.simulation.drivetrain.HighSpeedNetworkManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.Optional;

/**
 * Entry point of the Immersive Engines API: world queries and the calls drivetrain blocks need. Everything an addon
 * may use lives in {@code api} and its sub-packages; other packages are internal and may change without notice.
 * See {@code api/package-info} for an overview.
 */
public final class ImmersiveEnginesApi {
    public static final String MOD_ID = ImmersiveEngines.MOD_ID;
    /** Raised when the API changes incompatibly. */
    public static final int VERSION = 1;

    private ImmersiveEnginesApi() {
    }

    /**
     * The engine at {@code pos}: its controller, or any formed part of its structure. Empty if there is none or the
     * part belongs to another multiblock.
     */
    public static Optional<EngineInfo> engineAt(BlockGetter level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof MultiblockPartBlockEntity part) {
            return part.controller() instanceof EngineInfo info ? Optional.of(info) : Optional.empty();
        }
        return be instanceof EngineInfo info ? Optional.of(info) : Optional.empty();
    }

    /**
     * Current speed of a high-speed drivetrain node, RPM (0 if it is not part of a drivetrain or not turning).
     * Builds the network on demand, so it is valid at any time of the tick.
     */
    public static double speedAt(ServerLevel level, DrivetrainNode node) {
        return HighSpeedNetworkManager.get(level).speedAt(node);
    }

    /** {@link #speedAt(ServerLevel, DrivetrainNode)} for group 0 (blocks with one rigid part). */
    public static double speedAt(ServerLevel level, BlockPos pos) {
        return speedAt(level, new DrivetrainNode(pos, 0));
    }

    /**
     * A drivetrain block at {@code pos} was placed, removed or changed its connections. Call from
     * {@code onPlace}/{@code onRemove} when the state actually changed; does nothing on the client.
     */
    public static void drivetrainChanged(Level level, BlockPos pos) {
        HighSpeedNetworkManager.onBlockChanged(level, pos);
    }

    /**
     * A {@link DrivetrainMemberHost} may be simulated this tick: call it from its server
     * tick, every tick. A member that is not touched in a tick freezes its whole network for that tick.
     *
     * @param memberPos position of the member's block entity
     * @param portNode  the node its port is on (usually {@code new DrivetrainNode(memberPos, 0)})
     */
    public static void touchMember(ServerLevel level, BlockPos memberPos, DrivetrainNode portNode) {
        HighSpeedNetworkManager.get(level).touch(memberPos, portNode);
    }
}
