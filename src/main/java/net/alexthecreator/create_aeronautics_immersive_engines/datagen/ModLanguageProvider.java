package net.alexthecreator.create_aeronautics_immersive_engines.datagen;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.block.ModBlocks;
import net.alexthecreator.create_aeronautics_immersive_engines.item.ModCreativeModeTabs;
import net.alexthecreator.create_aeronautics_immersive_engines.item.ModItems;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;

/** en_us display names. Names are written explicitly (not derived from registry IDs) so they can change independently. */
public class ModLanguageProvider extends LanguageProvider {
    public ModLanguageProvider(PackOutput output) {
        super(output, CreateAeronauticsImmersiveEngines.MOD_ID, "en_us");
    }

    @Override
    protected void addTranslations() {
        add(ModCreativeModeTabs.TAB_TITLE_KEY, "Create Aeronautics: Immersive Engines");

        add(ModItems.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE.get(), "Simple 4 Stroke I4 gasoline Engine");

        add(ModBlocks.SIMPLE_4_STROKE_I4_GASOLINE_ENGINE_CONTROLLER.get(), "Simple 4 Stroke I4 gasoline Engine Controller");
        add(ModBlocks.ENGINE_CRANKCASE.get(), "Engine Crankcase");
        add(ModBlocks.ENGINE_CYLINDER.get(), "Engine Cylinder");
        add(ModBlocks.ENGINE_CYLINDER_HEAD.get(), "Engine Cylinder Head");
        add(ModBlocks.ENGINE_MAINTENANCE_HATCH.get(), "Engine Maintenance Hatch");
        add(ModBlocks.ENGINE_FUEL_TANK.get(), "Engine Fuel Tank");

        add(ModBlocks.HIGH_SPEED_SHAFT.get(), "High-Speed Shaft");
        add(ModBlocks.HIGH_SPEED_GEARBOX.get(), "High-Speed Gearbox");
        add(ModBlocks.HIGH_SPEED_CLUTCH.get(), "High-Speed Clutch");
        add(ModBlocks.HIGH_SPEED_AUTOMATIC_CLUTCH.get(), "High-Speed Automatic Clutch");
        add(ModBlocks.HIGH_SPEED_CONVERTER.get(), "High-Speed Converter");

        add(ModBlocks.HIGH_SPEED_LARGE_PROPELLER.get(), "High-Speed Large Propeller");
        add(ModBlocks.LARGE_PROPELLER_MOUNT.get(), "Large Propeller Mount");
    }
}
