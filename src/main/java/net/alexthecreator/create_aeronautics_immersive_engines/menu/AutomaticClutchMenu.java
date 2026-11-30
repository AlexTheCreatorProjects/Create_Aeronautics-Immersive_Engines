package net.alexthecreator.create_aeronautics_immersive_engines.menu;

import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.AutomaticClutchBlockEntity;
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
 * Automatic clutch settings GUI (common side). Typed values are sent as vanilla menu-button clicks (VarInt ids):
 * {@code id = field × ID_FIELD_STRIDE + value}. The server re-checks the menu, distance and block entity and clamps
 * the values, so a modified client cannot set anything out of range.
 */
public class AutomaticClutchMenu extends AbstractContainerMenu {
    public static final int DATA_THRESHOLD = 0;
    public static final int DATA_RECONNECT = 1;
    public static final int DATA_ENGAGED = 2;
    public static final int DATA_SPEED = 3;
    public static final int DATA_COUNT = 4;

    public static final int ID_FIELD_STRIDE = 100_000;
    public static final int FIELD_THRESHOLD = 0;
    public static final int FIELD_RECONNECT = 1;

    private static final double MAX_USE_DISTANCE_SQ = 8.0 * 8.0;

    private final ContainerLevelAccess access;
    private final ContainerData data;

    /** Client constructor (from the open-menu packet). */
    public AutomaticClutchMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        this(containerId, playerInventory, extraData.readBlockPos(), new SimpleContainerData(DATA_COUNT));
    }

    /** Server constructor. */
    public AutomaticClutchMenu(int containerId, Inventory playerInventory, AutomaticClutchBlockEntity clutch, ContainerData data) {
        this(containerId, playerInventory, clutch.getBlockPos(), data);
    }

    private AutomaticClutchMenu(int containerId, Inventory playerInventory, BlockPos pos, ContainerData data) {
        super(ModMenuTypes.AUTOMATIC_CLUTCH.get(), containerId);
        checkContainerDataCount(data, DATA_COUNT);
        this.access = ContainerLevelAccess.create(playerInventory.player.level(), pos);
        this.data = data;
        addDataSlots(data);
    }

    public static int buttonId(int field, int value) {
        return field * ID_FIELD_STRIDE + Math.max(0, Math.min(ID_FIELD_STRIDE - 1, value));
    }

    @Override
    public boolean stillValid(Player player) {
        return access.evaluate((level, pos) -> level.getBlockEntity(pos) instanceof AutomaticClutchBlockEntity
                && player.distanceToSqr(Vec3.atCenterOf(pos)) <= MAX_USE_DISTANCE_SQ, true);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < 0) {
            return false;
        }
        int field = id / ID_FIELD_STRIDE;
        int value = id % ID_FIELD_STRIDE;
        return access.evaluate((level, pos) -> {
            if (level.isClientSide || !(level.getBlockEntity(pos) instanceof AutomaticClutchBlockEntity clutch)) {
                return false;
            }
            switch (field) {
                case FIELD_THRESHOLD -> clutch.setThresholdRpm(value);
                case FIELD_RECONNECT -> clutch.setReconnectRpm(value);
                default -> {
                    return false;
                }
            }
            return true;
        }, false);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    public int thresholdRpm() {
        return data.get(DATA_THRESHOLD);
    }

    public int reconnectRpm() {
        return data.get(DATA_RECONNECT);
    }

    public boolean engaged() {
        return data.get(DATA_ENGAGED) != 0;
    }

    public int speedRpm() {
        return data.get(DATA_SPEED);
    }
}
