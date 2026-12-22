package net.alexthecreator.immersive_engines.block.custom;

import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/**
 * What a formed Engine Port is part of, which picks its formed look, hitbox and behaviour. Stored in the port's block
 * entity (Prerelease10.4; before, the blockstate property {@code piece}), written on formation from the structure's
 * {@link net.alexthecreator.immersive_engines.multiblock.MultiblockMember#piece} (the ordinal).
 */
public enum EnginePortKind implements StringRepresentable {
    /** Engine side port: skirt with a shaft stub or pipe, depending on its mode. */
    ENGINE,
    /** Gearbox end face connecting through the gearbox's left face (Andesite Casing look). */
    GEARBOX_INPUT,
    /** Gearbox end face connecting through the gearbox's right face. */
    GEARBOX_OUTPUT,
    /** Radiator port: fixed role by position (hot coolant in / cold coolant out); mode chosen by the radiator. */
    RADIATOR,
    /**
     * Engine port on the structure's front or back face (Prerelease12.1, the marine diesel): the {@link #ENGINE} look
     * turned 90°, so the stub or pipe runs through its outer face. Behaves like {@link #ENGINE}.
     */
    ENGINE_CROSS,
    /** Engine port in a solid wall (Prerelease12.5: marine diesel, electric engine, turbofan): a full casing block with the stub or pipe running left-right. */
    ENGINE_FULL,
    /** {@link #ENGINE_FULL} turned 90° (ports on a structure's front or back face). */
    ENGINE_FULL_CROSS;

    private static final EnginePortKind[] VALUES = values();

    /** The kind for a structure member's piece number (its ordinal); out of range = {@link #ENGINE}. */
    public static EnginePortKind fromPiece(int piece) {
        return piece >= 0 && piece < VALUES.length ? VALUES[piece] : ENGINE;
    }

    /** Parses a saved name; unknown = {@link #ENGINE}. */
    public static EnginePortKind byName(String name) {
        for (EnginePortKind kind : VALUES) {
            if (kind.getSerializedName().equals(name)) {
                return kind;
            }
        }
        return ENGINE;
    }

    public boolean isGearbox() {
        return this == GEARBOX_INPUT || this == GEARBOX_OUTPUT;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
