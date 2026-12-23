package net.alexthecreator.immersive_engines.menu;

import net.alexthecreator.immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.immersive_engines.simulation.engine.EnginePart;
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
 * Universal engine maintenance screen (Prerelease12.7), opened from any engine's Maintenance Hatch: every part's
 * condition with a repair button (one Engine Repair Kit from the inventory each), the oil with a change button (one
 * Engine Oil), and the exhaust deposits (burnt off by running hard, no repair). The server re-checks everything.
 */
public class MaintenanceMenu extends AbstractContainerMenu {
    /** Part conditions in per mille, {@link EnginePart} order; -1 = the engine has no such part. */
    public static final int DATA_PARTS = 0;
    public static final int DATA_OIL = EnginePart.values().length;
    /** Deposits in per mille; -1 = no deposits (electric). */
    public static final int DATA_DEPOSITS = DATA_OIL + 1;
    public static final int DATA_TEMPERATURE = DATA_OIL + 2;
    /** Bit 1: engine active (cranking, running, stopping). */
    public static final int DATA_FLAGS = DATA_OIL + 3;
    public static final int DATA_COUNT = DATA_OIL + 4;
    public static final int FLAG_ACTIVE = 1;

    /** Button ids: {@link EnginePart} ordinal = repair that part; this = change the oil. */
    public static final int BUTTON_CHANGE_OIL = 100;

    private static final double MAX_USE_DISTANCE_SQ = 8.0 * 8.0;

    private final ContainerLevelAccess access;
    private final ContainerData data;

    /**
     * Client constructor (from the open-menu packet). The packet carries the current values too (12.7.1), so the
     * screen opens with the right rows and buttons instead of showing all of them until the first data sync (flicker).
     */
    public MaintenanceMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        this(containerId, playerInventory, extraData.readBlockPos(), readData(extraData));
    }

    /** Open-menu packet: the controller position, then every data value (read by the client constructor). */
    public static void writeOpenData(RegistryFriendlyByteBuf buf, EngineControllerBlockEntity controller) {
        buf.writeBlockPos(controller.getBlockPos());
        ContainerData data = controller.maintenanceData();
        for (int i = 0; i < DATA_COUNT; i++) {
            buf.writeInt(data.get(i));
        }
    }

    private static ContainerData readData(RegistryFriendlyByteBuf buf) {
        SimpleContainerData data = new SimpleContainerData(DATA_COUNT);
        for (int i = 0; i < DATA_COUNT; i++) {
            data.set(i, buf.readInt());
        }
        return data;
    }

    /** Server constructor. */
    public MaintenanceMenu(int containerId, Inventory playerInventory, EngineControllerBlockEntity controller) {
        this(containerId, playerInventory, controller.getBlockPos(), controller.maintenanceData());
    }

    private MaintenanceMenu(int containerId, Inventory playerInventory, BlockPos pos, ContainerData data) {
        super(IEMenuTypes.MAINTENANCE.get(), containerId);
        checkContainerDataCount(data, DATA_COUNT);
        this.access = ContainerLevelAccess.create(playerInventory.player.level(), pos);
        this.data = data;
        addDataSlots(data);
    }

    @Override
    public boolean stillValid(Player player) {
        return access.evaluate((level, pos) -> level.getBlockEntity(pos) instanceof EngineControllerBlockEntity engine
                && engine.isFormed() && player.distanceToSqr(Vec3.atCenterOf(pos)) <= MAX_USE_DISTANCE_SQ, true);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        EnginePart[] parts = EnginePart.values();
        if (id != BUTTON_CHANGE_OIL && (id < 0 || id >= parts.length)) {
            return false;
        }
        return access.evaluate((level, pos) -> {
            if (level.isClientSide || !(level.getBlockEntity(pos) instanceof EngineControllerBlockEntity engine)) {
                return false;
            }
            engine.serviceFromScreen(player, id == BUTTON_CHANGE_OIL ? null : parts[id]);
            return true;
        }, false);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    public int value(int index) {
        return data.get(index);
    }

    public boolean isActive() {
        return (data.get(DATA_FLAGS) & FLAG_ACTIVE) != 0;
    }
}
