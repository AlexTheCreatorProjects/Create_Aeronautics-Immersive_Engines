package net.alexthecreator.create_aeronautics_immersive_engines.menu;

import net.alexthecreator.create_aeronautics_immersive_engines.compat.sable.GiganticPropellerBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.item.custom.GiganticRotorItem;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

/**
 * Gigantic Propeller GUI (common side): the rotor slot (changeable only while the input is stopped; checked on the
 * server from live block entity data), the thrust-direction toggle (vanilla menu button {@link #BUTTON_TOGGLE_DIRECTION})
 * and live values synced as 16-bit data slots.
 */
public class GiganticPropellerMenu extends AbstractContainerMenu {
    public static final int DATA_INPUT_RPM = 0;
    public static final int DATA_ROTOR_RPM = 1;
    public static final int DATA_THRUST_10PN = 2;
    public static final int DATA_FLAGS = 3;
    public static final int DATA_COUNT = 4;

    public static final int FLAG_FORMED = 1;
    public static final int FLAG_LOCKED = 2;
    public static final int FLAG_ON_SHIP = 4;
    public static final int FLAG_PUSH = 8;

    public static final int BUTTON_TOGGLE_DIRECTION = 0;

    public static final int ROTOR_SLOT_X = 80;
    public static final int ROTOR_SLOT_Y = 32;
    public static final int INVENTORY_Y = 128;

    private static final double MAX_USE_DISTANCE_SQ = 8.0 * 8.0;

    private final ContainerLevelAccess access;
    private final ContainerData data;

    public GiganticPropellerMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        this(containerId, playerInventory, extraData.readBlockPos(), new ItemStackHandler(1), new SimpleContainerData(DATA_COUNT));
    }

    public GiganticPropellerMenu(int containerId, Inventory playerInventory, GiganticPropellerBlockEntity controller, ContainerData data) {
        this(containerId, playerInventory, controller.getBlockPos(), controller.inventory(), data);
    }

    private GiganticPropellerMenu(int containerId, Inventory playerInventory, BlockPos pos, IItemHandler rotorSlot, ContainerData data) {
        super(IEMenuTypes.GIGANTIC_PROPELLER.get(), containerId);
        checkContainerDataCount(data, DATA_COUNT);
        this.access = ContainerLevelAccess.create(playerInventory.player.level(), pos);
        this.data = data;
        addSlot(new SlotItemHandler(rotorSlot, 0, ROTOR_SLOT_X, ROTOR_SLOT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return !isLocked() && stack.getItem() instanceof GiganticRotorItem;
            }

            @Override
            public boolean mayPickup(Player player) {
                return !isLocked() && super.mayPickup(player);
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col, 8 + col * 18, INVENTORY_Y + 58));
        }
        addDataSlots(data);
    }

    @Override
    public boolean stillValid(Player player) {
        return access.evaluate((level, pos) -> level.getBlockEntity(pos) instanceof GiganticPropellerBlockEntity
                && player.distanceToSqr(Vec3.atCenterOf(pos)) <= MAX_USE_DISTANCE_SQ, true);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id != BUTTON_TOGGLE_DIRECTION) {
            return false;
        }
        return access.evaluate((level, pos) -> {
            if (level.isClientSide || !(level.getBlockEntity(pos) instanceof GiganticPropellerBlockEntity controller)) {
                return false;
            }
            controller.toggleThrustDirection();
            return true;
        }, false);
    }

    /** Shift-click: rotor slot ↔ player inventory. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index == 0) {
            if (!slot.mayPickup(player) || !moveItemStackTo(stack, 1, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!slots.get(0).mayPlace(stack) || !moveItemStackTo(stack, 0, 1, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    public int value(int index) {
        return data.get(index);
    }

    public boolean hasFlag(int flag) {
        return (data.get(DATA_FLAGS) & flag) != 0;
    }

    /** The input shaft turns: the rotor cannot be changed. */
    public boolean isLocked() {
        return hasFlag(FLAG_LOCKED);
    }
}
