package net.alexthecreator.immersive_engines.compat.ponder;

import net.alexthecreator.immersive_engines.ImmersiveEngines;
import net.alexthecreator.immersive_engines.block.IEBlocks;
import net.alexthecreator.immersive_engines.item.IEItems;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

/**
 * The mod's Ponder tags (building engines, using engines, the high-speed drivetrain) and the items listed under each.
 */
public class IEPonderTags {
    public static final ResourceLocation BUILDING_IMMERSIVE_ENGINES_TAG = ResourceLocation.fromNamespaceAndPath(ImmersiveEngines.MOD_ID, "engine/building");
    public static final ResourceLocation USING_IMMERSIVE_ENGINES_TAG = ResourceLocation.fromNamespaceAndPath(ImmersiveEngines.MOD_ID, "engine/operation");
    public static final ResourceLocation HIGH_SPEED_IMMERSIVE_ENGINES_TAG = ResourceLocation.fromNamespaceAndPath(ImmersiveEngines.MOD_ID, "engine/high_speed_components");

    public static void register(final PonderTagRegistrationHelper<ResourceLocation> helper) {
        helper.registerTag(BUILDING_IMMERSIVE_ENGINES_TAG)
                .item(IEBlocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE_CONTROLLER.get())
                .title("Building Immersive Engines")
                .description("Components which are part of an Engine")
                .addToIndex()
                .register();

        helper.registerTag(USING_IMMERSIVE_ENGINES_TAG)
                .item(IEItems.ENGINE_OIL.get())
                .title("Using Immersive Engines")
                .description("How to run and maintain your Engine")
                .addToIndex()
                .register();

        helper.registerTag(HIGH_SPEED_IMMERSIVE_ENGINES_TAG)
                .item(IEBlocks.MECHANICAL_GEARBOX_CONTROLLER.get())
                .title("The High-Speed Drivetrain")
                .description("Components which can be used in a High-Speed Drivetrain")
                .addToIndex()
                .register();
    }
}
