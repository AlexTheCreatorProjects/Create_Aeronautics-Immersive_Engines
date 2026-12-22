package net.alexthecreator.immersive_engines.menu;

import net.alexthecreator.immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.immersive_engines.simulation.engine.EngineNotice;
import net.alexthecreator.immersive_engines.simulation.engine.EngineState;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Engine controller GUI menu (common side). No item slots. Values are synced by vanilla data slots, which are sent as
 * 16-bit shorts, so every value is scaled to stay within ±32767 (units in the constant names).
 * Player actions use vanilla menu-button clicks: the server checks the open menu id and {@link #stillValid} before
 * calling {@link #clickMenuButton}, which then re-validates the controller block entity itself.
 */
public class EngineControllerMenu extends AbstractContainerMenu {
    public static final int DATA_STATE = 0;
    public static final int DATA_NOTICE = 1;
    public static final int DATA_RPM = 2;
    public static final int DATA_THROTTLE_PCT = 3;
    public static final int DATA_TEMP_DECI_C = 4;
    /** gross combustion torque (before friction/load) */
    public static final int DATA_TORQUE_DECI_NM = 5;
    /** gross combustion power */
    public static final int DATA_POWER_DECA_W = 6;
    public static final int DATA_FUEL_MB = 7;
    public static final int DATA_FUEL_CAPACITY_MB = 8;
    public static final int DATA_ENERGY_FE = 9;
    public static final int DATA_ENERGY_CAPACITY_FE = 10;
    public static final int DATA_LOAD_DECI_NM = 11;
    public static final int DATA_FUEL_RATE_CENTI_MB_S = 12;
    /**
     * bit 0: formed, bit 1: structure available (complete and loaded), bit 2: throttle controlled by redstone
     */
    public static final int DATA_FLAGS = 13;
    // Telemetry page (diagnostics only)
    /** lifetime running time, whole minutes */
    public static final int DATA_RUN_MINUTES = 14;
    /** lifetime successful starts (state reached RUNNING) */
    public static final int DATA_STARTS = 15;
    /** lifetime fuel burnt, whole litres (1 L = 1000 mB) */
    public static final int DATA_FUEL_USED_L = 16;
    /** 0 = no drivetrain network cached, else HighSpeedNetwork.Status ordinal + 1 */
    public static final int DATA_NET_STATUS = 17;
    public static final int DATA_NET_NODES = 18;
    public static final int DATA_NET_MEMBERS = 19;
    /** formed Engine Ports in power-output mode */
    public static final int DATA_POWER_PORTS = 20;
    /** strongest start/stop signal, −1 = no such port */
    public static final int DATA_RS_START_SIGNAL = 21;
    /** strongest throttle signal, −1 = no such port */
    public static final int DATA_RS_THROTTLE_SIGNAL = 22;
    /** formed redstone-output ports */
    public static final int DATA_RS_OUTPUT_PORTS = 23;
    /** Engine condition, 0..1000 (‰). */
    public static final int DATA_CONDITION_PERMILLE = 24;
    /** Oil life, 0..1000 (‰). */
    public static final int DATA_OIL_PERMILLE = 25;
    /** External cooling (Prerelease6): coolant tank mB, hot coolant tank mB, heat carried off in daW. */
    public static final int DATA_COOLANT_IN_MB = 26;
    public static final int DATA_COOLANT_OUT_MB = 27;
    public static final int DATA_EXT_COOLING_DECA_W = 28;
    public static final int DATA_COUNT = 29;

    private static final double MAX_USE_DISTANCE_SQ = 8.0 * 8.0;

    // Upgrades page (Prerelease5): slot positions inside the 244×184 panel.
    public static final int UPGRADE_SLOT_X = 12;
    public static final int UPGRADE_SLOT_Y = 30;
    public static final int UPGRADE_SLOT_STEP = 24;
    public static final int INVENTORY_X = 42;
    public static final int INVENTORY_Y = 102;
    private static final int UPGRADE_SLOTS = net.alexthecreator.immersive_engines.simulation.engine.EngineUpgrades.SLOTS;
    private static final int PLAYER_SLOTS = 36;

    /** Client only: the screen shows the upgrades page (slots are inactive on the other pages). */
    private boolean upgradesPageVisible;

    private final ContainerLevelAccess access;
    private final ContainerData data;

    /** Client constructor (from the open-menu packet). */
    public EngineControllerMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        this(containerId, playerInventory, extraData.readBlockPos(), new SimpleContainerData(DATA_COUNT));
    }

    private EngineControllerMenu(int containerId, Inventory playerInventory, BlockPos pos, ContainerData data) {
        this(containerId, playerInventory, pos, data, new net.alexthecreator.immersive_engines.block.entity.EngineUpgradeInventory(() -> {
        }, upgrade -> !(playerInventory.player.level().getBlockEntity(pos) instanceof EngineControllerBlockEntity be)
                || be.engineType().allowsUpgrade(upgrade)));
    }

    /** Client and server: the engine type (Prerelease12.6), or null if the controller is gone. */
    public net.alexthecreator.immersive_engines.api.engine.@org.jetbrains.annotations.Nullable EngineType engineType() {
        return access.evaluate((level, pos) -> level.getBlockEntity(pos) instanceof EngineControllerBlockEntity be ? be.engineType() : null, null);
    }

    /** Server constructor. */
    public EngineControllerMenu(int containerId, Inventory playerInventory, EngineControllerBlockEntity controller, ContainerData data) {
        this(containerId, playerInventory, controller.getBlockPos(), data, controller.upgradeInventory());
    }

    private EngineControllerMenu(int containerId, Inventory playerInventory, BlockPos pos, ContainerData data,
                                 net.neoforged.neoforge.items.IItemHandler upgrades) {
        super(IEMenuTypes.ENGINE_CONTROLLER.get(), containerId);
        checkContainerDataCount(data, DATA_COUNT);
        this.access = ContainerLevelAccess.create(playerInventory.player.level(), pos);
        this.data = data;
        addDataSlots(data);
        for (int i = 0; i < UPGRADE_SLOTS; i++) {
            addSlot(new PageSlot(upgrades, i, UPGRADE_SLOT_X + i * UPGRADE_SLOT_STEP, UPGRADE_SLOT_Y));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new PlayerPageSlot(playerInventory, col + row * 9 + 9, INVENTORY_X + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new PlayerPageSlot(playerInventory, col, INVENTORY_X + col * 18, INVENTORY_Y + 58));
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return access.evaluate((level, pos) -> level.getBlockEntity(pos) instanceof EngineControllerBlockEntity
                && player.distanceToSqr(Vec3.atCenterOf(pos)) <= MAX_USE_DISTANCE_SQ, true);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        return access.evaluate((level, pos) -> !level.isClientSide
                && level.getBlockEntity(pos) instanceof EngineControllerBlockEntity controller
                && controller.handleButton(id), false);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        net.minecraft.world.inventory.Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < UPGRADE_SLOTS) {
            if (!moveItemStackTo(stack, UPGRADE_SLOTS, UPGRADE_SLOTS + PLAYER_SLOTS, true)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, 0, UPGRADE_SLOTS, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    // ---------------------------------------------------------------- upgrades page slots

    /** Upgrades currently in the upgrade slots (client: as synced). */
    public net.alexthecreator.immersive_engines.simulation.engine.EngineUpgrades installedUpgrades() {
        java.util.List<ItemStack> stacks = new java.util.ArrayList<>();
        for (int i = 0; i < UPGRADE_SLOTS; i++) {
            stacks.add(slots.get(i).getItem());
        }
        return net.alexthecreator.immersive_engines.block.entity.EngineUpgradeInventory.summarize(stacks);
    }

    /** Client: called by the screen when the page changes. */
    public void setUpgradesPageVisible(boolean visible) {
        upgradesPageVisible = visible;
    }

    /** An upgrade slot: rules (type, per-type limit, no duplicate types) come from the EngineUpgradeInventory. */
    private final class PageSlot extends net.neoforged.neoforge.items.SlotItemHandler {
        PageSlot(net.neoforged.neoforge.items.IItemHandler handler, int index, int x, int y) {
            super(handler, index, x, y);
        }

        /**
         * Per-type limit (Insulation 4, others 1). NeoForge 21.1.265's SlotItemHandler only uses the handler's slot limit
         * here (4 for every slot), which let the GUI put 4 of any upgrade in (user report, Prerelease5.1).
         */
        @Override
        public int getMaxStackSize(ItemStack stack) {
            return Math.min(super.getMaxStackSize(stack),
                    net.alexthecreator.immersive_engines.block.entity.EngineUpgradeInventory.maxCount(stack));
        }

        @Override
        public boolean isActive() {
            return upgradesPageVisible;
        }
    }

    /** Player inventory slot, shown only on the upgrades page. */
    private final class PlayerPageSlot extends net.minecraft.world.inventory.Slot {
        PlayerPageSlot(Inventory inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean isActive() {
            return upgradesPageVisible;
        }
    }

    // ---------------------------------------------------------------- client-side accessors (decoded units)

    public EngineState state() {
        int ordinal = data.get(DATA_STATE);
        EngineState[] values = EngineState.values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : EngineState.STOPPED;
    }

    public EngineNotice notice() {
        return EngineNotice.byOrdinal(data.get(DATA_NOTICE));
    }

    public int rpm() {
        return data.get(DATA_RPM);
    }

    public int throttlePercent() {
        return data.get(DATA_THROTTLE_PCT);
    }

    public double temperatureC() {
        return data.get(DATA_TEMP_DECI_C) / 10.0;
    }

    public double torqueNm() {
        return data.get(DATA_TORQUE_DECI_NM) / 10.0;
    }

    public double powerKw() {
        return data.get(DATA_POWER_DECA_W) / 100.0;
    }

    public int fuelMb() {
        return data.get(DATA_FUEL_MB);
    }

    public int fuelCapacityMb() {
        return data.get(DATA_FUEL_CAPACITY_MB);
    }

    public int energyFe() {
        return data.get(DATA_ENERGY_FE);
    }

    public int energyCapacityFe() {
        return data.get(DATA_ENERGY_CAPACITY_FE);
    }

    public double loadNm() {
        return data.get(DATA_LOAD_DECI_NM) / 10.0;
    }

    public double fuelRateMbPerSec() {
        return data.get(DATA_FUEL_RATE_CENTI_MB_S) / 100.0;
    }

    public boolean isFormed() {
        return (data.get(DATA_FLAGS) & 1) != 0;
    }

    public boolean isStructureAvailable() {
        return (data.get(DATA_FLAGS) & 2) != 0;
    }

    public boolean isThrottleRedstoneControlled() {
        return (data.get(DATA_FLAGS) & 4) != 0;
    }

    /** Raw synced value (telemetry page). */
    public int value(int index) {
        return data.get(index);
    }
}
