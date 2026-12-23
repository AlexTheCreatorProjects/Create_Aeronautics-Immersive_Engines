package net.alexthecreator.immersive_engines.client.screen;

import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.custom.EnginePortMode;
import net.alexthecreator.immersive_engines.block.custom.EnginePortMode.Group;
import net.alexthecreator.immersive_engines.menu.PortModeMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * CLIENT ONLY. Engine Port mode screen (Prerelease12.7.1): a low, wide panel with one button per mode in two rows
 * (top: power, fuel, energy, cooling, air; bottom: redstone control and output), each run of buttons under its group's
 * name and colour, and a description of the hovered (else the current) mode underneath. The current mode is framed.
 */
public class PortModeScreen extends AbstractContainerScreen<PortModeMenu> {
    private static final String KEY = "gui." + ImmersiveEngines.MOD_ID + ".port_mode.";
    private static final int PANEL = 0xF0202428;
    private static final int BORDER = 0xFF5A6068;
    private static final int TEXT = 0xFFE0E0E0;
    private static final int DIM = 0xFF9AA0A8;
    private static final int CURRENT = 0xFF60E070;
    private static final int MARGIN = 8;
    private static final int GAP = 4;
    private static final int BUTTON_H = 18;
    private static final int ROW1_Y = 30;
    private static final int ROW2_Y = 64;
    private static final int DESC_Y = 88;
    private static final int DESC_LINES = 3;
    private static final Map<Group, Integer> COLORS = new EnumMap<>(Map.of(
            Group.POWER, 0xFFC28A3A, Group.FUEL, 0xFFE0B828, Group.ENERGY, 0xFFC84A3A,
            Group.REDSTONE_CONTROL, 0xFFD02828, Group.REDSTONE_OUTPUT, 0xFF8A1818,
            Group.COOLANT, 0xFF3A78C8, Group.AIR, 0xFFB8D8E8));

    private final List<EnginePortMode> row1 = new ArrayList<>();
    private final List<EnginePortMode> row2 = new ArrayList<>();
    private final Map<EnginePortMode, Button> buttons = new EnumMap<>(EnginePortMode.class);
    private int buttonW;

    public PortModeScreen(PortModeMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        for (EnginePortMode mode : EnginePortMode.values()) {
            if (!mode.group().isAvailable()) {
                continue; // air/exhaust only with a mod that has such fluids
            }
            Group g = mode.group();
            (g == Group.REDSTONE_CONTROL || g == Group.REDSTONE_OUTPUT ? row2 : row1).add(mode);
        }
        imageHeight = DESC_Y + DESC_LINES * 10 + 6;
    }

    @Override
    protected void init() {
        int columns = Math.max(row1.size(), row2.size());
        int wanted = 2 * MARGIN + columns * 74 - GAP;
        imageWidth = Math.max(220, Math.min(wanted, width - 12)); // wide, but always on screen
        buttonW = (imageWidth - 2 * MARGIN - (columns - 1) * GAP) / columns;
        super.init();
        buttons.clear();
        addRow(row1, ROW1_Y);
        addRow(row2, ROW2_Y);
    }

    private void addRow(List<EnginePortMode> row, int y) {
        for (int i = 0; i < row.size(); i++) {
            EnginePortMode mode = row.get(i);
            Button button = Button.builder(Component.translatable(KEY + mode.getSerializedName()),
                            b -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, mode.ordinal()))
                    .bounds(leftPos + MARGIN + i * (buttonW + GAP), topPos + y, buttonW, BUTTON_H).build();
            buttons.put(mode, addRenderableWidget(button));
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        EnginePortMode current = menu.currentMode();
        Button selected = current == null ? null : buttons.get(current);
        if (selected != null) { // frame around the current mode
            int x0 = selected.getX() - 1, y0 = selected.getY() - 1, x1 = selected.getX() + selected.getWidth() + 1,
                    y1 = selected.getY() + selected.getHeight() + 1;
            graphics.fill(x0, y0, x1, y0 + 1, CURRENT);
            graphics.fill(x0, y1 - 1, x1, y1, CURRENT);
            graphics.fill(x0, y0, x0 + 1, y1, CURRENT);
            graphics.fill(x1 - 1, y0, x1, y1, CURRENT);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos - 1, topPos - 1, leftPos + imageWidth + 1, topPos + imageHeight + 1, BORDER);
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, PANEL);
        graphics.fill(leftPos + MARGIN, topPos + DESC_Y - 3, leftPos + imageWidth - MARGIN, topPos + DESC_Y - 2, BORDER);
        stripes(graphics, row1, ROW1_Y);
        stripes(graphics, row2, ROW2_Y);
    }

    /** A colour stripe over each group's run of buttons (its name is drawn above it in renderLabels). */
    private void stripes(GuiGraphics graphics, List<EnginePortMode> row, int y) {
        for (int[] run : runs(row)) {
            int x0 = leftPos + MARGIN + run[0] * (buttonW + GAP);
            int x1 = leftPos + MARGIN + run[1] * (buttonW + GAP) + buttonW;
            graphics.fill(x0, topPos + y - 3, x1, topPos + y - 1, COLORS.get(row.get(run[0]).group()));
        }
    }

    /** Index ranges [first, last] of consecutive buttons of one group. */
    private static List<int[]> runs(List<EnginePortMode> row) {
        List<int[]> runs = new ArrayList<>();
        for (int i = 0; i < row.size(); i++) {
            if (i == 0 || row.get(i).group() != row.get(i - 1).group()) {
                runs.add(new int[]{i, i});
            } else {
                runs.get(runs.size() - 1)[1] = i;
            }
        }
        return runs;
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, MARGIN, 7, TEXT, false);
        captions(graphics, row1, ROW1_Y);
        captions(graphics, row2, ROW2_Y);
        // description: hovered mode, else the current one
        EnginePortMode shown = menu.currentMode();
        for (Map.Entry<EnginePortMode, Button> e : buttons.entrySet()) {
            if (e.getValue().isHovered()) {
                shown = e.getKey();
            }
        }
        if (shown == null) {
            return;
        }
        boolean isCurrent = shown == menu.currentMode();
        Component head = Component.translatable(KEY + shown.getSerializedName())
                .append(isCurrent ? Component.translatable(KEY + "current") : Component.empty());
        graphics.drawString(font, head, MARGIN, DESC_Y, isCurrent ? CURRENT : TEXT, false);
        List<FormattedCharSequence> lines = font.split(Component.translatable(KEY + shown.getSerializedName() + ".description"),
                imageWidth - 2 * MARGIN);
        for (int i = 0; i < Math.min(DESC_LINES - 1, lines.size()); i++) {
            graphics.drawString(font, lines.get(i), MARGIN, DESC_Y + 10 + i * 10, DIM, false);
        }
    }

    private void captions(GuiGraphics graphics, List<EnginePortMode> row, int y) {
        for (int[] run : runs(row)) {
            int x = MARGIN + run[0] * (buttonW + GAP);
            int span = (run[1] - run[0]) * (buttonW + GAP) + buttonW;
            Component name = Component.translatable(KEY + "group." + row.get(run[0]).group().name().toLowerCase(java.util.Locale.ROOT));
            graphics.drawString(font, font.plainSubstrByWidth(name.getString(), span), x, y - 12, DIM, false);
        }
    }
}
