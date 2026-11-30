package net.alexthecreator.create_aeronautics_immersive_engines.client;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.engine.EngineNotice;
import net.alexthecreator.create_aeronautics_immersive_engines.engine.EngineState;
import net.alexthecreator.create_aeronautics_immersive_engines.menu.EngineControllerMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.Locale;

/**
 * CLIENT ONLY. Engine controller GUI: shows the synced engine values and sends button clicks (validated server-side).
 * TEMPORARY look: flat panels drawn with fills, no texture yet.
 */
public class EngineControllerScreen extends AbstractContainerScreen<EngineControllerMenu> {
    private static final String KEY = "gui." + CreateAeronauticsImmersiveEngines.MOD_ID + ".engine.";
    private static final int PANEL = 0xF0202428;
    private static final int BORDER = 0xFF5A6068;
    private static final int TEXT = 0xFFE0E0E0;
    private static final int DIM = 0xFF9AA0A8;
    private static final int GOOD = 0xFF6FD06F;
    private static final int WARN = 0xFFE0B040;
    private static final int BAD = 0xFFE05050;
    /** Left edge of the value column; leaves room for the longest label ("Combustion torque"). */
    private static final int VALUE_X = 124;

    public EngineControllerScreen(EngineControllerMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = 244;
        imageHeight = 184;
    }

    @Override
    protected void init() {
        super.init();
        int y = topPos + imageHeight - 26;
        addRenderableWidget(button("start", EngineControllerBlockEntity.BUTTON_START, leftPos + 8, y, 50));
        addRenderableWidget(button("stop", EngineControllerBlockEntity.BUTTON_STOP, leftPos + 62, y, 50));
        addRenderableWidget(button("throttle_down", EngineControllerBlockEntity.BUTTON_THROTTLE_DOWN, leftPos + imageWidth - 80, y, 34));
        addRenderableWidget(button("throttle_up", EngineControllerBlockEntity.BUTTON_THROTTLE_UP, leftPos + imageWidth - 42, y, 34));
    }

    private Button button(String key, int id, int x, int y, int width) {
        return Button.builder(Component.translatable(KEY + "button." + key),
                        b -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id))
                .bounds(x, y, width, 20).build();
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
        // fuel and energy bars
        bar(graphics, topPos + 112, menu.fuelMb(), menu.fuelCapacityMb(), 0xFFD0A020);
        bar(graphics, topPos + 136, menu.energyFe(), menu.energyCapacityFe(), 0xFFD04040);
    }

    private void bar(GuiGraphics graphics, int y, int value, int max, int color) {
        int x0 = leftPos + 8;
        int x1 = leftPos + imageWidth - 8;
        graphics.fill(x0, y, x1, y + 6, 0xFF101214);
        if (max > 0) {
            int filled = (int) ((x1 - x0) * Math.min(1.0, (double) value / max));
            graphics.fill(x0, y, x0 + filled, y + 6, color);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 8, 6, TEXT, false);

        EngineState state = menu.state();
        int stateColor = switch (state) {
            case RUNNING -> GOOD;
            case CRANKING, STOPPING -> WARN;
            case STALLED, FAULTED -> BAD;
            case STOPPED -> DIM;
        };
        line(graphics, 0, Component.translatable(KEY + "state"), Component.translatable(KEY + "state." + lower(state)), stateColor);
        EngineNotice notice = menu.notice();
        if (notice != EngineNotice.NONE) {
            graphics.drawString(font, Component.translatable(KEY + "notice." + lower(notice)), 8, 30, WARN, false);
        }

        line(graphics, 2, Component.translatable(KEY + "rpm"), Component.literal(Integer.toString(menu.rpm())), TEXT);
        line(graphics, 3, Component.translatable(KEY + "throttle"), Component.literal(menu.throttlePercent() + " %"), TEXT);
        line(graphics, 4, Component.translatable(KEY + "torque"), Component.literal(fmt(menu.torqueNm()) + " N·m"), TEXT);
        line(graphics, 5, Component.translatable(KEY + "power"), Component.literal(fmt(menu.powerKw()) + " kW"), TEXT);
        double shaftKw = menu.loadNm() * menu.rpm() * 2 * Math.PI / 60 / 1000;
        line(graphics, 6, Component.translatable(KEY + "load"), Component.literal(fmt(menu.loadNm()) + " N·m / " + fmt(shaftKw) + " kW"), DIM);
        double temp = menu.temperatureC();
        line(graphics, 7, Component.translatable(KEY + "temperature"), Component.literal(fmt(temp) + " °C"),
                temp >= 110 ? BAD : temp >= 95 ? WARN : TEXT);

        graphics.drawString(font, Component.translatable(KEY + "fuel", menu.fuelMb(), menu.fuelCapacityMb(), fmt(menu.fuelRateMbPerSec())),
                8, 102, DIM, false);
        graphics.drawString(font, Component.translatable(KEY + "energy", menu.energyFe(), menu.energyCapacityFe()),
                8, 126, DIM, false);
        graphics.drawString(font, Component.translatable(KEY + "throttle_label"), imageWidth - 80, imageHeight - 36, DIM, false);
    }

    private void line(GuiGraphics graphics, int row, Component label, Component value, int valueColor) {
        int y = 18 + row * 10 + (row >= 2 ? 4 : 0);
        graphics.drawString(font, label, 8, y, DIM, false);
        graphics.drawString(font, value, VALUE_X, y, valueColor, false);
    }

    private static String lower(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }

    private static String fmt(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
