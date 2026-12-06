package net.alexthecreator.create_aeronautics_immersive_engines.client;

import dev.ryanhcode.sable.Sable;
import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.network.MultiblockProblemsPayload;
import net.createmod.catnip.outliner.Outliner;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * CLIENT ONLY. Shows the blocks that keep a multiblock from forming with Create's outliner (the selection boxes Create
 * uses): green = missing (empty position), red = wrong block or wrong way round. Shown for {@link #DURATION_TICKS}
 * after a failed form attempt; replaced by the next attempt at the same controller and cleared when it forms.
 *
 * <p>On an Aeronautics ship the positions are inside the ship's plot; each tick they are mapped to the ship's current
 * place in the world (Sable's projectOutOfSubLevel), so the boxes follow a moving ship. The boxes stay axis-aligned
 * (Create's outliner cannot rotate them), so on a tilted ship they surround the block rather than match it exactly.
 */
@EventBusSubscriber(modid = CreateAeronauticsImmersiveEngines.MOD_ID, value = Dist.CLIENT)
public final class MultiblockProblemHighlights {
    static final int DURATION_TICKS = 100;
    private static final int GREEN = 0x8CBA51; // Create's PonderPalette.GREEN
    private static final int RED = 0xFF5D6C;   // Create's PonderPalette.RED

    private record Highlight(List<BlockPos> missing, List<BlockPos> wrong, int[] ticksLeft) {
    }

    private static final Map<BlockPos, Highlight> ACTIVE = new HashMap<>();

    private MultiblockProblemHighlights() {
    }

    public static void show(MultiblockProblemsPayload payload) {
        clear(payload.controller());
        if (!payload.missing().isEmpty() || !payload.wrong().isEmpty()) {
            ACTIVE.put(payload.controller(), new Highlight(payload.missing(), payload.wrong(), new int[]{DURATION_TICKS}));
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            ACTIVE.clear();
            return;
        }
        var iterator = ACTIVE.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            Highlight highlight = entry.getValue();
            if (--highlight.ticksLeft()[0] < 0) {
                iterator.remove(); // the outlines fade out by themselves once no longer refreshed
                continue;
            }
            outline(level, entry.getKey(), "missing", highlight.missing(), GREEN);
            outline(level, entry.getKey(), "wrong", highlight.wrong(), RED);
        }
    }

    private static void outline(ClientLevel level, BlockPos controller, String kind, List<BlockPos> positions, int color) {
        for (BlockPos pos : positions) {
            Vec3 centre = Sable.HELPER.projectOutOfSubLevel(level, Vec3.atCenterOf(pos));
            AABB box = AABB.ofSize(centre, 1, 1, 1).inflate(1 / 32.0);
            Outliner.getInstance().showAABB(slot(controller, kind, pos), box)
                    .colored(color)
                    .lineWidth(1 / 16F);
        }
    }

    private static void clear(BlockPos controller) {
        Highlight old = ACTIVE.remove(controller);
        if (old != null) {
            old.missing().forEach(pos -> Outliner.getInstance().remove(slot(controller, "missing", pos)));
            old.wrong().forEach(pos -> Outliner.getInstance().remove(slot(controller, "wrong", pos)));
        }
    }

    private static Object slot(BlockPos controller, String kind, BlockPos pos) {
        return List.of(CreateAeronauticsImmersiveEngines.MOD_ID, controller, kind, pos);
    }
}
