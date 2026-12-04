package net.alexthecreator.create_aeronautics_immersive_engines.client.screen;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.menu.AutomaticClutchMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.lwjgl.glfw.GLFW;

/**
 * CLIENT ONLY. Automatic clutch settings: two number fields (disengage above / re-engage below, RPM) and an
 * Apply button (Enter also applies). The server clamps the values; the fields show what the server accepted after
 * applying. TEMPORARY look: flat panels.
 */
public class AutomaticClutchScreen extends AbstractContainerScreen<AutomaticClutchMenu> {
    private static final String KEY = "gui." + CreateAeronauticsImmersiveEngines.MOD_ID + ".automatic_clutch.";
    private static final int PANEL = 0xF0202428;
    private static final int BORDER = 0xFF5A6068;
    private static final int TEXT = 0xFFE0E0E0;
    private static final int DIM = 0xFF9AA0A8;
    private static final int GOOD = 0xFF6FD06F;
    private static final int WARN = 0xFFE0B040;
    /** Left edge of the number fields; leaves room for the longest label. */
    private static final int FIELD_X = 156;

    private EditBox thresholdBox;
    private EditBox reconnectBox;
    /** Fields are filled from the synced data once it has arrived (data slots come after the screen opens). */
    private boolean fieldsInitialised;

    public AutomaticClutchScreen(AutomaticClutchMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = 224;
        imageHeight = 112;
    }

    @Override
    protected void init() {
        super.init();
        thresholdBox = numberBox(leftPos + FIELD_X, topPos + 22);
        reconnectBox = numberBox(leftPos + FIELD_X, topPos + 44);
        addRenderableWidget(Button.builder(Component.translatable(KEY + "apply"), b -> apply())
                .bounds(leftPos + imageWidth - 68, topPos + imageHeight - 26, 60, 20).build());
        fieldsInitialised = false;
    }

    private EditBox numberBox(int x, int y) {
        EditBox box = new EditBox(font, x, y, 60, 16, Component.empty());
        box.setMaxLength(5);
        box.setFilter(text -> text.chars().allMatch(Character::isDigit));
        addRenderableWidget(box);
        return box;
    }

    private void apply() {
        send(AutomaticClutchMenu.FIELD_THRESHOLD, thresholdBox.getValue());
        send(AutomaticClutchMenu.FIELD_RECONNECT, reconnectBox.getValue());
        fieldsInitialised = false; // show the server-clamped values once they sync back
    }

    private void send(int field, String text) {
        if (!text.isEmpty()) {
            int value = Integer.parseInt(text);
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, AutomaticClutchMenu.buttonId(field, value));
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (!fieldsInitialised && menu.thresholdRpm() > 0 && !thresholdBox.isFocused() && !reconnectBox.isFocused()) {
            thresholdBox.setValue(Integer.toString(menu.thresholdRpm()));
            reconnectBox.setValue(Integer.toString(menu.reconnectRpm()));
            fieldsInitialised = true;
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
            apply();
            return true;
        }
        // Typing in a field must not close the screen with the inventory key.
        EditBox focused = thresholdBox.isFocused() ? thresholdBox : reconnectBox.isFocused() ? reconnectBox : null;
        if (focused != null && keyCode != GLFW.GLFW_KEY_ESCAPE) {
            focused.keyPressed(keyCode, scanCode, modifiers);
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
        graphics.drawString(font, Component.translatable(KEY + "threshold"), 8, 26, DIM, false);
        graphics.drawString(font, Component.translatable(KEY + "reconnect"), 8, 48, DIM, false);
        boolean engaged = menu.engaged();
        graphics.drawString(font, Component.translatable(KEY + (engaged ? "engaged" : "disengaged")), 8, 70, engaged ? GOOD : WARN, false);
        graphics.drawString(font, Component.translatable(KEY + "speed", menu.speedRpm()), 8, 82, DIM, false);
    }
}
