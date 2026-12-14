package net.alexthecreator.immersive_engines.item.custom;

import net.alexthecreator.immersive_engines.component.IEDataComponents;
import net.alexthecreator.immersive_engines.simulation.propeller.PropellerMath;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;

/**
 * Item of the High-Speed Large Propeller. A propeller broken out of the world keeps its blade fatigue
 * ({@link IEDataComponents#BLADE_FATIGUE}); it is shown like durability (bar + tooltip line) but is not item damage,
 * so new propellers still stack.
 */
public class LargePropellerItem extends BlockItem {
    public LargePropellerItem(Block block, Properties properties) {
        super(block, properties);
    }

    /** Blade fatigue carried by the stack, 0 for a new propeller. */
    public static double fatigueOf(ItemStack stack) {
        Double fatigue = stack.get(IEDataComponents.BLADE_FATIGUE.get());
        return fatigue == null || !Double.isFinite(fatigue) ? 0 : Math.max(0, fatigue);
    }

    private static float wornFraction(ItemStack stack) {
        return (float) Mth.clamp(fatigueOf(stack) / PropellerMath.FATIGUE_LIMIT, 0, 1);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return fatigueOf(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F - 13.0F * wornFraction(stack));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return Mth.hsvToRgb((1.0F - wornFraction(stack)) / 3.0F, 1.0F, 1.0F);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        double fatigue = fatigueOf(stack);
        if (fatigue > 0) {
            long percent = Math.round(100 * fatigue / PropellerMath.FATIGUE_LIMIT);
            tooltipComponents.add(Component.translatable("message.immersive_engines.propeller.fatigue",
                    Component.literal(percent + "%").withStyle(PropellerMath.fatigueColor(percent))).withStyle(ChatFormatting.GRAY));
        }
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);
    }
}
