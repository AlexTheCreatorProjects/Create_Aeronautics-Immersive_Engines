package net.alexthecreator.immersive_engines.item.custom;

import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.simulation.engine.EngineUpgrade;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * An engine upgrade (Prerelease5): goes into one of the engine controller's upgrade slots (GUI page "Upgrades"). What it
 * does is in {@code simulation/engine/EngineUpgrades}; this class only names its type.
 */
public class EngineUpgradeItem extends Item {
    public static final String TOOLTIP = "tooltip." + ImmersiveEngines.MOD_ID + ".upgrade.";

    private final EngineUpgrade type;

    public EngineUpgradeItem(Properties properties, EngineUpgrade type) {
        super(properties);
        this.type = type;
    }

    public EngineUpgrade type() {
        return type;
    }

    /** The upgrade type of a stack, or null if it is not an engine upgrade. */
    public static EngineUpgrade typeOf(ItemStack stack) {
        return stack.getItem() instanceof EngineUpgradeItem upgrade ? upgrade.type : null;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable(TOOLTIP + type.id()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(TOOLTIP + "limit", type.maxCount()).withStyle(ChatFormatting.DARK_GRAY));
    }
}
