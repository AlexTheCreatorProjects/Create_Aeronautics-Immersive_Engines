package net.alexthecreator.create_aeronautics_immersive_engines.datagen;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.block.ModBlocks;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.EngineControllerBlockEntity;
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

        // Multiblock messages
        add(EngineControllerBlockEntity.MSG_FORMED, "Engine structure formed.");
        add(EngineControllerBlockEntity.MSG_ALREADY_FORMED, "Engine structure is formed and complete.");
        add(EngineControllerBlockEntity.MSG_STATUS_UNAVAILABLE, "Engine structure is formed, but part of it is in an unloaded area.");
        add(EngineControllerBlockEntity.MSG_MISMATCH, "Incomplete engine: expected %1$s at %2$s, %3$s, %4$s (found %5$s).");
        add(EngineControllerBlockEntity.MSG_UNLOADED, "Cannot form the engine: position %1$s, %2$s, %3$s is in an unloaded area.");
        add(EngineControllerBlockEntity.MSG_IN_USE, "Cannot form the engine: the block at %1$s, %2$s, %3$s already belongs to the engine at %4$s, %5$s, %6$s.");
        add(EngineControllerBlockEntity.MSG_BROKEN, "Engine structure broken!");
        add(EngineControllerBlockEntity.MSG_WRONG_ORIENTATION,
                "%1$s at %2$s, %3$s, %4$s is the right part but faces the wrong way: it faces %5$s, it must face %6$s (%7$s).");
        add(EngineControllerBlockEntity.MSG_DIRECTION + "north", "north");
        add(EngineControllerBlockEntity.MSG_DIRECTION + "south", "south");
        add(EngineControllerBlockEntity.MSG_DIRECTION + "east", "east");
        add(EngineControllerBlockEntity.MSG_DIRECTION + "west", "west");
        add(EngineControllerBlockEntity.MSG_RELATIVE + "front", "towards the front of the engine, like the controller");
        add(EngineControllerBlockEntity.MSG_RELATIVE + "back", "away from the engine, towards its rear");
        add(EngineControllerBlockEntity.MSG_RELATIVE + "left", "towards the engine's left side");
        add(EngineControllerBlockEntity.MSG_RELATIVE + "right", "towards the engine's right side");
    }
}
