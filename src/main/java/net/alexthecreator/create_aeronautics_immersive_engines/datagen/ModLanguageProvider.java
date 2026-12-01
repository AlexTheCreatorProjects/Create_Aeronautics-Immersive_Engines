package net.alexthecreator.create_aeronautics_immersive_engines.datagen;

import net.alexthecreator.create_aeronautics_immersive_engines.CreateAeronauticsImmersiveEngines;
import net.alexthecreator.create_aeronautics_immersive_engines.block.ModBlocks;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.EngineControllerBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.AutomaticClutchBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.block.entity.CreativeDynamometerBlockEntity;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.HighSpeedClutchBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.block.custom.EnginePortBlock;
import net.alexthecreator.create_aeronautics_immersive_engines.network.NetworkDiagnostics;
import net.alexthecreator.create_aeronautics_immersive_engines.item.ModCreativeModeTabs;
import net.alexthecreator.create_aeronautics_immersive_engines.item.ModItems;
import net.alexthecreator.create_aeronautics_immersive_engines.item.ModTooltips;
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
        add(ModBlocks.ENGINE_CASING.get(), "Engine Casing");
        add(ModBlocks.ENGINE_PORT.get(), "Engine Port");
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
        add(ModBlocks.CREATIVE_ENERGY_SOURCE.get(), "Creative Energy Source");
        add(ModBlocks.CREATIVE_DYNAMOMETER.get(), "Creative Dynamometer");

        // High-speed drivetrain: analyzer readout
        add(ModItems.DRIVETRAIN_ANALYZER.get(), "Drivetrain Analyzer");
        add(NetworkDiagnostics.SIDE, "%1$s Side");
        add(NetworkDiagnostics.SPEED, "Speed: %1$s RPM (safe limit %2$s)");
        add(NetworkDiagnostics.NETWORK, "Network: %1$s parts, %2$s engines/consumers");
        add(NetworkDiagnostics.STATUS_LINE, "Status: %1$s");
        add(NetworkDiagnostics.OVERSPEED, "OVERSPEED");
        add(NetworkDiagnostics.PORT_MODE, "Port mode: %1$s");
        add(NetworkDiagnostics.PORT_INACTIVE, "Inactive: the engine is not formed");
        add(NetworkDiagnostics.NONE, "Not part of a high-speed drivetrain.");
        add(NetworkDiagnostics.STATUS + "ok", "OK");
        add(NetworkDiagnostics.STATUS + "jammed", "JAMMED");
        add(NetworkDiagnostics.STATUS + "incomplete", "paused (part of it is unloaded)");
        add(NetworkDiagnostics.STATUS + "too_large", "paused (too large)");
        add(NetworkDiagnostics.STATUS + "member_unavailable", "paused (an engine/consumer is not running)");
        add(HighSpeedClutchBlock.MSG_ENGAGED, "Clutch engaged");
        add(HighSpeedClutchBlock.MSG_DISENGAGED, "Clutch disengaged");

        String converter = "message." + CreateAeronauticsImmersiveEngines.MOD_ID + ".converter.";
        add(converter + "connected", "Converter: connected");
        add(converter + "idle", "Converter: idle (nothing drives it)");
        add(converter + "overstressed", "Converter: Create side OVERSTRESSED - still loading the engine");
        add(converter + "create_side", "Create side: %1$s RPM, stress %2$s / %3$s su");
        add(converter + "load", "Load on the engine side: %1$s N·m");

        add(ModTooltips.HOLD_SHIFT, "Hold %1$s for more");
        add(ModTooltips.SHIFT, "[Shift]");
        add(ModTooltips.NO_DETAILS, "No details yet.");

        // Engine port
        add(EnginePortBlock.MSG_MODE, "Port mode: %1$s");
        add(EnginePortBlock.MODE_KEY + "power_output", "Power output");
        add(EnginePortBlock.MODE_KEY + "fuel_input", "Fuel input");
        add(EnginePortBlock.MODE_KEY + "energy_input", "Starter energy input");

        // Automatic clutch GUI
        String clutch = "gui." + CreateAeronauticsImmersiveEngines.MOD_ID + ".automatic_clutch.";
        add(AutomaticClutchBlockEntity.GUI_TITLE, "Automatic Clutch");
        add(clutch + "threshold", "Disengage above (RPM)");
        add(clutch + "reconnect", "Re-engage below (RPM)");
        add(clutch + "apply", "Apply");
        add(clutch + "engaged", "Engaged");
        add(clutch + "disengaged", "Disengaged");
        add(clutch + "speed", "Current speed: %1$s RPM");
        add(CreativeDynamometerBlockEntity.MSG_READING, "Brake: %1$s N·m | %2$s RPM | absorbing %3$s kW");

        // Gasoline
        add("fluid_type." + CreateAeronauticsImmersiveEngines.MOD_ID + ".gasoline", "Gasoline");
        add(ModBlocks.GASOLINE.get(), "Gasoline");
        add(ModItems.GASOLINE_BUCKET.get(), "Gasoline Bucket");

        // Engine controller GUI
        String gui = "gui." + CreateAeronauticsImmersiveEngines.MOD_ID + ".engine.";
        add(EngineControllerBlockEntity.GUI_TITLE, "Engine Controller");
        add(gui + "state", "State");
        add(gui + "state.stopped", "Stopped");
        add(gui + "state.cranking", "Cranking");
        add(gui + "state.running", "Running");
        add(gui + "state.stopping", "Stopping");
        add(gui + "state.stalled", "Stalled");
        add(gui + "state.faulted", "Fault: overheated");
        add(gui + "rpm", "Speed (RPM)");
        add(gui + "throttle", "Throttle");
        add(gui + "torque", "Combustion torque");
        add(gui + "power", "Combustion power");
        add(gui + "load", "Shaft output");
        add(gui + "temperature", "Temperature");
        add(gui + "fuel", "Gasoline: %1$s / %2$s mB (%3$s mB/s)");
        add(gui + "energy", "Starter energy: %1$s / %2$s FE");
        add(gui + "throttle_label", "Throttle");
        add(gui + "button.start", "Start");
        add(gui + "button.stop", "Stop");
        add(gui + "button.throttle_down", "-");
        add(gui + "button.throttle_up", "+");
        add(gui + "notice.none", "");
        add(gui + "notice.structure_lost", "Structure broken - engine stopped");
        add(gui + "notice.structure_unavailable", "Part of the engine is in an unloaded area");
        add(gui + "notice.no_energy", "Not enough starter energy (FE)");
        add(gui + "notice.no_fuel", "No gasoline - failed to start");
        add(gui + "notice.start_failed", "Failed to start");
        add(gui + "notice.stalled", "Stalled (too much load)");
        add(gui + "notice.out_of_fuel", "Out of gasoline");
        add(gui + "notice.overheated", "Overheated - let it cool down");
        add(gui + "notice.too_hot_to_start", "Too hot to restart - let it cool down");
        add(gui + "notice.not_formed", "Engine structure not formed");
        add(gui + "notice.drivetrain_unavailable", "Drivetrain paused: part of it is unloaded or not ticking");
        add(gui + "notice.driven_while_off", "Engine off - being turned by the drivetrain");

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
