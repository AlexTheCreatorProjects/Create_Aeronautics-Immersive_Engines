package net.alexthecreator.create_aeronautics_immersive_engines.simulation.propeller;

import java.util.Locale;

/** The rotors that can be mounted on a Gigantic Propeller (one item each). Numbers: {@link PropellerSpec#giganticRotor}. */
public enum GiganticRotor {
    RADIUS_16(16),
    RADIUS_32(32);

    private final int radiusBlocks;
    private final PropellerSpec spec;

    GiganticRotor(int radiusBlocks) {
        this.radiusBlocks = radiusBlocks;
        this.spec = PropellerSpec.giganticRotor(radiusBlocks);
    }

    public int radiusBlocks() {
        return radiusBlocks;
    }

    public PropellerSpec spec() {
        return spec;
    }

    /** Stable id for NBT/sync and asset names ({@code radius_16}). */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static GiganticRotor byId(String id) {
        for (GiganticRotor rotor : values()) {
            if (rotor.id().equals(id)) {
                return rotor;
            }
        }
        return null;
    }
}
