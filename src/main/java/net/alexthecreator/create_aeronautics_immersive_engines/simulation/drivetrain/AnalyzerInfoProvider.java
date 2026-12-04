package net.alexthecreator.create_aeronautics_immersive_engines.simulation.drivetrain;

import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * Optional extra lines for the Drivetrain Analyzer, implemented by block entities with their own status (e.g. the
 * High-Speed Converter's connected/tripped state). Called on the server, on demand only.
 */
public interface AnalyzerInfoProvider {
    void addAnalyzerLines(List<Component> lines);
}
