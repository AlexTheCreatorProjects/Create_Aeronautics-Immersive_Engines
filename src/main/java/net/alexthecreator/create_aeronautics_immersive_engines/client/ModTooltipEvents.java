package net.alexthecreator.create_aeronautics_immersive_engines.client;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.item.ModTooltips;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.List;

/** CLIENT ONLY. Appends "Hold [Shift] for more" (and, while Shift is held, the lines from {@link ModTooltips}) to every item of this mod. */
@EventBusSubscriber(modid = CreateAeronauticsImmersiveEngines.MOD_ID, value = Dist.CLIENT)
public final class ModTooltipEvents {
    private ModTooltipEvents() {
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        Item item = event.getItemStack().getItem();
        if (!CreateAeronauticsImmersiveEngines.MOD_ID.equals(BuiltInRegistries.ITEM.getKey(item).getNamespace())) {
            return;
        }
        boolean shift = Screen.hasShiftDown();
        List<Component> tooltip = event.getToolTip();
        Component key = Component.translatable(ModTooltips.SHIFT).withStyle(shift ? ChatFormatting.WHITE : ChatFormatting.DARK_GRAY);
        tooltip.add(Component.translatable(ModTooltips.HOLD_SHIFT, key).withStyle(ChatFormatting.GRAY));
        if (!shift) {
            return;
        }
        List<Component> lines = ModTooltips.linesFor(item);
        if (lines.isEmpty()) {
            tooltip.add(Component.translatable(ModTooltips.NO_DETAILS).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        } else {
            for (Component line : lines) {
                // Uncoloured lines default to gray; lines with their own colour keep it.
                tooltip.add(line.getStyle().getColor() == null ? line.copy().withStyle(ChatFormatting.GRAY) : line);
            }
        }
    }
}
