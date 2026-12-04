package net.alexthecreator.create_aeronautics_immersive_engines.menu;

import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.engine.EngineNotice;
import net.alexthecreator.create_aeronautics_immersive_engines.simulation.engine.EngineState;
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
    /** bit 0: formed, bit 1: structure available (complete and loaded), bit 2: throttle controlled by redstone */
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
    public static final int DATA_COUNT = 26;

    private static final double MAX_USE_DISTANCE_SQ = 8.0 * 8.0;

    private final ContainerLevelAccess access;
    private final ContainerData data;

    /** Client constructor (from the open-menu packet). */
    public EngineControllerMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        this(containerId, playerInventory, extraData.readBlockPos(), new SimpleContainerData(DATA_COUNT));
    }

    /** Server constructor. */
    public EngineControllerMenu(int containerId, Inventory playerInventory, EngineControllerBlockEntity controller, ContainerData data) {
        this(containerId, playerInventory, controller.getBlockPos(), data);
    }

    private EngineControllerMenu(int containerId, Inventory playerInventory, BlockPos pos, ContainerData data) {
        super(IEMenuTypes.ENGINE_CONTROLLER.get(), containerId);
        checkContainerDataCount(data, DATA_COUNT);
        this.access = ContainerLevelAccess.create(playerInventory.player.level(), pos);
        this.data = data;
        addDataSlots(data);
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
        return ItemStack.EMPTY; // no slots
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
