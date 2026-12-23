package net.alexthecreator.immersive_engines.menu;

import net.alexthecreator.immersive_engines.block.custom.EnginePortBlock;
import net.alexthecreator.immersive_engines.block.custom.EnginePortMode;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Engine Port mode screen (Prerelease12.7.1): one button per {@link EnginePortMode}, opened by right-clicking an Engine
 * Port of an assembled engine. No slots and no synced data: the screen reads the current mode from the client's block
 * state; a button click (id = mode ordinal) is re-checked and applied by the server ({@link EnginePortBlock#applyMode}).
 */
public class PortModeMenu extends AbstractContainerMenu {
    private static final double MAX_USE_DISTANCE_SQ = 8.0 * 8.0;

    private final Player player;
    private final BlockPos pos;

    /** Client constructor (from the open-menu packet: the port position). */
    public PortModeMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        this(containerId, playerInventory, extraData.readBlockPos());
    }

    public PortModeMenu(int containerId, Inventory playerInventory, BlockPos pos) {
        super(IEMenuTypes.PORT_MODE.get(), containerId);
        this.player = playerInventory.player;
        this.pos = pos;
    }

    public BlockPos pos() {
        return pos;
    }

    /** The port's current mode as this side sees it, or null if the block is gone. */
    public EnginePortMode currentMode() {
        BlockState state = player.level().getBlockState(pos);
        return state.getBlock() instanceof EnginePortBlock ? state.getValue(EnginePortBlock.MODE) : null;
    }

    @Override
    public boolean stillValid(Player player) {
        BlockState state = player.level().getBlockState(pos);
        return state.getBlock() instanceof EnginePortBlock && player.distanceToSqr(Vec3.atCenterOf(pos)) <= MAX_USE_DISTANCE_SQ;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        EnginePortMode[] modes = EnginePortMode.values();
        if (id < 0 || id >= modes.length || player.level().isClientSide) {
            return false;
        }
        return EnginePortBlock.applyMode(player.level(), pos, player, modes[id]);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
