package net.alexthecreator.create_aeronautics_immersive_engines.item.custom;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Consumable used on an engine's Maintenance Hatch (Engine Oil, Engine Repair Kit). The service itself is done by the
 * hatch ({@code MaintenanceHatchBlock}); this class only carries the usage tooltip.
 */
public class EngineServiceItem extends Item {
    private final String tooltipKey;

    public EngineServiceItem(Properties properties, String tooltipKey) {
        super(properties);
        this.tooltipKey = tooltipKey;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        if (Screen.hasShiftDown()) {
            tooltipComponents.add(Component.translatable("tooltip.create_aeronautics_immersive_engines.shift"));
            tooltipComponents.add(Component.translatable(tooltipKey));
        } else {
            tooltipComponents.add(Component.translatable("tooltip.create_aeronautics_immersive_engines.hold_shift"));
        }
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
    }
}
