package net.alexthecreator.create_aeronautics_immersive_engines.block.custom;

import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/**
 * What an Engine Port does (blockstate {@code mode}; cycled by right-click). Ports only act while their engine is formed.
 * Planned but not implemented: redstone control.
 */
public enum EnginePortMode implements StringRepresentable {
    /** Crankshaft output to the high-speed drivetrain through the port's outer face. */
    POWER_OUTPUT,
    /** Gasoline input (fluid capability) into the engine's fuel tank, e.g. from pipes. */
    FUEL_INPUT,
    /** FE input (energy capability) into the engine controller's starter buffer. */
    ENERGY_INPUT;

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public EnginePortMode next() {
        EnginePortMode[] values = values();
        return values[(ordinal() + 1) % values.length];
    }
}
