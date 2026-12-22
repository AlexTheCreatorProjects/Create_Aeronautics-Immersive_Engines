package net.alexthecreator.immersive_engines.client.screen;

import net.alexthecreator.immersive_engines.simulation.engine.EngineMaintenance;
import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.immersive_engines.simulation.engine.EngineNotice;
import net.alexthecreator.immersive_engines.simulation.engine.EngineState;
import net.alexthecreator.immersive_engines.menu.EngineControllerMenu;
import net.alexthecreator.immersive_engines.simulation.drivetrain.HighSpeedNetwork;
import net.alexthecreator.immersive_engines.simulation.drivetrain.NetworkDiagnostics;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * CLIENT ONLY. Engine controller GUI: shows the synced engine values and sends button clicks (validated server-side).
 * TEMPORARY look: flat panels drawn with fills, no texture yet.
 */
public class EngineControllerScreen extends AbstractContainerScreen<EngineControllerMenu> {
    private static final String KEY = "gui." + ImmersiveEngines.MOD_ID + ".engine.";
    private static final int PANEL = 0xF0202428;
    private static final int BORDER = 0xFF5A6068;
    private static final int TEXT = 0xFFE0E0E0;
    private static final int DIM = 0xFF9AA0A8;
    private static final int GOOD = 0xFF6FD06F;
    private static final int WARN = 0xFFE0B040;
    private static final int BAD = 0xFFE05050;
    /** Left edge of the value column; leaves room for the longest label ("Combustion torque"). */
    private static final int VALUE_X = 124;

    /** Page 0 = live control, 1 = telemetry (diagnostics only), 2 = upgrades (slots + inventory). */
    private int page;
    private final List<Button> controlButtons = new ArrayList<>();
    private Button controlTab;
    private Button telemetryTab;
    private Button upgradesTab;
    /** Page buttons sit left of the panel, outside its bounds. */
    private static final int TAB_WIDTH = 62;

    public EngineControllerScreen(EngineControllerMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        imageWidth = 244;
        imageHeight = 184;
    }

    @Override
    protected void init() {
        super.init();
        int y = topPos + imageHeight - 26;
        controlButtons.clear();
        controlButtons.add(addRenderableWidget(button("start", EngineControllerBlockEntity.BUTTON_START, leftPos + 8, y, 50)));
        controlButtons.add(addRenderableWidget(button("stop", EngineControllerBlockEntity.BUTTON_STOP, leftPos + 62, y, 50)));
        controlButtons.add(addRenderableWidget(button("throttle_down", EngineControllerBlockEntity.BUTTON_THROTTLE_DOWN, leftPos + imageWidth - 80, y, 34)));
        controlButtons.add(addRenderableWidget(button("throttle_up", EngineControllerBlockEntity.BUTTON_THROTTLE_UP, leftPos + imageWidth - 42, y, 34)));
        int tabX = leftPos - TAB_WIDTH - 4;
        controlTab = addRenderableWidget(Button.builder(Component.translatable(KEY + "page.control"), b -> setPage(0))
                .bounds(tabX, topPos + 4, TAB_WIDTH, 16).build());
        telemetryTab = addRenderableWidget(Button.builder(Component.translatable(KEY + "page.telemetry"), b -> setPage(1))
                .bounds(tabX, topPos + 22, TAB_WIDTH, 16).build());
        upgradesTab = addRenderableWidget(Button.builder(Component.translatable(KEY + "page.upgrades"), b -> setPage(2))
                .bounds(tabX, topPos + 40, TAB_WIDTH, 16).build());
        setPage(page);
    }

    private void setPage(int newPage) {
        page = newPage;
        for (Button b : controlButtons) {
            b.visible = page == 0;
        }
        controlTab.active = page != 0;
        telemetryTab.active = page != 1;
        upgradesTab.active = page != 2;
        menu.setUpgradesPageVisible(page == 2);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        smoothCoolant();
        boolean redstoneThrottle = menu.isThrottleRedstoneControlled();
        controlButtons.get(2).active = !redstoneThrottle;
        controlButtons.get(3).active = !redstoneThrottle;
    }

    /*
     * Coolant readout: pipes move fluid in bursts, so the raw tank levels flicker (e.g. 990 ↔ 1000 mB every tick).
     * Average over about a second and show it in steps of COOLANT_STEP_MB.
     */
    private static final int COOLANT_STEP_MB = 10;
    private double avgColdMb = Double.NaN;
    private double avgHotMb;
    private int shownColdMb;
    private int shownHotMb;

    private void smoothCoolant() {
        int cold = menu.value(EngineControllerMenu.DATA_COOLANT_IN_MB);
        int hot = menu.value(EngineControllerMenu.DATA_COOLANT_OUT_MB);
        if (Double.isNaN(avgColdMb)) {
            avgColdMb = shownColdMb = cold;
            avgHotMb = shownHotMb = hot;
            return;
        }
        avgColdMb += 0.15 * (cold - avgColdMb);
        avgHotMb += 0.15 * (hot - avgHotMb);
        shownColdMb = steadied(shownColdMb, avgColdMb, cold);
        shownHotMb = steadied(shownHotMb, avgHotMb, hot);
    }

    private static int steadied(int shown, double average, int raw) {
        if (raw == 0 && average < COOLANT_STEP_MB) {
            return 0; // empty is empty
        }
        int target = (int) (Math.round(average / COOLANT_STEP_MB) * COOLANT_STEP_MB);
        // Hysteresis: an average hovering between two steps (e.g. 995 for 990 ↔ 1000) keeps the shown value.
        return target != shown && Math.abs(average - shown) > 0.7 * COOLANT_STEP_MB ? target : shown;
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
        if (page == 2) {
            for (net.minecraft.world.inventory.Slot slot : menu.slots) {
                int x = leftPos + slot.x - 1;
                int y = topPos + slot.y - 1;
                graphics.fill(x, y, x + 18, y + 18, BORDER);
                graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xFF101214);
            }
            return;
        }
        if (page != 0) {
            return;
        }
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
        if (page == 2) {
            renderUpgrades(graphics);
            return;
        }
        if (page == 1) {
            renderTelemetry(graphics);
            return;
        }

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
        } else if (menu.value(EngineControllerMenu.DATA_CONDITION_PERMILLE) < EngineMaintenance.WORN * 1000) {
            graphics.drawString(font, Component.translatable(KEY + "warning.worn"), 8, 30, WARN, false);
        } else if (menu.value(EngineControllerMenu.DATA_OIL_PERMILLE) < EngineMaintenance.OIL_LOW * 1000) {
            graphics.drawString(font, Component.translatable(KEY + "warning.oil"), 8, 30, WARN, false);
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

        // amount includes fuel this engine cannot burn (the notice then says "Wrong fuel")
        var engineType = menu.engineType();
        if (engineType != null && engineType.isElectric()) {
            // Prerelease12.6: an electric engine burns no fuel; its "fuel units" are FE from the energy buffer
            graphics.drawString(font, Component.translatable(KEY + "energy_use", fmt(menu.fuelRateMbPerSec() * engineType.fePerFuelUnit() / 20.0)),
                    8, 102, DIM, false);
        } else {
            graphics.drawString(font, Component.translatable(KEY + "fuel", menu.fuelMb(), menu.fuelCapacityMb(), fmt(menu.fuelRateMbPerSec())),
                    8, 102, DIM, false);
        }
        graphics.drawString(font, Component.translatable(KEY + "energy", menu.energyFe(), menu.energyCapacityFe()),
                8, 126, DIM, false);
        graphics.drawString(font, Component.translatable(KEY + (menu.isThrottleRedstoneControlled() ? "throttle_redstone" : "throttle_label")),
                imageWidth - 80, imageHeight - 36, menu.isThrottleRedstoneControlled() ? WARN : DIM, false);
    }

    /** Upgrades page: three slots (one type each), what the installed set does, and the player inventory. */
    private void renderUpgrades(GuiGraphics graphics) {
        String u = KEY + "upgrades.";
        graphics.drawString(font, Component.translatable(u + "slots"), EngineControllerMenu.UPGRADE_SLOT_X - 1,
                EngineControllerMenu.UPGRADE_SLOT_Y - 11, DIM, false);
        var up = menu.installedUpgrades();
        List<Component> effects = new ArrayList<>();
        if (up.insulation() > 0) {
            effects.add(Component.translatable(u + "insulation", up.insulation(), pct(up.soundFactor()),
                    pct(1 - net.alexthecreator.immersive_engines.simulation.engine.EngineUpgrades.INSULATION_COOLING_LOSS * up.insulation())));
        }
        if (up.airCooling()) {
            effects.add(Component.translatable(u + "air_cooling"));
        }
        if (up.turbocharger()) {
            effects.add(Component.translatable(u + "turbocharger"));
        }
        if (up.alternator()) {
            effects.add(Component.translatable(u + "alternator"));
        }
        if (effects.isEmpty()) {
            effects.add(Component.translatable(u + "none"));
        }
        // Effects wrap at the panel width (long lines like the turbocharger's ran past the GUI, Prerelease5.1); 9 px rows
        // keep up to five rows above the inventory label.
        int y = EngineControllerMenu.UPGRADE_SLOT_Y + 20;
        int color = up.equals(net.alexthecreator.immersive_engines.simulation.engine.EngineUpgrades.NONE) ? DIM : TEXT;
        for (Component effect : effects) {
            for (net.minecraft.util.FormattedCharSequence row : font.split(effect, imageWidth - 16)) {
                graphics.drawString(font, row, 8, y, color, false);
                y += 9;
            }
        }
        graphics.drawString(font, playerInventoryTitle, EngineControllerMenu.INVENTORY_X - 1, EngineControllerMenu.INVENTORY_Y - 11, DIM, false);
    }

    private static String pct(double factor) {
        return String.format(Locale.ROOT, "%.0f", factor * 100);
    }

    /** Telemetry page: stable diagnostics, no controls. */
    private void renderTelemetry(GuiGraphics graphics) {
        String t = KEY + "telemetry.";
        int minutes = menu.value(EngineControllerMenu.DATA_RUN_MINUTES);
        telemetryLine(graphics, 0, Component.translatable(t + "run_time"),
                Component.translatable(t + "run_time.value", minutes / 60, String.format(Locale.ROOT, "%02d", minutes % 60)), TEXT);
        telemetryLine(graphics, 1, Component.translatable(t + "starts"),
                Component.literal(Integer.toString(menu.value(EngineControllerMenu.DATA_STARTS))), TEXT);
        telemetryLine(graphics, 2, Component.translatable(t + "fuel_used"),
                Component.literal(menu.value(EngineControllerMenu.DATA_FUEL_USED_L) + " L"), TEXT);
        // Specific fuel consumption from the live values: mB/s × 0.74 g/mL × 3600 s/h ÷ shaft kW.
        double shaftKw = menu.loadNm() * menu.rpm() * 2 * Math.PI / 60 / 1000;
        Component sfc = shaftKw >= 0.5 && menu.fuelRateMbPerSec() > 0
                ? Component.literal(String.format(Locale.ROOT, "%.0f g/kWh", menu.fuelRateMbPerSec() * 0.74 * 3600 / shaftKw))
                : Component.literal("-");
        telemetryLine(graphics, 3, Component.translatable(t + "sfc"), sfc, TEXT);

        double condition = menu.value(EngineControllerMenu.DATA_CONDITION_PERMILLE) / 10.0;
        double oil = menu.value(EngineControllerMenu.DATA_OIL_PERMILLE) / 10.0;
        telemetryLine(graphics, 4, Component.translatable(t + "condition"), Component.literal(fmt(condition) + " %"),
                condition <= 0 ? BAD : condition < EngineMaintenance.WORN * 100 ? WARN : TEXT);
        telemetryLine(graphics, 5, Component.translatable(t + "oil"), Component.literal(fmt(oil) + " %"),
                oil <= 0 ? BAD : oil < EngineMaintenance.OIL_LOW * 100 ? WARN : TEXT);

        int status = menu.value(EngineControllerMenu.DATA_NET_STATUS);
        HighSpeedNetwork.Status[] statuses = HighSpeedNetwork.Status.values();
        Component network = status <= 0 || status > statuses.length
                ? Component.translatable(t + "network.none")
                : Component.translatable(t + "network.value",
                Component.translatable(NetworkDiagnostics.STATUS + lower(statuses[status - 1])),
                menu.value(EngineControllerMenu.DATA_NET_NODES), menu.value(EngineControllerMenu.DATA_NET_MEMBERS));
        telemetryLine(graphics, 7, Component.translatable(t + "network"), network,
                status == HighSpeedNetwork.Status.OK.ordinal() + 1 ? GOOD : status == 0 ? DIM : WARN);
        telemetryLine(graphics, 8, Component.translatable(t + "power_ports"),
                Component.literal(Integer.toString(menu.value(EngineControllerMenu.DATA_POWER_PORTS))), TEXT);

        telemetryLine(graphics, 10, Component.translatable(t + "rs_start"), signal(menu.value(EngineControllerMenu.DATA_RS_START_SIGNAL)), TEXT);
        telemetryLine(graphics, 11, Component.translatable(t + "rs_throttle"), signal(menu.value(EngineControllerMenu.DATA_RS_THROTTLE_SIGNAL)), TEXT);
        telemetryLine(graphics, 12, Component.translatable(t + "rs_outputs"),
                Component.literal(Integer.toString(menu.value(EngineControllerMenu.DATA_RS_OUTPUT_PORTS))), TEXT);

        boolean formed = menu.isFormed();
        boolean available = menu.isStructureAvailable();
        telemetryLine(graphics, 13, Component.translatable(t + "structure"),
                Component.translatable(t + (!formed ? "structure.not_formed" : available ? "structure.ok" : "structure.unavailable")),
                !formed ? BAD : available ? GOOD : WARN);
        // External cooling (Prerelease6, two rows since Prerelease7): heat the loop carries off, and both tanks.
        int coolingDecaW = menu.value(EngineControllerMenu.DATA_EXT_COOLING_DECA_W);
        telemetryLine(graphics, 14, Component.translatable(t + "cooling"),
                Component.literal(fmt(coolingDecaW / 100.0) + " kW"), coolingDecaW > 0 ? GOOD : DIM);
        telemetryLine(graphics, 15, Component.translatable(t + "coolant"),
                Component.translatable(t + "coolant.value", shownColdMb, shownHotMb), TEXT);
    }

    private static Component signal(int value) {
        return value < 0 ? Component.translatable(KEY + "telemetry.no_port") : Component.literal(Integer.toString(value));
    }

    private void telemetryLine(GuiGraphics graphics, int row, Component label, Component value, int valueColor) {
        int y = 22 + row * 10;
        graphics.drawString(font, label, 8, y, DIM, false);
        graphics.drawString(font, value, VALUE_X, y, valueColor, false);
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
