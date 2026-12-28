package net.alexthecreator.immersive_engines.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws the mod's screens with Minecraft's own GUI textures: the grey container panel
 * ({@code textures/gui/demo_background.png}) and the item slot ({@code textures/gui/sprites/container/slot.png}),
 * both nine-sliced so any size keeps vanilla's borders. Also the text colours used on that panel.
 */
final class VanillaGui {
    /** Values and headings. */
    static final int TEXT = 0xFF202020;
    /** Labels in front of values: vanilla's label colour. */
    static final int DIM = 0xFF404040;
    static final int GOOD = 0xFF005C00;
    static final int WARN = 0xFF844400;
    static final int BAD = 0xFF990000;

    private static final ResourceLocation PANEL = ResourceLocation.withDefaultNamespace("textures/gui/demo_background.png");
    private static final int PANEL_TEX = 256;
    private static final int PANEL_W = 248;
    private static final int PANEL_H = 166;
    private static final int PANEL_BORDER = 4;

    private static final ResourceLocation SLOT = ResourceLocation.withDefaultNamespace("textures/gui/sprites/container/slot.png");
    private static final int SLOT_SIZE = 18;

    private VanillaGui() {
    }

    /** The grey container background covering {@code x, y, w, h} (border inside that area, like vanilla's). */
    static void panel(GuiGraphics g, int x, int y, int w, int h) {
        nineSlice(g, PANEL, PANEL_TEX, PANEL_TEX, PANEL_W, PANEL_H, PANEL_BORDER, x, y, w, h);
    }

    /** A vanilla item slot whose 16×16 item area starts at {@code x, y}. */
    static void slot(GuiGraphics g, int x, int y) {
        g.blit(SLOT, x - 1, y - 1, 0, 0, SLOT_SIZE, SLOT_SIZE, SLOT_SIZE, SLOT_SIZE);
    }

    /** A sunken box (the slot texture, nine-sliced) from {@code x0, y0} to {@code x1, y1} (exclusive). */
    static void sunken(GuiGraphics g, int x0, int y0, int x1, int y1) {
        nineSlice(g, SLOT, SLOT_SIZE, SLOT_SIZE, SLOT_SIZE, SLOT_SIZE, 1, x0, y0, x1 - x0, y1 - y0);
    }

    /** A horizontal bar: a sunken slot frame around {@code x0..x1, y..y+6}, filled to {@code fraction} in {@code color}. */
    static void bar(GuiGraphics g, int x0, int x1, int y, double fraction, int color) {
        sunken(g, x0 - 1, y - 1, x1 + 1, y + 7);
        int filled = (int) Math.round((x1 - x0) * Math.max(0, Math.min(1, fraction)));
        g.fill(x0, y, x0 + filled, y + 6, color);
    }

    /** A thin engraved separator line (the slot texture's dark top and light bottom edge). */
    static void separator(GuiGraphics g, int x0, int x1, int y) {
        sunken(g, x0, y, x1, y + 2);
    }

    /**
     * Draws the {@code regionW × regionH} region at the top left of {@code texture} into {@code x, y, w, h}: corners
     * as they are, edges and centre stretched. {@code w} and {@code h} must be at least {@code 2 × border}.
     */
    private static void nineSlice(GuiGraphics g, ResourceLocation texture, int texW, int texH, int regionW, int regionH,
                                  int border, int x, int y, int w, int h) {
        int b = border;
        int innerW = w - 2 * b, innerH = h - 2 * b;
        int srcInnerW = regionW - 2 * b, srcInnerH = regionH - 2 * b;
        int right = regionW - b, bottom = regionH - b;
        // corners
        part(g, texture, texW, texH, x, y, b, b, 0, 0, b, b);
        part(g, texture, texW, texH, x + w - b, y, b, b, right, 0, b, b);
        part(g, texture, texW, texH, x, y + h - b, b, b, 0, bottom, b, b);
        part(g, texture, texW, texH, x + w - b, y + h - b, b, b, right, bottom, b, b);
        // edges
        part(g, texture, texW, texH, x + b, y, innerW, b, b, 0, srcInnerW, b);
        part(g, texture, texW, texH, x + b, y + h - b, innerW, b, b, bottom, srcInnerW, b);
        part(g, texture, texW, texH, x, y + b, b, innerH, 0, b, b, srcInnerH);
        part(g, texture, texW, texH, x + w - b, y + b, b, innerH, right, b, b, srcInnerH);
        // centre
        part(g, texture, texW, texH, x + b, y + b, innerW, innerH, b, b, srcInnerW, srcInnerH);
    }

    private static void part(GuiGraphics g, ResourceLocation texture, int texW, int texH, int x, int y, int w, int h,
                             int u, int v, int uw, int vh) {
        if (w > 0 && h > 0) {
            g.blit(texture, x, y, w, h, u, v, uw, vh, texW, texH);
        }
    }
}
