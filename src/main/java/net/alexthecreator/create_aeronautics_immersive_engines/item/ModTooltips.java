package net.alexthecreator.create_aeronautics_immersive_engines.item;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * "Hold [Shift] for more" texts for this mod's items. Every item of the mod shows the hint; while Shift is held the
 * lines added here are shown below it (rendering: client/ModTooltipEvents).
 *
 * <p><b>How to add text:</b> put one call per item into {@link #define()}, e.g.
 * <pre>{@code
 * add(ModBlocks.ENGINE_PORT,
 *         Component.translatable("tooltip.create_aeronautics_immersive_engines.engine_port.1"),
 *         Component.literal("Second line"));
 * }</pre>
 * Works with blocks ({@code ModBlocks.X}) and items ({@code ModItems.X}). Calling {@code add} again for the same item
 * appends more lines. Translatable lines need their key in the lang file (ModLanguageProvider).
 */
public final class ModTooltips {
    public static final String KEY = "tooltip." + CreateAeronauticsImmersiveEngines.MOD_ID + ".";
    public static final String HOLD_SHIFT = KEY + "hold_shift";
    public static final String SHIFT = KEY + "shift";
    public static final String NO_DETAILS = KEY + "no_details";

    private static final List<Entry> PENDING = new ArrayList<>();
    private static Map<Item, List<Component>> resolved;
    private static boolean defined;

    private ModTooltips() {
    }

    /** Write your tooltip lines here (see class doc). */
    private static void define() {
        // add(ModBlocks.ENGINE_PORT, Component.translatable(KEY + "engine_port.1"));
    }

    /** Adds Shift-lines for a block or item (e.g. {@code ModBlocks.ENGINE_PORT} or {@code ModItems.DRIVETRAIN_ANALYZER}). */
    public static void add(Supplier<? extends ItemLike> item, Component... lines) {
        PENDING.add(new Entry(item, List.of(lines)));
        resolved = null;
    }

    /** The Shift-lines of an item (empty if none). Resolved lazily, after registration has finished. */
    public static List<Component> linesFor(Item item) {
        if (resolved == null) {
            if (!defined) {
                defined = true;
                define();
            }
            Map<Item, List<Component>> map = new IdentityHashMap<>();
            for (Entry e : PENDING) {
                map.computeIfAbsent(e.item().get().asItem(), i -> new ArrayList<>()).addAll(e.lines());
            }
            resolved = map;
        }
        return resolved.getOrDefault(item, Collections.emptyList());
    }

    private record Entry(Supplier<? extends ItemLike> item, List<Component> lines) {
    }
}
