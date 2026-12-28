package net.alexthecreator.immersive_engines.client.screen;

import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.menu.GiganticPropellerMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.alexthecreator.immersive_engines.simulation.propeller.PropellerMath;

/**
 * CLIENT ONLY. Gigantic Propeller GUI: rotor slot, thrust-direction toggle and live values. TEMPORARY look: flat
 * panels (same style as the gearbox GUI).
 */
public class GiganticPropellerScreen extends AbstractContainerScreen<GiganticPropellerMenu> {
    private static final String KEY = "gui." + ImmersiveEngines.MOD_ID + ".gigantic_propeller.";
    private static final int TEXT = VanillaGui.TEXT;
    private static final int DIM = VanillaGui.DIM;
    private static final int WARN = VanillaGui.WARN;

    private Button directionButton;
    private static final int DIRECTION_Y = 88;

    public GiganticPropellerScreen(GiganticPropellerMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = 176;
        imageHeight = GiganticPropellerMenu.INVENTORY_Y + 58 + 18 + 6;
        inventoryLabelY = GiganticPropellerMenu.INVENTORY_Y - 10;
    }

    @Override
    protected void init() {
        super.init();
        // "Direction:" label on the left (drawn in renderLabels), the button takes the rest of the row.
        int buttonX = 8 + font.width(Component.translatable(KEY + "direction")) + 4;
        directionButton = addRenderableWidget(Button.builder(directionLabel(),
                        b -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, GiganticPropellerMenu.BUTTON_TOGGLE_DIRECTION))
                .bounds(leftPos + buttonX, topPos + DIRECTION_Y, imageWidth - 8 - buttonX, 18).build());
    }

    private Component directionLabel() {
        // Short GUI labels (the button shares its row with the "Direction:" label).
        return Component.translatable(KEY + "direction." + (menu.hasFlag(GiganticPropellerMenu.FLAG_PUSH) ? "push" : "pull"));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        directionButton.setMessage(directionLabel());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        VanillaGui.panel(graphics, leftPos, topPos, imageWidth, imageHeight);
        for (Slot slot : menu.slots) {
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            VanillaGui.slot(graphics, x, y);
            if (slot.index == 0 && menu.isLocked()) { // locked rotor slot: amber frame
                graphics.renderOutline(x - 1, y - 1, 18, 18, WARN);
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, 8, 6, TEXT, false);
        graphics.drawString(font, Component.translatable(KEY + "direction"), 8, DIRECTION_Y + 5, DIM, false);
        graphics.drawString(font, Component.translatable(KEY + "rotor"), 8, GiganticPropellerMenu.ROTOR_SLOT_Y + 4, DIM, false);
        int y = 54;
        row(graphics, y, Component.translatable(KEY + "input"), Component.literal(menu.value(GiganticPropellerMenu.DATA_INPUT_RPM) + " RPM"));
        row(graphics, y + 10, Component.translatable(KEY + "rotor_speed"), Component.literal(menu.value(GiganticPropellerMenu.DATA_ROTOR_RPM) + " RPM"));
        row(graphics, y + 20, Component.translatable(KEY + "thrust"), Component.literal(PropellerMath.formatForce(menu.value(GiganticPropellerMenu.DATA_THRUST_10PN) * 10.0)));
        Component status = null;
        if (!menu.hasFlag(GiganticPropellerMenu.FLAG_FORMED)) {
            status = Component.translatable(KEY + "not_formed");
        } else if (menu.isLocked()) {
            status = Component.translatable(KEY + "locked");
        } else if (!menu.hasFlag(GiganticPropellerMenu.FLAG_ON_SHIP)) {
            status = Component.translatable(KEY + "not_on_ship");
        }
        if (status != null) {
            graphics.drawString(font, status, 8, 18, WARN, false); // under the title, away from the inventory label
        }
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, DIM, false);
    }

    private void row(GuiGraphics graphics, int y, Component label, Component value) {
        graphics.drawString(font, label, 8, y, DIM, false);
        graphics.drawString(font, value, 100, y, TEXT, false);
    }
}
