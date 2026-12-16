package net.alexthecreator.immersive_engines.block.entity;

import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.createmod.catnip.lang.LangBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Lines for Create's goggle overlay ({@code IHaveGoggleInformation#addToGoggleTooltip}), indented like Create's own
 * (catnip {@link LangBuilder#forGoggles}). Client-only use: the overlay only asks on the client.
 */
public final class GoggleLines {
    public static final String KEY = "gui." + ImmersiveEngines.MOD_ID + ".goggles.";

    private GoggleLines() {
    }

    /** Header line (white), e.g. the block's name. */
    public static void title(List<Component> tooltip, Component text) {
        new LangBuilder(ImmersiveEngines.MOD_ID).add(text.copy().withStyle(ChatFormatting.WHITE)).forGoggles(tooltip);
    }

    /** Indented value line. */
    public static void line(List<Component> tooltip, int indent, Component text, ChatFormatting color) {
        new LangBuilder(ImmersiveEngines.MOD_ID).add(text.copy().withStyle(color)).forGoggles(tooltip, indent);
    }
}
