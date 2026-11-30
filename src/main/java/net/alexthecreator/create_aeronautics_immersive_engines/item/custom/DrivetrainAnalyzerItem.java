package net.alexthecreator.create_aeronautics_immersive_engines.item.custom;

import net.alexthecreator.create_aeronautics_immersive_engines.network.NetworkDiagnostics;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;

/**
 * Drivetrain Analyzer: right-click any block to read its high-speed drivetrain data (speed, safe limit, network size,
 * status; port mode for Engine Ports) into chat. Server-side readout, on demand only.
 */
public class DrivetrainAnalyzerItem extends Item {
    public DrivetrainAnalyzerItem(Properties properties) {
        super(properties);
    }

    /** Runs before the clicked block's own interaction, so analysing a clutch or port does not toggle it. */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        if (context.getLevel() instanceof ServerLevel level && context.getPlayer() != null) {
            NetworkDiagnostics.send(level, context.getClickedPos(), context.getPlayer());
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }
}
