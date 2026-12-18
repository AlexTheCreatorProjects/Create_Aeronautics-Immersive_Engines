package net.alexthecreator.immersive_engines.client.screen;

import net.alexthecreator.immersive_engines.simulation.gearbox.ClutchCoupling;
import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.entity.GearboxControllerBlockEntity;
import net.alexthecreator.immersive_engines.simulation.gearbox.GearboxMath;
import net.alexthecreator.immersive_engines.menu.GearboxMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

/**
 * CLIENT ONLY. Gearbox GUI: target output RPM field (Apply / Enter) and the live ratio, speeds and loss.
 * TEMPORARY look: flat panels.
 */
public class GearboxScreen extends AbstractContainerScreen<GearboxMenu> {
    private static final String KEY = "gui." + ImmersiveEngines.MOD_ID + ".gearbox.";
    private static final int PANEL = 0xF0202428;
    private static final int BORDER = 0xFF5A6068;
    private static final int TEXT = 0xFFE0E0E0;
    private static final int DIM = 0xFF9AA0A8;
    private static final int WARN = 0xFFE0B040;
    private static final int VALUE_X = 120;

    private EditBox targetBox;
    private boolean fieldInitialised;

    public GearboxScreen(GearboxMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = 224;
        imageHeight = 164; // room for the clutch mode button (Prerelease12)
    }

    @Override
    protected void init() {
        super.init();
        targetBox = new EditBox(font, leftPos + VALUE_X, topPos + 20, 60, 16, Component.empty());
        targetBox.setMaxLength(5);
        targetBox.setFilter(text -> text.chars().allMatch(Character::isDigit));
        addRenderableWidget(targetBox);
        addRenderableWidget(Button.builder(Component.translatable(KEY + "apply"), b -> apply())
                .bounds(leftPos + imageWidth - 68, topPos + imageHeight - 26, 60, 20).build());
        // Clutch mode (Prerelease12): STANDARD for fast engines, HEAVY_DUTY for slow ones with huge torque.
        clutchButton = addRenderableWidget(Button.builder(clutchLabel(), b -> minecraft.gameMode.handleInventoryButtonClick(
                        menu.containerId, GearboxMenu.BUTTON_CLUTCH_MODE))
                .bounds(leftPos + 8, topPos + imageHeight - 26, 120, 20)
                .tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable(KEY + "clutch_mode.tooltip")))
                .build());
        fieldInitialised = false;
    }

    private Button clutchButton;

    private Component clutchLabel() {
        return Component.translatable(KEY + "clutch_mode", Component.translatable(KEY + "clutch_mode."
                + (menu.hasFlag(GearboxMenu.FLAG_HEAVY_CLUTCH) ? "heavy_duty" : "standard")));
    }

    private void apply() {
        String text = targetBox.getValue();
        if (!text.isEmpty()) {
            int value = Math.min(GearboxMath.MAX_TARGET_RPM, Integer.parseInt(text));
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, value);
        }
        fieldInitialised = false;
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (clutchButton != null) {
            clutchButton.setMessage(clutchLabel());
        }
        if (!fieldInitialised && menu.hasFlag(1) && !targetBox.isFocused()) {
            targetBox.setValue(Integer.toString(menu.value(GearboxMenu.DATA_TARGET)));
            fieldInitialised = true;
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            apply();
            return true;
        }
        if (targetBox.isFocused() && keyCode != GLFW.GLFW_KEY_ESCAPE) {
            targetBox.keyPressed(keyCode, scanCode, modifiers);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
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
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 8, 6, TEXT, false);
        graphics.drawString(font, Component.translatable(KEY + "target"), 8, 24, DIM, false);
        double ratio = menu.value(GearboxMenu.DATA_RATIO_MILLI) / 1000.0;
        row(graphics, 0, Component.translatable(KEY + "ratio"), Component.literal(GearboxControllerBlockEntity.fmtRatio(ratio)));
        int s1 = menu.value(GearboxMenu.DATA_STAGE1);
        int s2 = menu.value(GearboxMenu.DATA_STAGE2);
        Component stages = s1 < 0 || s1 >= GearboxMath.STAGE_PAIRS.size() || s2 < 0 || s2 >= GearboxMath.STAGE_PAIRS.size()
                ? Component.translatable(KEY + "stages.cvt")
                : Component.literal(GearboxMath.STAGE_PAIRS.get(s1).label() + " + " + GearboxMath.STAGE_PAIRS.get(s2).label());
        row(graphics, 1, Component.translatable(KEY + "stages"), stages);
        row(graphics, 2, Component.translatable(KEY + "input"), Component.literal(menu.value(GearboxMenu.DATA_INPUT_RPM) + " RPM"));
        row(graphics, 3, Component.translatable(KEY + "output"), Component.literal(menu.value(GearboxMenu.DATA_OUTPUT_RPM) + " RPM"));
        ClutchCoupling.State[] states = ClutchCoupling.State.values();
        int clutch = Math.max(0, Math.min(states.length - 1, menu.value(GearboxMenu.DATA_CLUTCH)));
        row(graphics, 5, Component.translatable(KEY + "clutch"),
                Component.translatable(KEY + "clutch." + states[clutch].name().toLowerCase(Locale.ROOT)));
        row(graphics, 4, Component.translatable(KEY + "loss"),
                Component.literal(String.format(Locale.ROOT, "%.2f kW", menu.value(GearboxMenu.DATA_LOSS_W) / 1000.0)));
        if (!menu.hasFlag(2)) {
            graphics.drawString(font, Component.translatable(KEY + "unavailable"), 8, 112, WARN, false);
        } else if (menu.hasFlag(8)) {
            graphics.drawString(font, Component.translatable(KEY + "out_of_range"), 8, 112, WARN, false);
        }
    }

    private void row(GuiGraphics graphics, int row, Component label, Component value) {
        int y = 44 + row * 11;
        graphics.drawString(font, label, 8, y, DIM, false);
        graphics.drawString(font, value, VALUE_X, y, TEXT, false);
    }
}
