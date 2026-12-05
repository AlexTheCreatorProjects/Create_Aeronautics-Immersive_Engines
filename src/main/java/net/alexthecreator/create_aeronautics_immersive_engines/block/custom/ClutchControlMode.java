package net.alexthecreator.create_aeronautics_immersive_engines.block.custom;

import net.minecraft.util.StringRepresentable;

/** How a High-Speed Clutch is switched: by hand (right-click) or by redstone (no signal = engaged, any signal = open). */
public enum ClutchControlMode implements StringRepresentable {
    MANUAL("manual"),
    REDSTONE("redstone");

    private final String name;

    ClutchControlMode(String name) {
        this.name = name;
    }

    public ClutchControlMode next() {
        return this == MANUAL ? REDSTONE : MANUAL;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
