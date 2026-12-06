package net.alexthecreator.create_aeronautics_immersive_engines.client;

import dev.ryanhcode.sable.Sable;
import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.network.MultiblockProblemsPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * CLIENT ONLY. Shows the blocks that keep a multiblock from forming as particle outlines (dust along the 12 block edges):
 * green = missing (empty position), red = wrong block or wrong way round. Shown for {@link #DURATION_TICKS} after a
 * failed form attempt; replaced by the next attempt at the same controller.
 *
 * <p>On an Aeronautics ship the positions are inside the ship's plot; every edge point is mapped into the world with
 * Sable's projectOutOfSubLevel, so the outlines follow the ship's position <i>and rotation</i>. Cost: at most
 * {@link #MAX_BLOCKS} blocks × {@link #POINTS_PER_BLOCK} particles every {@value #INTERVAL_TICKS} ticks.
 */
@EventBusSubscriber(modid = CreateAeronauticsImmersiveEngines.MOD_ID, value = Dist.CLIENT)
public final class MultiblockProblemHighlights {
    static final int DURATION_TICKS = 100;
    static final int INTERVAL_TICKS = 4;
    static final int MAX_BLOCKS = 48;
    /** Points per edge including both corners; corners are shared, so 8 + 12 × (n − 2) per block. */
    private static final int POINTS_PER_EDGE = 5;
    static final int POINTS_PER_BLOCK = 8 + 12 * (POINTS_PER_EDGE - 2);
    private static final DustParticleOptions GREEN = new DustParticleOptions(new Vector3f(0x8C / 255F, 0xBA / 255F, 0x51 / 255F), 0.7F);
    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(1.0F, 0x5D / 255F, 0x6C / 255F), 0.7F);

    private record Highlight(List<BlockPos> missing, List<BlockPos> wrong, int[] ticksLeft) {
    }

    private static final Map<BlockPos, Highlight> ACTIVE = new HashMap<>();

    private MultiblockProblemHighlights() {
    }

    public static void show(MultiblockProblemsPayload payload) {
        ACTIVE.remove(payload.controller());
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
            Highlight highlight = iterator.next().getValue();
            int left = --highlight.ticksLeft()[0];
            if (left < 0) {
                iterator.remove();
                continue;
            }
            if (left % INTERVAL_TICKS == 0) {
                int budget = outline(level, highlight.missing(), GREEN, MAX_BLOCKS);
                outline(level, highlight.wrong(), RED, budget);
            }
        }
    }

    /** Draws the outlines of up to {@code budget} blocks; returns the remaining budget. */
    private static int outline(ClientLevel level, List<BlockPos> positions, DustParticleOptions dust, int budget) {
        // Slightly larger than the block, so the dots sit on, not inside, neighbouring faces.
        double lo = -1 / 32.0;
        double hi = 1 + 1 / 32.0;
        for (BlockPos pos : positions) {
            if (budget <= 0) {
                return 0;
            }
            budget--;
            for (int axis = 0; axis < 3; axis++) {
                for (int corner = 0; corner < 4; corner++) {
                    double a = (corner & 1) == 0 ? lo : hi;
                    double b = (corner & 2) == 0 ? lo : hi;
                    // The x edges (axis 0) include their end points, so every corner is drawn exactly once.
                    int from = axis == 0 ? 0 : 1;
                    int to = axis == 0 ? POINTS_PER_EDGE - 1 : POINTS_PER_EDGE - 2;
                    for (int i = from; i <= to; i++) {
                        double t = lo + (hi - lo) * i / (POINTS_PER_EDGE - 1);
                        double x = axis == 0 ? t : a;
                        double y = axis == 1 ? t : axis == 0 ? a : b;
                        double z = axis == 2 ? t : b;
                        Vec3 world = Sable.HELPER.projectOutOfSubLevel(level, new Vec3(pos.getX() + x, pos.getY() + y, pos.getZ() + z));
                        level.addParticle(dust, true, world.x, world.y, world.z, 0, 0, 0);
                    }
                }
            }
        }
        return budget;
    }
}
