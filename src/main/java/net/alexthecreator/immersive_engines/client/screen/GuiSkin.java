package net.alexthecreator.immersive_engines.client.screen;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import org.slf4j.Logger;

import java.io.Reader;
import java.util.Optional;

/**
 * The look of the mod's screens: panel and slot textures (nine-sliced, so any size keeps their borders) and the text
 * colours, read from {@code assets/immersive_engines/gui_skin.json} on every resource reload. The mod's own file uses
 * Minecraft's grey container textures; the built-in "Dark GUI" resource pack ({@code resourcepacks/dark_mode})
 * replaces it with dark textures and light text. Other resource packs can do the same.
 */
public final class GuiSkin {
    private static final Logger LOGGER = LogUtils.getLogger();
    public static final ResourceLocation FILE = ResourceLocation.fromNamespaceAndPath(ImmersiveEngines.MOD_ID, "gui_skin.json");

    /** A texture region drawn nine-sliced: the {@code width × height} region at the texture's top left. */
    private record Frame(ResourceLocation texture, int textureWidth, int textureHeight, int width, int height, int border) {
    }

    private static final Frame VANILLA_PANEL = new Frame(ResourceLocation.withDefaultNamespace("textures/gui/demo_background.png"),
            256, 256, 248, 166, 4);
    private static final Frame VANILLA_SLOT = new Frame(ResourceLocation.withDefaultNamespace("textures/gui/sprites/container/slot.png"),
            18, 18, 18, 18, 1);

    private static Frame panel = VANILLA_PANEL;
    private static Frame slot = VANILLA_SLOT;
    private static int text = 0xFF202020;
    private static int label = 0xFF404040;
    private static int good = 0xFF005C00;
    private static int warn = 0xFF844400;
    private static int bad = 0xFF990000;

    private GuiSkin() {
    }

    /** Values and headings. */
    static int text() {
        return text;
    }

    /** Labels in front of values. */
    static int label() {
        return label;
    }

    static int good() {
        return good;
    }

    static int warn() {
        return warn;
    }

    static int bad() {
        return bad;
    }

    /** The container background covering {@code x, y, w, h} (its border lies inside that area). */
    static void panel(GuiGraphics g, int x, int y, int w, int h) {
        nineSlice(g, panel, x, y, w, h);
    }

    /** An item slot whose 16×16 item area starts at {@code x, y}. */
    static void slot(GuiGraphics g, int x, int y) {
        nineSlice(g, slot, x - 1, y - 1, 18, 18);
    }

    /** A sunken box (the slot frame) from {@code x0, y0} to {@code x1, y1} (exclusive). */
    static void sunken(GuiGraphics g, int x0, int y0, int x1, int y1) {
        nineSlice(g, slot, x0, y0, x1 - x0, y1 - y0);
    }

    /** A horizontal bar: a sunken frame around {@code x0..x1, y..y+6}, filled to {@code fraction} in {@code color}. */
    static void bar(GuiGraphics g, int x0, int x1, int y, double fraction, int color) {
        sunken(g, x0 - 1, y - 1, x1 + 1, y + 7);
        int filled = (int) Math.round((x1 - x0) * Math.max(0, Math.min(1, fraction)));
        g.fill(x0, y, x0 + filled, y + 6, color);
    }

    /** A thin separator line (the slot frame's top and bottom edge). */
    static void separator(GuiGraphics g, int x0, int x1, int y) {
        sunken(g, x0, y, x1, y + 2);
    }

    /** Corners as they are, edges and centre stretched; blended, so translucent skins work. */
    private static void nineSlice(GuiGraphics g, Frame f, int x, int y, int w, int h) {
        int b = Math.min(f.border(), Math.min(w, h) / 2);
        int innerW = w - 2 * b, innerH = h - 2 * b;
        int srcInnerW = f.width() - 2 * b, srcInnerH = f.height() - 2 * b;
        int right = f.width() - b, bottom = f.height() - b;
        RenderSystem.enableBlend();
        part(g, f, x, y, b, b, 0, 0, b, b);
        part(g, f, x + w - b, y, b, b, right, 0, b, b);
        part(g, f, x, y + h - b, b, b, 0, bottom, b, b);
        part(g, f, x + w - b, y + h - b, b, b, right, bottom, b, b);
        part(g, f, x + b, y, innerW, b, b, 0, srcInnerW, b);
        part(g, f, x + b, y + h - b, innerW, b, b, bottom, srcInnerW, b);
        part(g, f, x, y + b, b, innerH, 0, b, b, srcInnerH);
        part(g, f, x + w - b, y + b, b, innerH, right, b, b, srcInnerH);
        part(g, f, x + b, y + b, innerW, innerH, b, b, srcInnerW, srcInnerH);
        RenderSystem.disableBlend();
    }

    private static void part(GuiGraphics g, Frame f, int x, int y, int w, int h, int u, int v, int uw, int vh) {
        if (w > 0 && h > 0) {
            g.blit(f.texture(), x, y, w, h, u, v, uw, vh, f.textureWidth(), f.textureHeight());
        }
    }

    // ---------------------------------------------------------------- loading

    /** Re-reads {@link #FILE} after every resource reload (registered in {@code IEClientEvents}). */
    public static final ResourceManagerReloadListener RELOAD_LISTENER = GuiSkin::load;

    private static void load(ResourceManager manager) {
        panel = VANILLA_PANEL;
        slot = VANILLA_SLOT;
        text = 0xFF202020;
        label = 0xFF404040;
        good = 0xFF005C00;
        warn = 0xFF844400;
        bad = 0xFF990000;
        Optional<Resource> resource = manager.getResource(FILE);
        if (resource.isEmpty()) {
            return;
        }
        try (Reader reader = resource.get().openAsReader()) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            if (json.has("panel")) {
                panel = frame(json.getAsJsonObject("panel"));
            }
            if (json.has("slot")) {
                slot = frame(json.getAsJsonObject("slot"));
            }
            if (json.has("colors")) {
                JsonObject c = json.getAsJsonObject("colors");
                text = color(c, "text", text);
                label = color(c, "label", label);
                good = color(c, "good", good);
                warn = color(c, "warn", warn);
                bad = color(c, "bad", bad);
            }
        } catch (Exception e) {
            LOGGER.warn("Invalid {} in pack {}, using the default GUI look: {}", FILE, resource.get().sourcePackId(), e.toString());
            panel = VANILLA_PANEL;
            slot = VANILLA_SLOT;
        }
    }

    private static Frame frame(JsonObject o) {
        int width = o.get("width").getAsInt();
        int height = o.get("height").getAsInt();
        int border = o.get("border").getAsInt();
        if (width <= 2 * border || height <= 2 * border) {
            throw new IllegalArgumentException("frame smaller than its borders");
        }
        return new Frame(ResourceLocation.parse(o.get("texture").getAsString()),
                o.has("texture_width") ? o.get("texture_width").getAsInt() : width,
                o.has("texture_height") ? o.get("texture_height").getAsInt() : height, width, height, border);
    }

    /** {@code "#RRGGBB"} or {@code "#AARRGGBB"}. */
    private static int color(JsonObject o, String key, int fallback) {
        if (!o.has(key)) {
            return fallback;
        }
        String s = o.get(key).getAsString().replace("#", "");
        long value = Long.parseLong(s, 16);
        return (int) (s.length() <= 6 ? value | 0xFF000000L : value);
    }
}
