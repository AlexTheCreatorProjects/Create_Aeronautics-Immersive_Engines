package net.alexthecreator.immersive_engines.block.entity;

import net.alexthecreator.immersive_engines.item.custom.EngineUpgradeItem;
import net.alexthecreator.immersive_engines.simulation.engine.EngineUpgrade;
import net.alexthecreator.immersive_engines.simulation.engine.EngineUpgrades;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.NotNull;

/**
 * The engine controller's {@link EngineUpgrades#SLOTS} upgrade slots (Prerelease5), with the rules shared by the server
 * and the client menu: only engine upgrades, one type per slot (so at most three types — no turbo in every slot), and
 * at most {@link EngineUpgrade#maxCount()} of a type (Insulation 4, the others 1). Not exposed as a capability:
 * upgrades go in by hand through the GUI.
 */
public class EngineUpgradeInventory extends ItemStackHandler {
    private final Runnable onChanged;
    private final java.util.function.Predicate<EngineUpgrade> allowed;

    public EngineUpgradeInventory(Runnable onChanged) {
        this(onChanged, upgrade -> true);
    }

    /** {@code allowed}: upgrade types this engine takes (Prerelease12.6, {@code EngineType#allowsUpgrade}). */
    public EngineUpgradeInventory(Runnable onChanged, java.util.function.Predicate<EngineUpgrade> allowed) {
        super(EngineUpgrades.SLOTS);
        this.onChanged = onChanged;
        this.allowed = allowed;
    }

    @Override
    public boolean isItemValid(int slot, @NotNull ItemStack stack) {
        EngineUpgrade type = EngineUpgradeItem.typeOf(stack);
        if (type == null || !allowed.test(type)) {
            return false;
        }
        for (int other = 0; other < getSlots(); other++) {
            if (other != slot && EngineUpgradeItem.typeOf(getStackInSlot(other)) == type) {
                return false; // that type already has its slot
            }
        }
        return true;
    }

    @Override
    protected int getStackLimit(int slot, @NotNull ItemStack stack) {
        return maxCount(stack);
    }

    /** How many of this stack one upgrade slot may hold (0 for non-upgrades). Menu slots must use this too. */
    public static int maxCount(ItemStack stack) {
        EngineUpgrade type = EngineUpgradeItem.typeOf(stack);
        return type == null ? 0 : Math.min(type.maxCount(), stack.getMaxStackSize());
    }

    @Override
    public int getSlotLimit(int slot) {
        return EngineUpgrade.INSULATION.maxCount();
    }

    @Override
    protected void onContentsChanged(int slot) {
        onChanged.run();
    }

    /** What is installed, as the simulation sees it. */
    public EngineUpgrades upgrades() {
        java.util.List<ItemStack> stacks = new java.util.ArrayList<>();
        for (int slot = 0; slot < getSlots(); slot++) {
            ItemStack stack = getStackInSlot(slot);
            EngineUpgrade type = EngineUpgradeItem.typeOf(stack);
            if (type != null && allowed.test(type)) { // ones put in before this rule do nothing
                stacks.add(stack);
            }
        }
        return summarize(stacks);
    }

    /** Upgrades described by these stacks (also used by the client screen on the menu's slots). */
    public static EngineUpgrades summarize(Iterable<ItemStack> stacks) {
        int insulation = 0;
        boolean airCooling = false;
        boolean turbo = false;
        boolean alternator = false;
        for (ItemStack stack : stacks) {
            EngineUpgrade type = EngineUpgradeItem.typeOf(stack);
            if (type == null) {
                continue;
            }
            switch (type) {
                case INSULATION -> insulation += stack.getCount();
                case AIR_COOLING -> airCooling = true;
                case TURBOCHARGER -> turbo = true;
                case ALTERNATOR -> alternator = true;
            }
        }
        return new EngineUpgrades(insulation, airCooling, turbo, alternator);
    }
}
