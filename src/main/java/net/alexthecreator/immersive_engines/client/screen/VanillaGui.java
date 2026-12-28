package net.alexthecreator.immersive_engines.client.screen;

import net.minecraft.client.gui.GuiGraphics;

/**
 * Drawing helpers for the mod's screens in Minecraft's standard grey container look (light grey panel with a
 * bevelled border, sunken slots and bars), plus text colours that stay readable on it.
 */
final class VanillaGui {
    /** Vanilla label colour (container titles, "Inventory"). */
    static final int TEXT = 0xFF404040;
    /** Secondary text: labels in front of values. */
    static final int DIM = 0xFF6B6B6B;
    static final int GOOD = 0xFF1E7A1E;
    static final int WARN = 0xFFA05A00;
    static final int BAD = 0xFFB02020;

    private static final int PANEL = 0xFFC6C6C6;
    private static final int OUTLINE = 0xFF000000;
    private static final int LIGHT = 0xFFFFFFFF;
    private static final int SHADOW = 0xFF555555;
    private static final int SLOT_DARK = 0xFF373737;
    private static final int SLOT_FILL = 0xFF8B8B8B;

    private VanillaGui() {
    }

    /** The grey container background covering {@code x, y, w, h}; its border sits inside that area like vanilla's. */
    static void panel(GuiGraphics g, int x, int y, int w, int h) {
        int x1 = x + w, y1 = y + h;
        // black outline with cut corners
        g.fill(x + 2, y, x1 - 3, y + 1, OUTLINE);
        g.fill(x + 3, y1 - 1, x1 - 2, y1, OUTLINE);
        g.fill(x, y + 2, x + 1, y1 - 3, OUTLINE);
        g.fill(x1 - 1, y + 3, x1, y1 - 2, OUTLINE);
        g.fill(x + 1, y + 1, x + 2, y + 2, OUTLINE);
        g.fill(x1 - 3, y + 1, x1 - 2, y + 2, OUTLINE);
        g.fill(x1 - 2, y + 2, x1 - 1, y + 3, OUTLINE);
        g.fill(x + 1, y1 - 3, x + 2, y1 - 2, OUTLINE);
        g.fill(x + 2, y1 - 2, x + 3, y1 - 1, OUTLINE);
        g.fill(x1 - 2, y1 - 2, x1 - 1, y1 - 1, OUTLINE);
        // face, then the highlight (top, left) and shadow (bottom, right)
        g.fill(x + 1, y + 2, x1 - 1, y1 - 2, PANEL);
        g.fill(x + 2, y + 1, x1 - 2, y1 - 1, PANEL);
        g.fill(x + 2, y + 1, x1 - 3, y + 3, LIGHT);
        g.fill(x + 1, y + 2, x + 3, y1 - 3, LIGHT);
        g.fill(x + 3, y1 - 3, x1 - 2, y1 - 1, SHADOW);
        g.fill(x1 - 3, y + 3, x1 - 1, y1 - 2, SHADOW);
        g.fill(x + 3, y + 3, x + 4, y + 4, LIGHT);
        g.fill(x1 - 4, y1 - 4, x1 - 3, y1 - 3, SHADOW);
    }

    /** A vanilla item slot whose 16×16 item area starts at {@code x, y} (the slot frame is drawn one pixel around). */
    static void slot(GuiGraphics g, int x, int y) {
        sunken(g, x - 1, y - 1, x + 17, y + 17);
    }

    /** A sunken box from {@code x0, y0} to {@code x1, y1} (exclusive), like a slot. */
    static void sunken(GuiGraphics g, int x0, int y0, int x1, int y1) {
        g.fill(x0, y0, x1, y1, SLOT_FILL);
        g.fill(x0, y0, x1 - 1, y0 + 1, SLOT_DARK);
        g.fill(x0, y0, x0 + 1, y1 - 1, SLOT_DARK);
        g.fill(x0 + 1, y1 - 1, x1, y1, LIGHT);
        g.fill(x1 - 1, y0 + 1, x1, y1, LIGHT);
    }

    /** A horizontal bar: sunken frame around {@code x0..x1, y..y+6}, filled to {@code fraction} in {@code color}. */
    static void bar(GuiGraphics g, int x0, int x1, int y, double fraction, int color) {
        sunken(g, x0 - 1, y - 1, x1 + 1, y + 7);
        g.fill(x0, y, x1, y + 6, SLOT_DARK);
        int filled = (int) Math.round((x1 - x0) * Math.max(0, Math.min(1, fraction)));
        g.fill(x0, y, x0 + filled, y + 6, color);
    }

    /** A thin engraved separator line. */
    static void separator(GuiGraphics g, int x0, int x1, int y) {
        g.fill(x0, y, x1, y + 1, SHADOW);
        g.fill(x0, y + 1, x1, y + 2, LIGHT);
    }
}
