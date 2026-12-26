package net.alexthecreator.immersive_engines.menu;

import net.alexthecreator.immersive_engines.block.entity.GearboxControllerBlockEntity;
import net.alexthecreator.immersive_engines.simulation.gearbox.GearboxMath;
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
 * Gearbox GUI (common side): one number field, the target output RPM, sent as a vanilla menu-button click whose id is
 * the value (0..{@link GearboxMath#MAX_TARGET_RPM}); the server re-checks menu, distance and block entity and clamps.
 * Values are synced as 16-bit data slots.
 */
public class GearboxMenu extends AbstractContainerMenu {
    public static final int DATA_TARGET = 0;
    public static final int DATA_INPUT_RPM = 1;
    public static final int DATA_OUTPUT_RPM = 2;
    /** Ratio × 1000 */
    public static final int DATA_RATIO_MILLI = 3;
    /** Stage indices into GearboxMath.STAGE_PAIRS, −1 for the CVT */
    public static final int DATA_STAGE1 = 4;
    public static final int DATA_STAGE2 = 5;
    public static final int DATA_LOSS_W = 6;
    /** Bit 0 formed, bit 1 available, bit 2 advanced (CVT), bit 3 target out of range, bit 4 heavy-duty clutch */
    public static final int FLAG_HEAVY_CLUTCH = 16;
    /** Button id that switches the clutch mode (ids 0..MAX_TARGET_RPM set the target). */
    public static final int BUTTON_CLUTCH_MODE = GearboxMath.MAX_TARGET_RPM + 1;
    public static final int DATA_FLAGS = 7;
    /** GearboxControllerBlockEntity.ClutchState ordinal */
    public static final int DATA_CLUTCH = 8;
    public static final int DATA_COUNT = 9;

    private static final double MAX_USE_DISTANCE_SQ = 8.0 * 8.0;

    private final ContainerLevelAccess access;
    private final ContainerData data;

    public GearboxMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        this(containerId, playerInventory, extraData.readBlockPos(), new SimpleContainerData(DATA_COUNT));
    }

    public GearboxMenu(int containerId, Inventory playerInventory, GearboxControllerBlockEntity controller, ContainerData data) {
        this(containerId, playerInventory, controller.getBlockPos(), data);
    }

    private GearboxMenu(int containerId, Inventory playerInventory, BlockPos pos, ContainerData data) {
        super(IEMenuTypes.GEARBOX.get(), containerId);
        checkContainerDataCount(data, DATA_COUNT);
        this.access = ContainerLevelAccess.create(playerInventory.player.level(), pos);
        this.data = data;
        addDataSlots(data);
    }

    @Override
    public boolean stillValid(Player player) {
        return access.evaluate((level, pos) -> level.getBlockEntity(pos) instanceof GearboxControllerBlockEntity
                && player.distanceToSqr(Vec3.atCenterOf(pos)) <= MAX_USE_DISTANCE_SQ, true);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < 0 || id > BUTTON_CLUTCH_MODE) {
            return false;
        }
        return access.evaluate((level, pos) -> {
            if (level.isClientSide || !(level.getBlockEntity(pos) instanceof GearboxControllerBlockEntity gearbox)) {
                return false;
            }
            if (id == BUTTON_CLUTCH_MODE) {
                gearbox.cycleClutchMode();
                return true;
            }
            gearbox.setTargetRpm(id);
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

    public boolean hasFlag(int bit) {
        return (data.get(DATA_FLAGS) & bit) != 0;
    }
}
