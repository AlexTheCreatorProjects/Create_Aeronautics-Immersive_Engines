package net.alexthecreator.create_aeronautics_immersive_engines.multiblock;

import dev.ryanhcode.sable.Sable;
import net.alexthecreator.create_aeronautics_immersive_engines.network.MultiblockProblemsPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/** Player feedback for form attempts, shared by all multiblock controllers (server side). */
public final class FormFeedback {
    private FormFeedback() {
    }

    /**
     * The position to show the player: on an Aeronautics ship, block positions are inside the ship's far-away plot
     * (millions of blocks out), so they are mapped to where that block currently is in the world.
     */
    public static BlockPos shown(Level level, BlockPos pos) {
        return BlockPos.containing(Sable.HELPER.projectOutOfSubLevel(level, Vec3.atCenterOf(pos)));
    }

    /**
     * After a form attempt: highlights every wrong (red) or missing (green) block for the player, or clears the
     * highlight when the structure formed ({@code formed}).
     */
    public static void highlight(Player player, Level level, BlockPos controller, MultiblockDefinition def, boolean formed) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        List<BlockPos> missing = new ArrayList<>();
        List<BlockPos> wrong = new ArrayList<>();
        if (!formed) {
            for (MultiblockFormation.Problem problem : MultiblockFormation.problems(level, controller, def)) {
                (problem.missing() ? missing : wrong).add(problem.pos());
            }
        }
        PacketDistributor.sendToPlayer(serverPlayer, new MultiblockProblemsPayload(controller, missing, wrong));
    }
}
