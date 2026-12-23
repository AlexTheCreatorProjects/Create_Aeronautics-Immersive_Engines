package net.alexthecreator.immersive_engines.client.screen;

import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.item.IEItems;
import net.alexthecreator.immersive_engines.menu.MaintenanceMenu;
import net.alexthecreator.immersive_engines.simulation.engine.EngineMaintenance;
import net.alexthecreator.immersive_engines.simulation.engine.EnginePart;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.ArrayList;
import java.util.List;

/**
 * CLIENT ONLY. Universal engine maintenance screen (Prerelease12.7): one row per part the engine has (condition bar and
 * a Repair button), the oil (Change button) and the exhaust deposits (no button: burnt off by running hard).
 */
public class MaintenanceScreen extends AbstractContainerScreen<MaintenanceMenu> {
    private static final String KEY = "gui." + ImmersiveEngines.MOD_ID + ".maintenance.";
    private static final int PANEL = 0xF0202428;
    private static final int BORDER = 0xFF5A6068;
    private static final int TEXT = 0xFFE0E0E0;
    private static final int DIM = 0xFF9AA0A8;
    private static final int GOOD = 0xFF60C060;
    private static final int WARN = 0xFFE0B040;
    private static final int BAD = 0xFFE05050;
    private static final int ROW_Y = 26;
    private static final int ROW_H = 24;
    private static final int BAR_W = 70;
    private static final int PERCENT_W = 30;
    private static final int BUTTON_W = 64;
    /** Bar column: right of the widest part name (measured in {@link #init}, so long translations do not overlap). */
    private int barX = 96;

    /** Rows in display order: a part ordinal, or {@link #ROW_OIL} / {@link #ROW_DEPOSITS}. */
    private final List<Integer> rows = new ArrayList<>();
    private final List<Button> buttons = new ArrayList<>();
    private static final int ROW_OIL = -1;
    private static final int ROW_DEPOSITS = -2;

    public MaintenanceScreen(MaintenanceMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = 250; // recomputed from the text widths in init
        imageHeight = ROW_Y + 6 * ROW_H + 30;
    }

    @Override
    protected void init() {
        int names = 0;
        for (String name : List.of("oil", "deposits", "engine_block", "cooling", "fuel_system", "starter")) {
            names = Math.max(names, font.width(Component.translatable(KEY + "part." + name)));
        }
        barX = 8 + names + 8;
        int width = barX + BAR_W + 4 + PERCENT_W + 6 + BUTTON_W + 8;
        for (String text : List.of("deposits.hint", "status.ready", "status.running")) {
            width = Math.max(width, 16 + font.width(Component.translatable(KEY + text)));
        }
        width = Math.max(width, 16 + font.width(Component.translatable(KEY + "status.hot", 999, 999)));
        imageWidth = width;
        super.init();
        buttons.clear();
        for (int i = 0; i < 6; i++) {
            final int row = i;
            Button button = Button.builder(Component.empty(), b -> click(row))
                    .bounds(leftPos + imageWidth - 8 - BUTTON_W, topPos + ROW_Y + i * ROW_H - 4, BUTTON_W, 16).build();
            buttons.add(addRenderableWidget(button));
        }
        layoutRows();
    }

    /** Which rows exist depends on synced data (parts the engine has), so it is redone every tick. */
    private void layoutRows() {
        rows.clear();
        for (EnginePart part : EnginePart.values()) {
            if (menu.value(MaintenanceMenu.DATA_PARTS + part.ordinal()) >= 0) {
                rows.add(part.ordinal());
            }
        }
        rows.add(ROW_OIL);
        if (menu.value(MaintenanceMenu.DATA_DEPOSITS) >= 0) {
            rows.add(ROW_DEPOSITS);
        }
        boolean blocked = menu.isActive() || menu.value(MaintenanceMenu.DATA_TEMPERATURE) > EngineMaintenance.SERVICE_MAX_C;
        for (int i = 0; i < buttons.size(); i++) {
            Button button = buttons.get(i);
            Integer row = i < rows.size() ? rows.get(i) : null;
            button.visible = row != null && row != ROW_DEPOSITS;
            if (!button.visible) {
                continue;
            }
            boolean oil = row == ROW_OIL;
            int value = oil ? menu.value(MaintenanceMenu.DATA_OIL) : menu.value(MaintenanceMenu.DATA_PARTS + row);
            button.setMessage(Component.translatable(KEY + (oil ? "change_oil" : "repair")));
            // greyed out without the item (creative: free), so a click never silently does nothing (12.7.1)
            boolean hasItem = hasItem(oil ? IEItems.ENGINE_OIL.get() : IEItems.ENGINE_REPAIR_KIT.get());
            button.active = hasItem && value < 999 && (oil ? !menu.isActive() : !blocked);
            button.setTooltip(Tooltip.create(hasItem
                    ? Component.translatable(KEY + (oil ? "change_oil.tooltip" : "repair.tooltip"))
                    : Component.translatable("message." + ImmersiveEngines.MOD_ID + ".service." + (oil ? "need_oil" : "need_kit"))));
        }
    }

    private boolean hasItem(net.minecraft.world.item.Item item) {
        var player = minecraft.player;
        return player != null && (player.getAbilities().instabuild || player.getInventory().contains(stack -> stack.is(item)));
    }

    private void click(int index) {
        if (index >= rows.size()) {
            return;
        }
        int row = rows.get(index);
        if (row == ROW_DEPOSITS) {
            return;
        }
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, row == ROW_OIL ? MaintenanceMenu.BUTTON_CHANGE_OIL : row);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        layoutRows();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos - 1, topPos - 1, leftPos + imageWidth + 1, topPos + imageHeight + 1, BORDER);
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, PANEL);
        for (int i = 0; i < rows.size(); i++) {
            int row = rows.get(i);
            int y = topPos + ROW_Y + i * ROW_H + 2;
            double fraction;
            int color;
            if (row == ROW_DEPOSITS) {
                fraction = menu.value(MaintenanceMenu.DATA_DEPOSITS) / 1000.0;
                color = BAD; // deposits are always bad: red (12.7.1)
            } else {
                fraction = (row == ROW_OIL ? menu.value(MaintenanceMenu.DATA_OIL) : menu.value(MaintenanceMenu.DATA_PARTS + row)) / 1000.0;
                double low = row == ROW_OIL ? EngineMaintenance.OIL_LOW : EngineMaintenance.WORN;
                color = fraction <= 0 ? BAD : fraction < low ? WARN : GOOD;
            }
            int x = leftPos + barX;
            graphics.fill(x - 1, y - 1, x + BAR_W + 1, y + 7, BORDER);
            graphics.fill(x, y, x + BAR_W, y + 6, 0xFF101214);
            graphics.fill(x, y, x + (int) Math.round(BAR_W * Math.max(0, Math.min(1, fraction))), y + 6, color);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 8, 7, TEXT, false);
        for (int i = 0; i < rows.size(); i++) {
            int row = rows.get(i);
            int y = ROW_Y + i * ROW_H + 1;
            String name = row == ROW_OIL ? "oil" : row == ROW_DEPOSITS ? "deposits" : EnginePart.values()[row].id();
            graphics.drawString(font, Component.translatable(KEY + "part." + name), 8, y, TEXT, false);
            int value = row == ROW_OIL ? menu.value(MaintenanceMenu.DATA_OIL)
                    : row == ROW_DEPOSITS ? menu.value(MaintenanceMenu.DATA_DEPOSITS) : menu.value(MaintenanceMenu.DATA_PARTS + row);
            graphics.drawString(font, Math.round(value / 10.0) + " %", barX + BAR_W + 4, y, DIM, false);
            if (row == ROW_DEPOSITS) {
                graphics.drawString(font, Component.translatable(KEY + "deposits.hint"), 8, y + 10, DIM, false);
            }
        }
        Component status;
        int color;
        if (menu.isActive()) {
            status = Component.translatable(KEY + "status.running");
            color = WARN;
        } else if (menu.value(MaintenanceMenu.DATA_TEMPERATURE) > EngineMaintenance.SERVICE_MAX_C) {
            status = Component.translatable(KEY + "status.hot", menu.value(MaintenanceMenu.DATA_TEMPERATURE),
                    Math.round(EngineMaintenance.SERVICE_MAX_C));
            color = WARN;
        } else {
            status = Component.translatable(KEY + "status.ready");
            color = DIM;
        }
        graphics.drawString(font, status, 8, imageHeight - 18, color, false);
    }
}
